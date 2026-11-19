package ge.yet.game.dominoes.ui.table

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp
import ge.yet.game.uikit.game.PieceMark
import ge.yet.game.uikit.game.drawPaperTile
import ge.yet.game.uikit.game.drawPieceMark
import ge.yet.game.uikit.theme.FunfolioShapeTokens
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Pip positions on the 3 × 3 grid of one half (24% / 50% / 76%), by value.
 * The same grid serves every tile size, so a 40 × 20 table tile and a 36 × 72
 * hand tile read alike.
 */
internal val PipGrid: Array<List<Pair<Float, Float>>> = arrayOf(
    emptyList(),
    listOf(0.5f to 0.5f),
    listOf(0.24f to 0.24f, 0.76f to 0.76f),
    listOf(0.24f to 0.24f, 0.5f to 0.5f, 0.76f to 0.76f),
    listOf(0.24f to 0.24f, 0.76f to 0.24f, 0.24f to 0.76f, 0.76f to 0.76f),
    listOf(0.24f to 0.24f, 0.76f to 0.24f, 0.5f to 0.5f, 0.24f to 0.76f, 0.76f to 0.76f),
    listOf(0.24f to 0.24f, 0.76f to 0.24f, 0.24f to 0.5f, 0.76f to 0.5f, 0.24f to 0.76f, 0.76f to 0.76f),
)

/** Pip diameter as a fraction of the half's side (3.6 dp at 20, 4 dp at 22, 6.5 dp in the hand). */
internal const val PIP_FRACTION = 0.18f

/**
 * Pip paths for each half size (in whole pixels) and value, built once and
 * reused for every tile of that size; strokes for one density.
 */
internal class TilePathCache(val density: Float) {
    private val pips = HashMap<Int, Array<Path>>()
    val outline = Stroke(width = 1.5f * density)
    val divider = 1f * density
    val dividerInset = 3f * density
    val corner = FunfolioShapeTokens.xs.value * density
    val tick = Stroke(width = 2f * density)
    val tickLeg = 7f * density
    val tickInset = 3f * density
    val target = Stroke(width = 1.5f * density)
    val refused = Stroke(width = 2f * density)
    val targetCorner = FunfolioShapeTokens.sm.value * density

    /** The pips of [value] in a half [halfPx] square, relative to its top-left corner. */
    fun pips(halfPx: Float, value: Int): Path {
        val key = halfPx.roundToInt()
        val set = pips.getOrPut(key) {
            val s = key.toFloat()
            val radius = max(s * PIP_FRACTION / 2f, 0.5f * density)
            Array(PipGrid.size) { v ->
                Path().apply {
                    for ((gx, gy) in PipGrid[v]) addOval(Rect(Offset(s * gx, s * gy), radius))
                }
            }
        }
        return set[value]
    }
}

/**
 * One face-up tile in [rect] (pixels): the Pressed Paper tile (`drawPaperTile`:
 * xs corners, Ivory top edge, NearBlack bottom edge), the 1.5 dp DarkWarm
 * outline in light mode, the 1 dp divider and the pips. [upright] tiles carry
 * [first] on top; lying ones carry it on the left.
 */
