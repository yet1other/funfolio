package ge.yet.game.dominoes.ui.table

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import ge.yet.game.dominoes.component.game.DominoesVisualEvent
import ge.yet.game.dominoes.domain.model.DominoesMove
import ge.yet.game.dominoes.domain.model.LineEnd
import ge.yet.game.dominoes.domain.model.LineOfPlay
import ge.yet.game.dominoes.domain.model.Tile
import ge.yet.game.uikit.motion.MotionTokens
import ge.yet.game.uikit.theme.FunfolioShapeTokens
import kotlin.math.PI
import kotlin.math.sin

/** What the mat shows; all of it comes from the store state. */
@Immutable
internal data class MatModel(
    val line: LineOfPlay,
    val layout: LineLayout,
    /** The selected hand tile and its legal ends (the thin target outlines). */
    val selected: Tile? = null,
    val legalEnds: List<LineEnd> = emptyList(),
    /** The player may act: taps on the ends play, a tap elsewhere drops the selection. */
    val interactive: Boolean = false,
    /** Every legal play of the player, for the ends a dragged tile may go to. */
    val plays: List<DominoesMove.Play> = emptyList(),
) {
    fun endsFor(tile: Tile): List<LineEnd> = plays.filter { it.tile == tile }.map { it.end }

    /** The newest table tile: the only one with the flat last-move tint. */
    val newest: Tile? get() = line.last?.tile
}

/**
 * The mat in one Canvas: the WarmSand (dark Dark150 with `edgeLight`) lg sheet,
 * the line of play with the newest tile tinted flat, the static 6 dp open-end
 * dots, the thin legal-end outlines and the one refused pulse. A tap on an end
 * (its 44 dp hit area) plays the selected tile there; legality is the store's job.
 */
@Composable
internal fun DominoesMat(
    model: MatModel,
    colors: DominoesColors,
    motion: TableMotion,
    matOriginInScreen: () -> Offset,
    event: DominoesVisualEvent?,
    reducedMotion: Boolean,
    onPlayOn: (LineEnd) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current.density
    val cache = remember(density) { TilePathCache(density) }
    val refusal = remember { Animatable(1f) }
    var refusedEnd by remember { mutableStateOf(false) }

    LaunchedEffect(event?.id, reducedMotion) {
        if (event is DominoesVisualEvent.Refused) {
            refusedEnd = true
            refusal.snapTo(0f)
            refusal.animateTo(1f, MotionTokens.Merge.spec(reducedMotion))
            refusedEnd = false
        }
    }

    val latest by rememberUpdatedState(model)
    val play by rememberUpdatedState(onPlayOn)
    val clear by rememberUpdatedState(onClear)
    Canvas(
        modifier.pointerInput(Unit) {
            detectTapGestures { at ->
                val m = latest
                if (!m.interactive) return@detectTapGestures
                val tile = m.selected ?: return@detectTapGestures
                val point = Offset(at.x / density, at.y / density)
                // Any open end takes the tap: a wrong one is refused by the store (the nudge and pulse).
                val ends = if (m.line.isEmpty) m.legalEnds else LineEnd.entries
                val end = m.layout.endAt(point, tile, ends)
                if (end != null) play(end) else clear()
            }
        },
    ) {
        val corner = CornerRadius(FunfolioShapeTokens.lg.toPx())
        drawRoundRect(colors.mat, cornerRadius = corner)
        colors.matEdge?.let { edge ->
            val inset = 20f * density
            drawLine(edge, Offset(inset, 0.5f * density), Offset(size.width - inset, 0.5f * density), 1f * density)
        }
        val layout = model.layout
        val newest = model.newest
        val hidden = motion.flyingTableTile
        for (laid in layout.tiles) {
            if (laid.placement.tile == hidden) continue
            val fill = if (laid.placement.tile == newest) colors.lastTint else colors.face
            drawFaceTile(laid.rect.px(density), laid.upright, laid.first, laid.second, colors, cache, fill = fill)
        }
        drawEnds(model, colors, cache, density, refusal.value.takeIf { refusedEnd })
        drawTargets(model, colors, cache, density, motion, matOriginInScreen())
    }
}

private fun Rect.px(density: Float) = Rect(left * density, top * density, right * density, bottom * density)

/** The static open-end dots; during a refusal they turn the refused colour and pulse once (`merge`). */
private fun DrawScope.drawEnds(model: MatModel, colors: DominoesColors, cache: TilePathCache, density: Float, refusal: Float?) {
    val radius = LineLayout.END_DOT_DP / 2f * density
    for (end in model.layout.ends) {
        val center = end.dot * density
        if (refusal != null && refusal < 1f) {
            drawCircle(colors.refused, radius, center)
            val pulse = 1f + 0.25f * sin(refusal * PI.toFloat())
            drawCircle(colors.refused.copy(alpha = 1f - refusal * refusal), 8f * density * pulse, center, style = cache.target)
        } else {
            drawCircle(colors.mark, radius, center)
        }
    }
}

/**
 * Legal ends: a 1.5 dp mark-ink outline the size of the selected tile's footprint
 * there, with sm 8 corners and no animation. While a tile is dragged, the end it would
 * drop at is filled with the last-tile tint and takes a 2 dp outline.
 */
private fun DrawScope.drawTargets(model: MatModel, colors: DominoesColors, cache: TilePathCache, density: Float, motion: TableMotion, origin: Offset) {
    val dragged = motion.dragTile
    val tile = dragged ?: model.selected ?: return
    val ends = if (dragged != null) model.endsFor(dragged) else model.legalEnds
    val over = if (dragged != null) {
        val p = (motion.dragAt - origin) / density
        model.layout.dropEnd(p, tile, ends)
    } else {
        null
    }
    for (end in ends) {
        val rect = model.layout.slot(end, tile).px(density)
        val inset = cache.target.width / 2f
        if (end == over) drawRoundRect(colors.lastTint, rect.topLeft, rect.size, CornerRadius(cache.targetCorner))
        drawRoundRect(
            colors.mark,
            topLeft = rect.topLeft + Offset(inset, inset),
            size = androidx.compose.ui.geometry.Size(rect.width - 2 * inset, rect.height - 2 * inset),
            cornerRadius = CornerRadius(cache.targetCorner),
            style = if (end == over) cache.refused else cache.target,
        )
    }
}
