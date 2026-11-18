package ge.yet.game.backgammon.ui.board

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ge.yet.game.backgammon.domain.model.BackgammonGame
import ge.yet.game.uikit.motion.MotionTokens
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

/** The dice as drawn: each die's value and whether it is used (it then carries the `Slash`). */
@Immutable
internal data class DiceModel(val values: List<Int>, val used: List<Boolean>) {
    val usedCount: Int get() = used.count { it }

    companion object {
        /** The side to move's dice; every die is slashed while it has no legal move. */
        fun of(game: BackgammonGame, noLegalMove: Boolean): DiceModel? {
            val dice = game.dice ?: return null
            val left = game.usedDice.toMutableList()
            val values = dice.values
            val used = values.map { value -> noLegalMove || left.remove(value) }
            return DiceModel(values, used)
        }
    }
}

/**
 * The dice row: 36 dp paper dice 6 dp apart (28 dp and 4 dp for the four
 * dice of a double, so the player row still fits at 300 dp). A [rollId]
 * tumbles them (three face swaps 60 ms apart, then the `drop` landing); a
 * [refusedId] pulses them once (`merge`) inside the refused outline.
 */
@Composable
internal fun BackgammonDice(
    model: DiceModel,
    colors: BackgammonColors,
    description: String,
    reducedMotion: Boolean,
    rollId: Long?,
    refused: Boolean,
    refusedId: Long?,
    modifier: Modifier = Modifier,
) {
    val count = model.values.size
    val dieDp = if (count > 2) 28.dp else DieSize
    val gapDp = if (count > 2) 4.dp else 6.dp
    var faces by remember { mutableStateOf<List<Int>?>(null) }
    val landing = remember { Animatable(1f) }
    val pulse = remember { Animatable(1f) }

    LaunchedEffect(rollId, reducedMotion) {
        faces = null
        if (rollId == null || reducedMotion) {
            landing.snapTo(1f)
            return@LaunchedEffect
        }
        repeat(TUMBLE_SWAPS) { swap ->
            faces = model.values.mapIndexed { i, v -> ((v + swap * 2 + i * 3 + rollId.toInt()).mod(6)) + 1 }
            delay(TUMBLE_STEP_MILLIS)
        }
        faces = null
        landing.snapTo(0f)
        landing.animateTo(1f, MotionTokens.Drop.spec(false))
    }
    LaunchedEffect(refusedId) {
        if (refusedId == null) return@LaunchedEffect
        pulse.snapTo(0f)
        pulse.animateTo(1f, MotionTokens.Merge.spec(reducedMotion))
    }

    val width = dieDp * count + gapDp * (count - 1)
    Canvas(modifier.size(width, dieDp).clearAndSetSemantics { contentDescription = description }) {
        val s = dieDp.toPx()
        val gap = gapDp.toPx()
        val shown = faces ?: model.values
        val grow = (1f - landing.value) * 0.1f + if (reducedMotion) 0f else sin(pulse.value * PI.toFloat()) * 0.08f
        for (i in 0 until count) {
            val topLeft = Offset(i * (s + gap), 0f)
            scale(1f + grow, 1f + grow, pivot = topLeft + Offset(s / 2f, s / 2f)) {
                drawDie(topLeft, s, shown[i], used = faces == null && model.used[i], refused = refused, colors = colors)
            }
        }
    }
}

private fun DrawScope.drawDie(topLeft: Offset, s: Float, value: Int, used: Boolean, refused: Boolean, colors: BackgammonColors) {
    val radius = CornerRadius(8.dp.toPx() * s / DieSize.toPx())
    drawRoundRect(if (used) colors.dieUsed else colors.die, topLeft, Size(s, s), radius)
    val outline = when {
        refused -> colors.refused to 2.dp.toPx()
        colors.dieOutline != null -> colors.dieOutline to 1.dp.toPx()
        else -> null
    }
    outline?.let { (color, w) ->
        drawRoundRect(color, topLeft + Offset(w / 2f, w / 2f), Size(s - w, s - w), radius, style = Stroke(w))
    }
    for ((x, y) in Pips.getValue(value)) {
        drawCircle(colors.pip, s / 12f, topLeft + Offset(s * x, s * y))
    }
    if (used) {
        drawLine(colors.pip, topLeft + Offset(s * 0.22f, s * 0.78f), topLeft + Offset(s * 0.78f, s * 0.22f), 2.dp.toPx())
    }
}

internal val DieSize: Dp = 36.dp

private val Pips: Map<Int, List<Pair<Float, Float>>> = mapOf(
    1 to listOf(0.5f to 0.5f),
    2 to listOf(0.28f to 0.28f, 0.72f to 0.72f),
    3 to listOf(0.28f to 0.28f, 0.5f to 0.5f, 0.72f to 0.72f),
    4 to listOf(0.28f to 0.28f, 0.72f to 0.28f, 0.28f to 0.72f, 0.72f to 0.72f),
    5 to listOf(0.28f to 0.28f, 0.72f to 0.28f, 0.5f to 0.5f, 0.28f to 0.72f, 0.72f to 0.72f),
    6 to listOf(0.28f to 0.25f, 0.72f to 0.25f, 0.28f to 0.5f, 0.72f to 0.5f, 0.28f to 0.75f, 0.72f to 0.75f),
)

private const val TUMBLE_SWAPS = 3
private const val TUMBLE_STEP_MILLIS = 60L
