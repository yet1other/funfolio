package ge.yet.game.checkers.ui.piece

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import ge.yet.game.checkers.domain.rules.CheckersColor
import ge.yet.game.checkers.domain.rules.CheckersPiece
import ge.yet.game.checkers.ui.board.CheckersBoardColors
import ge.yet.game.uikit.game.PieceMark
import ge.yet.game.uikit.game.drawPieceMark

/** Disc geometry and strokes for one cell size, built once so drawing allocates nothing. */
internal class DiscStyle(cell: Float, density: Float, colors: CheckersBoardColors) {
    /** Paper discs are 78% of the cell. */
    val radius = cell * 0.39f
    val kingRadius = radius * 0.86f
    /** The king's second disc sits 3 dp higher. */
    val kingLift = 3f * density
    val bevel = 1f * density
    val outline = Stroke(width = colors.whiteOutlineWidthDp * density)
    val inner = Stroke(width = 1.5f * density)
    /** The inner ring of a Black disc is inset 2 dp. */
    val innerInset = 2f * density + 1.5f * density / 2f
    val markCell = cell * 0.62f
}

/**
 * Draws a paper disc for [piece] centred on [center]. White is a single
 * contour, Black a double contour (an inner ring); a king is a second, smaller
 * disc stacked 3 dp up with the Cross mark on top, so man and king differ by
 * layer and mark as well as by colour. [kingDrop] runs 0..1 while the second
 * layer drops on at promotion; [scale] lifts or shrinks the whole piece.
 */
internal fun DrawScope.drawDisc(
    piece: CheckersPiece,
    center: Offset,
    colors: CheckersBoardColors,
    style: DiscStyle,
    alpha: Float = 1f,
    scale: Float = 1f,
    kingDrop: Float = 1f,
) {
    if (alpha <= 0f || scale <= 0f) return
    scale(scale, scale, pivot = center) {
        drawLayer(piece.color, center, style.radius, colors, style, alpha)
        if (piece.king && kingDrop > 0f) {
            val top = center - Offset(0f, style.kingLift + (1f - kingDrop) * style.radius)
            drawLayer(piece.color, top, style.kingRadius, colors, style, alpha * kingDrop)
            val ink = if (piece.color == CheckersColor.WHITE) colors.whiteOutline else colors.blackInner
            drawPieceMark(PieceMark.Cross, top, style.markCell, ink.copy(alpha = ink.alpha * alpha * kingDrop))
        }
    }
}

private fun DrawScope.drawLayer(
    color: CheckersColor,
    center: Offset,
    radius: Float,
    colors: CheckersBoardColors,
    style: DiscStyle,
    alpha: Float,
) {
    if (colors.bevelShade.alpha > 0f) {
        drawCircle(colors.bevelShade, radius, center + Offset(style.bevel, style.bevel), alpha = alpha)
    }
    if (color == CheckersColor.WHITE) {
        drawCircle(colors.whiteFill, radius, center, alpha = alpha)
        drawCircle(colors.whiteOutline, radius - style.outline.width / 2f, center, alpha = alpha, style = style.outline)
    } else {
        drawCircle(colors.blackFill, radius, center, alpha = alpha)
        drawCircle(colors.blackInner, radius - style.innerInset, center, alpha = alpha, style = style.inner)
    }
}
