package ge.yet.game.dominoes.ui.table

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import ge.yet.game.dominoes.component.game.DominoesVisualEvent
import ge.yet.game.uikit.game.PieceMark
import ge.yet.game.uikit.game.drawPieceMark
import ge.yet.game.uikit.motion.MotionTokens
import ge.yet.game.uikit.theme.TabularFigures

/** Each seat's mark on the rail and its plate: you `Dot`; opponents `Bar`, `Ring` and `Cross`. */
internal fun seatMark(seat: Int): PieceMark = when (seat) {
    0 -> PieceMark.Dot
    1 -> PieceMark.Bar
    2 -> PieceMark.Ring
    else -> PieceMark.Cross
}

/**
 * The tally rail, the signature element: a 28 dp ruled margin across the
 * board. A 6 dp tick every 5 points, a 10 dp tick with its numeral every 25, a
 * doubled tick at [target]; each player is a 16 dp disc riding at their score
 * with their `PieceMark`, stacked 6 dp apart on a tie. After a round the
 * winner's disc travels to its new score (`combo` 600; a 150 ms fade in
 * reduced motion). The rail is one accessibility node, [description].
 */
@Composable
internal fun DominoesTallyRail(
    scores: List<Int>,
    target: Int,
    colors: DominoesColors,
    event: DominoesVisualEvent?,
    reducedMotion: Boolean,
    description: String,
    modifier: Modifier = Modifier,
) {
    val measurer = rememberTextMeasurer(cacheSize = 8)
    val fontScale = LocalDensity.current.fontScale
    // labelSmall's face at the canvas's 9 sp, so a numeral fits the 10 dp under the baseline; the rail
    // keeps its 28 dp at large type, so the numerals do not scale (the rail node reads the scores).
    val numeral = MaterialTheme.typography.labelSmall.copy(
        fontSize = (NUMERAL_SP / fontScale).sp,
        lineHeight = (NUMERAL_SP / fontScale).sp,
        fontFeatureSettings = TabularFigures,
    )
    val travel = remember { Animatable(1f) }
    var moving by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    LaunchedEffect(event?.id, reducedMotion) {
        val points = event as? DominoesVisualEvent.RoundPoints ?: return@LaunchedEffect
        moving = points.seat to points.points
        travel.snapTo(0f)
        travel.animateTo(1f, MotionTokens.Combo.spec(reducedMotion, durationMillis = RAIL_TRAVEL_MILLIS))
        moving = null
    }
    Canvas(modifier.clearAndSetSemantics { contentDescription = description }) {
        drawRail(scores, target, colors, measurer, numeral.copy(color = colors.railInk), moving, travel.value, reducedMotion)
    }
}

private fun DrawScope.drawRail(
    scores: List<Int>,
    target: Int,
    colors: DominoesColors,
    measurer: TextMeasurer,
    numeral: TextStyle,
    moving: Pair<Int, Int>?,
    t: Float,
    reducedMotion: Boolean,
) {
    val dp = density
    val left = RAIL_INSET_DP * dp
    val width = size.width - 2 * left
    val baseline = BASELINE_DP * dp
    fun x(score: Float) = left + width * (score / target).coerceIn(0f, 1f)
    val hair = 1f * dp
    drawLine(colors.railInk, Offset(left, baseline), Offset(left + width, baseline), hair)
    for (v in 0..target step 5) {
        val big = v % 25 == 0
        val px = x(v.toFloat())
        drawLine(colors.railInk, Offset(px, baseline), Offset(px, baseline - (if (big) 10f else 6f) * dp), hair)
        if (big && v > 0 && v < target) {
            val layout = measurer.measure(v.toString(), numeral)
            drawText(layout, topLeft = Offset(px - layout.size.width / 2f, baseline + 0.5f * dp))
        }
    }
    // The doubled tick at the target.
    val end = x(target.toFloat()) - 3f * dp
    drawLine(colors.railInk, Offset(end, baseline), Offset(end, baseline - 10f * dp), hair)

    // Markers: ties stack 6 dp apart, centred on the rail's marker line.
    val shown = scores.mapIndexed { seat, score ->
        val from = if (moving?.first == seat) score - moving.second else score
        val value = if (moving?.first == seat && !reducedMotion) from + (score - from) * t else score.toFloat()
        Triple(seat, value, if (moving?.first == seat && reducedMotion) t else 1f)
    }
    val groups = shown.groupBy { (it.second * 10).toInt() }
    val radius = MARKER_DP / 2f * dp
    val ring = Stroke(1.5f * dp)
    for (group in groups.values) {
        group.forEachIndexed { i, (seat, value, alpha) ->
            val cy = (MARKER_Y_DP + (i - (group.size - 1) / 2f) * TIE_STEP_DP) * dp
            val center = Offset(x(value), cy)
            drawCircle(colors.markerFill, radius, center, alpha = alpha)
            drawCircle(colors.markerInk, radius - ring.width / 2f, center, style = ring, alpha = alpha)
            drawPieceMark(seatMark(seat), center, MARK_CELL_DP * dp, colors.markerInk.copy(alpha = alpha))
        }
    }
}

internal const val RAIL_HEIGHT_DP = 28f
private const val RAIL_INSET_DP = 8f
private const val BASELINE_DP = 17f
private const val MARKER_Y_DP = 9f
private const val MARKER_DP = 16f
private const val TIE_STEP_DP = 6f
private const val MARK_CELL_DP = 20f
internal const val RAIL_TRAVEL_MILLIS = 600
private const val NUMERAL_SP = 9f
