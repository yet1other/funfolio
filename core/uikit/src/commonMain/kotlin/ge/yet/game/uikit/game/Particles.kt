package ge.yet.game.uikit.game

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import ge.yet.game.uikit.motion.rememberReducedMotion
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Most particles one event may emit. */
const val MaxParticlesPerEvent = 24

/** Most particles alive at once across all events. */
const val MaxParticlesAlive = 48

enum class FleckShape { Square, Chevron }

/** One paper fleck. Its position is computed from time, so nothing is stepped per frame. */
data class Particle(
    val origin: Offset,
    /** px per second. */
    val velocity: Offset,
    val sizePx: Float,
    val color: Color,
    val shape: FleckShape,
    val bornMillis: Long,
    val lifeMillis: Int,
    val spin: Float,
) {
    fun isAlive(nowMillis: Long): Boolean = nowMillis - bornMillis < lifeMillis

    /** 0 at birth, 1 at the end of its life. */
    fun progress(nowMillis: Long): Float = ((nowMillis - bornMillis).toFloat() / lifeMillis).coerceIn(0f, 1f)

    fun position(nowMillis: Long, gravity: Float): Offset {
        val t = (nowMillis - bornMillis).coerceAtLeast(0) / 1000f
        return origin + velocity * t + Offset(0f, 0.5f * gravity * t * t)
    }
}

/**
 * Holds the paper flecks of one board and enforces the 60 fps budget: at most
 * [maxPerEvent] per [emit] and [maxAlive] alive in total. When the field is
 * full, the oldest flecks make room. Draw it with [ParticleCanvas].
 */
@Stable
class ParticleField(
    val maxPerEvent: Int = MaxParticlesPerEvent,
    val maxAlive: Int = MaxParticlesAlive,
    /** Downward acceleration in px/s². */
    val gravity: Float = 900f,
    private val random: Random = Random.Default,
) {
    private val alive = ArrayList<Particle>(maxAlive)

    /** Bumps on every emit, so a canvas knows to start its frame loop. */
    var generation by mutableIntStateOf(0)
        private set

    /** The last frame time; reading it in draw makes the canvas redraw each frame. */
    var frameMillis by mutableLongStateOf(0L)
        internal set

    val particles: List<Particle> get() = alive

    val size: Int get() = alive.size

    /**
     * Emits up to [count] flecks (clamped to [maxPerEvent]) from [origin] in
     * [colors], at [speedPx] px/s ± 40%. Returns how many were emitted.
     */
    fun emit(
        origin: Offset,
        count: Int,
        colors: List<Color>,
        nowMillis: Long,
        speedPx: Float = 420f,
        sizeRangePx: ClosedFloatingPointRange<Float> = 6f..16f,
    ): Int {
        if (colors.isEmpty() || count <= 0) return 0
        val n = count.coerceAtMost(maxPerEvent)
        prune(nowMillis)
        val overflow = alive.size + n - maxAlive
        if (overflow > 0) repeat(overflow) { alive.removeAt(0) }
        repeat(n) { i ->
            val angle = (i.toFloat() / n) * 2f * PI.toFloat() + random.nextFloat() * 0.6f
            val speed = speedPx * (0.6f + random.nextFloat() * 0.8f)
            alive += Particle(
                origin = origin,
                velocity = Offset(cos(angle) * speed, sin(angle) * speed - speedPx * 0.35f),
                sizePx = sizeRangePx.start + random.nextFloat() * (sizeRangePx.endInclusive - sizeRangePx.start),
                color = colors[i % colors.size],
                shape = if (i % 3 == 0) FleckShape.Chevron else FleckShape.Square,
                bornMillis = nowMillis,
                lifeMillis = 420 + random.nextInt(281),
                spin = (random.nextFloat() - 0.5f) * 720f,
            )
        }
        generation++
        return n
    }

    /** Drops flecks whose life has ended. */
    fun prune(nowMillis: Long) {
        alive.removeAll { !it.isAlive(nowMillis) }
    }

    fun clear() {
        alive.clear()
        generation++
    }
}

/**
 * Draws a [ParticleField] in one Canvas pass, with no composable per fleck.
 * The frame loop runs only while flecks are alive. In reduced motion nothing
 * is drawn and the field is cleared.
 */
@Composable
fun ParticleCanvas(field: ParticleField, modifier: Modifier = Modifier) {
    val reduced = rememberReducedMotion()
    LaunchedEffect(field, field.generation, reduced) {
        if (reduced) {
            if (field.size > 0) field.clear()
            return@LaunchedEffect
        }
        while (field.size > 0) {
            withFrameMillis { now ->
                field.prune(now)
                field.frameMillis = now
            }
        }
    }
    Canvas(modifier) {
        val now = field.frameMillis
        if (reduced) return@Canvas
        field.particles.forEach { drawFleck(it, now, field.gravity) }
    }
}

private fun DrawScope.drawFleck(p: Particle, now: Long, gravity: Float) {
    val t = p.progress(now)
    val alpha = 1f - t * t
    val center = p.position(now, gravity)
    val s = p.sizePx * (1f - 0.3f * t)
    rotate(p.spin * t, pivot = center) {
        when (p.shape) {
            FleckShape.Square -> drawRect(
                p.color,
                topLeft = center - Offset(s / 2f, s / 2f),
                size = Size(s, s),
                alpha = alpha,
            )
            FleckShape.Chevron -> drawPath(
                Path().apply {
                    moveTo(center.x - s / 2f, center.y + s / 4f)
                    lineTo(center.x, center.y - s / 4f)
                    lineTo(center.x + s / 2f, center.y + s / 4f)
                },
                p.color,
                alpha = alpha,
                style = Stroke(width = s / 3f),
            )
        }
    }
}
