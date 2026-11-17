package ge.yet.game.uikit.game

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.dp
import ge.yet.game.uikit.components.score.compactScore
import ge.yet.game.uikit.motion.FunfolioEasing
import ge.yet.game.uikit.motion.MaxReducedFadeMillis
import ge.yet.game.uikit.motion.rememberReducedMotion
import ge.yet.game.uikit.theme.TabularFigures
import kotlinx.coroutines.launch

/** Phase timings of the new-best moment, run one after another. */
object NewBestTimeline {
    const val StrikeMillis = 200
    const val CountMillis = 600
    const val StampMillis = 220
    const val TotalMillis = StrikeMillis + CountMillis + StampMillis

    /** Scale the stamp lands from. */
    const val StampStartScale = 1.3f

    /** The value shown [elapsedMillis] into the count, eased between [from] and [to]. */
    fun countValue(from: Long, to: Long, elapsedMillis: Int): Long {
        if (to <= from) return to
        val t = (elapsedMillis - StrikeMillis).coerceIn(0, CountMillis).toFloat() / CountMillis
        val eased = FunfolioEasing.Standard.transform(t)
        return from + ((to - from) * eased).toLong()
    }
}

/**
 * The new-best moment shared by every game: the old best is struck through
 * (200 ms), the new best counts up from it (600 ms), then the [stampLabel]
 * stamps in (220 ms). In reduced motion everything appears at its final state
 * with one short fade.
 *
 * Screen readers hear "[stampLabel] [newBest]" once, politely, as soon as the
 * sequence starts. [stampStyle] picks the stamp's look; both forms share it.
 */
@Composable
fun NewBestSequence(
    previousBest: Long,
    newBest: Long,
    stampLabel: String,
    modifier: Modifier = Modifier,
    format: (Long) -> String = ::compactScore,
    onFinished: () -> Unit = {},
    stampStyle: NewBestStampStyle = NewBestStampStyle.Filled,
) {
    val reduced = rememberReducedMotion()
    val finished by rememberUpdatedState(onFinished)
    val strike = remember { Animatable(0f) }
    val stamp = remember { Animatable(0f) }
    val fade = remember { Animatable(if (reduced) 0f else 1f) }
    var shown by remember { mutableStateOf(previousBest) }
    val inkStrike = MaterialTheme.colorScheme.onSurfaceVariant

    LaunchedEffect(previousBest, newBest, reduced) {
        if (reduced) {
            strike.snapTo(1f)
            stamp.snapTo(1f)
            shown = newBest
            fade.animateTo(1f, tween(MaxReducedFadeMillis, easing = LinearEasing))
        } else {
            fade.snapTo(1f)
            strike.snapTo(0f)
            stamp.snapTo(0f)
            shown = previousBest
            strike.animateTo(1f, tween(NewBestTimeline.StrikeMillis, easing = FunfolioEasing.Standard))
            val counter = Animatable(0f)
            launch {
                counter.animateTo(1f, tween(NewBestTimeline.CountMillis, easing = LinearEasing)) {
                    shown = NewBestTimeline.countValue(
                        previousBest,
                        newBest,
                        NewBestTimeline.StrikeMillis + (value * NewBestTimeline.CountMillis).toInt(),
                    )
                }
            }.join()
            shown = newBest
            stamp.animateTo(1f, tween(NewBestTimeline.StampMillis, easing = FunfolioEasing.Overshoot))
        }
        finished()
    }

    Row(
        modifier = modifier
            .graphicsLayer { alpha = fade.value }
            .clearAndSetSemantics {
                contentDescription = "$stampLabel $newBest"
                liveRegion = LiveRegionMode.Polite
            },
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (previousBest > 0 && previousBest < newBest) {
            Text(
                text = format(previousBest),
                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = TabularFigures),
                color = inkStrike,
                modifier = Modifier.drawWithContent {
                    drawContent()
                    val y = size.height / 2f
                    drawLine(inkStrike, Offset(0f, y), Offset(size.width * strike.value, y), 2.dp.toPx())
                },
            )
        }
        Text(
            text = format(shown),
            style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = TabularFigures),
            color = MaterialTheme.colorScheme.onSurface,
        )
        Stamp(label = stampLabel, style = stampStyle, progress = { stamp.value })
    }
}

/** How the new-best stamp is drawn. */
enum class NewBestStampStyle {
    /** Terracotta fill with an on-primary label. */
    Filled,

    /**
     * A 2 dp Terracotta outline (xs 4 corners) around a bold, tracked, uppercase
     * Terracotta label, as a rubber stamp on paper.
     */
    Outlined,
}

/**
 * The stamp-only form of the new-best moment, for an achievement without a
 * number to count: no strike and no count, only the stamp phase
 * ([NewBestTimeline.StampMillis], landing from [NewBestTimeline.StampStartScale]
 * with the overshoot easing). In reduced motion it appears with one short fade.
 *
 * Screen readers hear [stampLabel] once, politely.
 */
@Composable
fun NewBestSequence(
    stampLabel: String,
    modifier: Modifier = Modifier,
    stampStyle: NewBestStampStyle = NewBestStampStyle.Filled,
    onFinished: () -> Unit = {},
) {
    val reduced = rememberReducedMotion()
    val finished by rememberUpdatedState(onFinished)
    val stamp = remember { Animatable(0f) }
    val fade = remember { Animatable(if (reduced) 0f else 1f) }

    LaunchedEffect(stampLabel, reduced) {
        if (reduced) {
            stamp.snapTo(1f)
            fade.animateTo(1f, tween(MaxReducedFadeMillis, easing = LinearEasing))
        } else {
            fade.snapTo(1f)
            stamp.snapTo(0f)
            stamp.animateTo(1f, tween(NewBestTimeline.StampMillis, easing = FunfolioEasing.Overshoot))
        }
        finished()
    }

    Box(
        modifier = modifier
            .graphicsLayer { alpha = fade.value }
            .clearAndSetSemantics {
                contentDescription = stampLabel
                liveRegion = LiveRegionMode.Polite
            },
    ) {
        Stamp(label = stampLabel, style = stampStyle, progress = { stamp.value })
    }
}

/** The one stamp both forms draw; [progress] runs 0 → 1 over the stamp phase. */
@Composable
private fun Stamp(label: String, style: NewBestStampStyle, progress: () -> Float) {
    val landing = Modifier.graphicsLayer {
        val p = progress()
        val s = NewBestTimeline.StampStartScale + (1f - NewBestTimeline.StampStartScale) * p
        scaleX = s
        scaleY = s
        alpha = p.coerceIn(0f, 1f)
        rotationZ = -4f
    }
    when (style) {
        NewBestStampStyle.Filled -> Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onPrimary,
            modifier = landing
                .background(MaterialTheme.colorScheme.primary, MaterialTheme.shapes.extraSmall)
                .padding(horizontal = 8.dp, vertical = 2.dp),
        )
        NewBestStampStyle.Outlined -> Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.12.em),
            color = MaterialTheme.colorScheme.primary,
            modifier = landing
                .border(2.dp, MaterialTheme.colorScheme.primary, MaterialTheme.shapes.extraSmall)
                .padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}