internal fun DrawScope.drawFaceTile(
    rect: Rect,
    upright: Boolean,
    first: Int,
    second: Int,
    colors: DominoesColors,
    cache: TilePathCache,
    fill: Color = colors.face,
    alpha: Float = 1f,
) {
    val corner = minOf(cache.corner, rect.minDimension / 4f)
    drawPaperTile(fill, rect.topLeft, rect.size, cornerRadius = (corner / cache.density).dp, edge = edgeFor(rect, cache), alpha = alpha)
    colors.faceOutline?.let { outline ->
        val inset = cache.outline.width / 2f
        drawRoundRect(
            outline,
            topLeft = rect.topLeft + Offset(inset, inset),
            size = Size(rect.width - 2 * inset, rect.height - 2 * inset),
            cornerRadius = CornerRadius(max(0f, corner - inset)),
            style = if (rect.minDimension < 12f * cache.density) Stroke(cache.outline.width / 2f) else cache.outline,
            alpha = alpha,
        )
    }
    val half = if (upright) rect.width else rect.height
    val inset = minOf(cache.dividerInset, half / 6f)
    if (upright) {
        val y = rect.top + half
        drawLine(colors.divider, Offset(rect.left + inset, y), Offset(rect.right - inset, y), cache.divider, alpha = alpha)
        drawPips(rect.topLeft, half, first, colors, cache, alpha)
        drawPips(Offset(rect.left, y), half, second, colors, cache, alpha)
    } else {
        val x = rect.left + half
        drawLine(colors.divider, Offset(x, rect.top + inset), Offset(x, rect.bottom - inset), cache.divider, alpha = alpha)
        drawPips(rect.topLeft, half, first, colors, cache, alpha)
        drawPips(Offset(x, rect.top), half, second, colors, cache, alpha)
    }
}

private fun DrawScope.drawPips(topLeft: Offset, half: Float, value: Int, colors: DominoesColors, cache: TilePathCache, alpha: Float) {
    if (value == 0) return
    // The cached path is for the whole-pixel size; scale it onto a fractional half.
    val key = half.roundToInt().coerceAtLeast(1).toFloat()
    translate(topLeft.x, topLeft.y) {
        if (key == half) {
            drawPath(cache.pips(half, value), colors.pip, alpha = alpha)
        } else {
            scale(half / key, half / key, pivot = Offset.Zero) { drawPath(cache.pips(key, value), colors.pip, alpha = alpha) }
        }
    }
}

/**
 * A face-down tile (seats, boneyard, draws): OliveGray / StoneGray paper with
 * the `Slash` piece mark in Ivory / NearBlack.
 */
internal fun DrawScope.drawFaceDownTile(rect: Rect, colors: DominoesColors, cache: TilePathCache, alpha: Float = 1f) {
    val corner = minOf(cache.corner, rect.minDimension / 3f)
    drawPaperTile(colors.faceDown, rect.topLeft, rect.size, cornerRadius = (corner / cache.density).dp, edge = edgeFor(rect, cache), alpha = alpha)
    drawPieceMark(PieceMark.Slash, rect.center, rect.maxDimension, colors.faceDownMark.copy(alpha = colors.faceDownMark.alpha * alpha))
}

/** A tile drawn around its centre, turned by [degrees] and squeezed to [scaleX] (a flip). */
internal fun DrawScope.withTileTransform(center: Offset, degrees: Float, scaleX: Float, block: DrawScope.() -> Unit) {
    rotate(degrees, pivot = center) {
        if (scaleX != 1f) scale(scaleX, 1f, pivot = center) { block() } else block()
    }
}

/** The 2 dp bevel edges, thinner on the small seat tiles. */
private fun edgeFor(rect: Rect, cache: TilePathCache) = if (rect.minDimension < 12f * cache.density) 1.dp else 2.dp

/** Four 2 dp mark-ink corner ticks around [rect] (the selected tile). */
internal fun DrawScope.drawCornerTicks(rect: Rect, color: Color, cache: TilePathCache) {
    val i = cache.tickInset
    val l = cache.tickLeg
    val left = rect.left - i
    val top = rect.top - i
    val right = rect.right + i
    val bottom = rect.bottom + i
    val ticks = Path().apply {
        moveTo(left, top + l); lineTo(left, top); lineTo(left + l, top)
        moveTo(right - l, top); lineTo(right, top); lineTo(right, top + l)
        moveTo(right, bottom - l); lineTo(right, bottom); lineTo(right - l, bottom)
        moveTo(left + l, bottom); lineTo(left, bottom); lineTo(left, bottom - l)
    }
    drawPath(ticks, color, style = cache.tick)
}
