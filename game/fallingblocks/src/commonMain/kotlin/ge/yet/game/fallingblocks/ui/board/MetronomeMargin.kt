package ge.yet.game.fallingblocks.ui.board

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ge.yet.game.uikit.motion.FunfolioEasing
import ge.yet.game.uikit.motion.rememberReducedMotion
import ge.yet.game.uikit.theme.LocalFunfolioColors
import ge.yet.game.uikit.theme.RingDeep
import ge.yet.game.uikit.theme.TabularFigures

/** Width of the metronome margin column. */
internal val MarginWidth = 10.dp

/** Space between the margin and the well. */
internal val MarginGap = 8.dp

/**
 * The metronome margin: a 10 dp column beside the well carrying one tick per
 * gravity step, spread evenly down its height. The count grows with the level
 * (12 at level 3, 18 at level 4), and the tick of the current step is lit: a
 * 10 dp Coral tick among 5 dp ring-coloured ones. The level numeral sits at
 * its top. At a level-up the margin turns the page (a 300 ms wipe down) and
 * the new numeral stamps.
 *
 * @param step the gravity steps taken by the falling piece; the lit tick follows it.
 */
@Composable
internal fun MetronomeMargin(
    level: Int,
    step: Int,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val idle = if (LocalFunfolioColors.current.isDark) scheme.outline else RingDeep
    val lit = scheme.tertiary
    val paper = scheme.background
    val reduced = rememberReducedMotion()
    val measurer = rememberTextMeasurer()
    val numeralStyle = MaterialTheme.typography.labelSmall.copy(
        fontFamily = MaterialTheme.typography.titleLarge.fontFamily,
        fontSize = 9.sp,
        lineHeight = 10.sp,
        color = scheme.onSurfaceVariant,
        fontFeatureSettings = TabularFigures,
    )

    val wipe = remember { Animatable(1f) }
    val stamp = remember { Animatable(1f) }
    var shownLevel by remember { mutableIntStateOf(level) }
    LaunchedEffect(level) {
        if (level <= shownLevel) {
            shownLevel = level
            return@LaunchedEffect
        }
        shownLevel = level
        stamp.snapTo(0f)
        if (reduced) {
            stamp.animateTo(1f, tween(150, easing = LinearEasing))
        } else {
            wipe.snapTo(0f)
            wipe.animateTo(1f, tween(PAGE_TURN_MILLIS, easing = FunfolioEasing.Standard))
            stamp.animateTo(1f, tween(STAMP_MILLIS, easing = FunfolioEasing.Overshoot))
        }
    }
    val numeral = remember(shownLevel, numeralStyle) { measurer.measure(shownLevel.toString(), numeralStyle) }

    Canvas(modifier.clearAndSetSemantics { }) {
        val count = metronomeTickCount(level)
        val litIndex = metronomeLitTick(step, count)
        val padding = TICK_PADDING.toPx()
        val usable = size.height - padding * 2f
        val thickness = TICK_THICKNESS.toPx()
        for (i in 0 until count) {
            val y = padding + if (count == 1) usable / 2f else usable * i / (count - 1)
            val isLit = i == litIndex
            val length = (if (isLit) LIT_TICK else IDLE_TICK).toPx()
            // Ticks hang from the margin's well-side edge.
            drawRect(
                color = if (isLit) lit else idle,
                topLeft = Offset(size.width - length, y - thickness / 2f),
                size = Size(length, thickness),
            )
        }
        // The page turn: a sheet of paper wipes down the margin.
        if (wipe.value < 1f) {
            drawRect(paper, size = Size(size.width, size.height * (1f - wipe.value)))
        }
        val s = STAMP_START_SCALE + (1f - STAMP_START_SCALE) * stamp.value
        val origin = Offset(size.width - numeral.size.width, -NUMERAL_RISE.toPx() - numeral.size.height / 2f)
        scale(s, pivot = origin + Offset(numeral.size.width / 2f, numeral.size.height / 2f)) {
            drawText(numeral, topLeft = origin, alpha = stamp.value.coerceIn(0f, 1f))
        }
    }
}

/** Ticks on the margin: six per level above the first, at least six, at most 36. */
internal fun metronomeTickCount(level: Int): Int = (6 * (level - 1)).coerceIn(MIN_TICKS, MAX_TICKS)

/** The lit tick for [step] gravity steps: it walks down the margin and wraps. */
internal fun metronomeLitTick(step: Int, count: Int): Int = step.coerceAtLeast(0).mod(count.coerceAtLeast(1))

private const val MIN_TICKS = 6
private const val MAX_TICKS = 36
private val TICK_PADDING = 4.dp
private val TICK_THICKNESS = 1.5.dp
private val IDLE_TICK = 5.dp
private val LIT_TICK = 10.dp
private val NUMERAL_RISE = 7.dp
internal const val PAGE_TURN_MILLIS = 300
private const val STAMP_MILLIS = 220
private const val STAMP_START_SCALE = 1.3f
