package ge.yet.game.checkers.ui.piece

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import ge.yet.game.checkers.domain.rules.CheckersColor
import ge.yet.game.checkers.domain.rules.CheckersPiece
import ge.yet.game.checkers.ui.board.CheckersBoardColors

/**
 * Disc geometry for one cell size in the canvas's 40-unit cell
 * (CheckersBoard.dc.html), built once so drawing allocates nothing.
 */
internal class DiscStyle(cell: Float, density: Float, colors: CheckersBoardColors) {
    private val unit = cell / 40f

    /** The base disc: radius 15.5 units. */
    val radius = 15.5f * unit

    /** A king's base disc sits 3 units low (y = 23) and its second layer 3 units high (y = 17). */
    val kingShift = 3f * unit
    val kingRadius = 13f * unit

    /** Black's inner contour: radius 11 units, 1.5 units wide. */
    val innerRadius = 11f * unit
    val inner = Stroke(width = 1.5f * unit)

    /** The outline: 2 units for White, 1.2 for Black, in NearBlack. */
    val whiteOutline = Stroke(width = 2f * unit)
    val blackOutline = Stroke(width = 1.2f * unit)

    /** The king's cross: two 10-unit strokes, 2.4 units wide, round caps. */
    val crossArm = 5f * unit
    val crossWidth = 2.4f * unit

    val bevel = 1f * density

    /** The must-capture ring: radius 18.5 units, 2.4 wide, dashed 4/3 units. */
    val mustRadius = 18.5f * unit
    val mustRing = Stroke(width = 2.4f * unit, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f * unit, 3f * unit)))

    val outlineInk = colors.whiteOutline
}

/**
 * Draws a paper disc for [piece] with its cell centre at [center]. White is a
 * single contour, Black a double contour (an inner ring). A king is two paper
 * layers: the base disc moves 3 units down and a second, smaller disc sits 3
 * units up with the cross on it, so man and king differ by layer and mark as
 * well as by colour. [kingDrop] runs 0..1 while the second layer drops on at
 * promotion; [scale] lifts or shrinks the whole piece.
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
    val king = piece.king && kingDrop > 0f
    scale(scale, scale, pivot = center) {
        val base = if (king) center + Offset(0f, style.kingShift) else center
        drawLayer(piece.color, base, style.radius, colors, style, alpha, innerRing = true)
        if (king) {
            val top = center - Offset(0f, style.kingShift + (1f - kingDrop) * style.radius)
            val layerAlpha = alpha * kingDrop
            drawLayer(piece.color, top, style.kingRadius, colors, style, layerAlpha, innerRing = false)
            val ink = if (piece.color == CheckersColor.WHITE) colors.whiteOutline else colors.blackInner
            val a = style.crossArm
            drawLine(ink, top - Offset(0f, a), top + Offset(0f, a), style.crossWidth, StrokeCap.Round, alpha = layerAlpha)
            drawLine(ink, top - Offset(a, 0f), top + Offset(a, 0f), style.crossWidth, StrokeCap.Round, alpha = layerAlpha)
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
    innerRing: Boolean,
) {
    if (colors.bevelShade.alpha > 0f) {
        drawCircle(colors.bevelShade, radius, center + Offset(style.bevel, style.bevel), alpha = alpha)
    }
    if (color == CheckersColor.WHITE) {
        drawCircle(colors.whiteFill, radius, center, alpha = alpha)
        drawCircle(style.outlineInk, radius, center, alpha = alpha, style = style.whiteOutline)
    } else {
        drawCircle(colors.blackFill, radius, center, alpha = alpha)
        drawCircle(style.outlineInk, radius, center, alpha = alpha, style = style.blackOutline)
        if (innerRing) drawCircle(colors.blackInner, style.innerRadius, center, alpha = alpha, style = style.inner)
    }
}
