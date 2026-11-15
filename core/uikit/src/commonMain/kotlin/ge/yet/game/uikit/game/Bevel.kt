package ge.yet.game.uikit.game

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ge.yet.game.uikit.theme.AnthropicNearBlack
import ge.yet.game.uikit.theme.FunfolioShapeTokens
import ge.yet.game.uikit.theme.Ivory

/** Light top edge of a paper tile. */
val BevelHighlight: Color = Ivory.copy(alpha = 0.30f)

/** Shaded bottom edge of a paper tile. */
val BevelShade: Color = AnthropicNearBlack.copy(alpha = 0.18f)

/**
 * Draws one paper tile: a [fill] rounded rectangle with xs 4 corners, a 2 dp
 * Ivory top edge and a 2 dp NearBlack bottom edge. A pressed tile, not a jewel:
 * no gradient, no gloss and no shadow.
 */
fun DrawScope.drawPaperTile(
    fill: Color,
    topLeft: Offset,
    size: Size,
    cornerRadius: Dp = FunfolioShapeTokens.xs,
    edge: Dp = 2.dp,
    alpha: Float = 1f,
) {
    val radius = CornerRadius(cornerRadius.toPx())
    val edgePx = edge.toPx().coerceAtMost(size.height / 4f)
    val tile = Path().apply { addRoundRect(RoundRect(topLeft.x, topLeft.y, topLeft.x + size.width, topLeft.y + size.height, radius)) }
    drawPath(tile, fill, alpha = alpha)
    clipPath(tile) {
        drawRect(BevelHighlight, topLeft = topLeft, size = Size(size.width, edgePx), alpha = alpha)
        drawRect(
            BevelShade,
            topLeft = Offset(topLeft.x, topLeft.y + size.height - edgePx),
            size = Size(size.width, edgePx),
            alpha = alpha,
        )
    }
}

/**
 * [color] with its saturation scaled to [saturation] (1 unchanged, 0 grey),
 * keeping its luminance. Used for the game-over sweep.
 */
fun desaturate(color: Color, saturation: Float): Color {
    val s = saturation.coerceIn(0f, 1f)
    if (s >= 1f) return color
    val grey = 0.2126f * color.red + 0.7152f * color.green + 0.0722f * color.blue
    return Color(
        red = grey + (color.red - grey) * s,
        green = grey + (color.green - grey) * s,
        blue = grey + (color.blue - grey) * s,
        alpha = color.alpha,
    )
}

/**
 * A paper tile with its piece mark: the common way to draw piece [colorId].
 * Ghost previews pass [alpha] 0.35 for the fill; the mark keeps [markAlpha].
 */
fun DrawScope.drawMarkedPiece(
    colorId: Int,
    isDark: Boolean,
    topLeft: Offset,
    size: Size,
    alpha: Float = 1f,
    markAlpha: Float = alpha,
    saturation: Float = 1f,
) {
    val fill = desaturate(themedPieceColor(colorId, isDark), saturation)
    drawPaperTile(fill, topLeft, size, alpha = alpha)
    val ink = inkMarkFor(fill)
    drawPieceMark(
        mark = pieceMark(colorId),
        center = Offset(topLeft.x + size.width / 2f, topLeft.y + size.height / 2f),
        cellSize = minOf(size.width, size.height),
        color = ink.copy(alpha = ink.alpha * markAlpha),
    )
}
