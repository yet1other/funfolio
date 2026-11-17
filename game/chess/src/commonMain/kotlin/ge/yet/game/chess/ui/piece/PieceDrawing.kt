package ge.yet.game.chess.ui.piece

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import ge.yet.game.chess.domain.rules.ChessColor
import ge.yet.game.chess.domain.rules.ChessPiece
import ge.yet.game.chess.domain.rules.ChessPieceType
import ge.yet.game.chess.ui.board.ChessBoardColors

/**
 * Stroke styles for one piece size, built once per size so drawing allocates nothing.
 * Widths are in unit-square space (the piece is drawn scaled to [sizePx]).
 */
internal class PieceStrokes(sizePx: Float, density: Float, colors: ChessBoardColors) {
    private val px = 1f / sizePx
    val bevelOffset = density * px
    val outline = Stroke(width = colors.whiteOutlineWidthDp * density * px, join = StrokeJoin.Round)
    val inner = Stroke(width = 1.5f * density * px, join = StrokeJoin.Round)
    val foldWidth = 1.5f * density * px
    /** Inset of the inner line: 2 dp on each side, as a scale about the centre. */
    val innerScale = 1f - (4f * density * px).coerceAtMost(0.2f)
}

/**
 * Draws [piece] in the [size] px square at [topLeft]. White is a single contour
 * (an outline), Black a double contour (an inner line inset 2 dp), so the side
 * never depends on colour alone. [scaleX]/[scaleY] squash the piece for the flip
 * and turn motions; [alpha] fades it.
 */
internal fun DrawScope.drawChessPiece(
    piece: ChessPiece,
    topLeft: Offset,
    size: Float,
    colors: ChessBoardColors,
    strokes: PieceStrokes,
    alpha: Float = 1f,
    scaleX: Float = 1f,
    scaleY: Float = 1f,
) {
    if (alpha <= 0f || scaleX <= 0f || scaleY <= 0f) return
    val path = PieceShapes.outline(piece.type)
    val unitPx = size
    translate(topLeft.x, topLeft.y) {
        scale(scaleX, scaleY, pivot = Offset(size * 0.5f, size * 0.84f)) {
            scale(unitPx, unitPx, pivot = Offset.Zero) {
                if (colors.bevelShade.alpha > 0f) {
                    // The bevel's shaded edge: the cut sits 1 dp proud of the paper.
                    translate(strokes.bevelOffset, strokes.bevelOffset) {
                        drawPath(path, colors.bevelShade, alpha = alpha)
                    }
                }
                if (piece.color == ChessColor.WHITE) {
                    drawPath(path, colors.whiteFill, alpha = alpha, style = Fill)
                    drawPath(path, colors.whiteOutline, alpha = alpha, style = strokes.outline)
                } else {
                    drawPath(path, colors.blackFill, alpha = alpha, style = Fill)
                    // Inner line inset 2 dp: the same cut, shrunk about the piece's centre.
                    scale(strokes.innerScale, strokes.innerScale, pivot = InnerPivot) {
                        drawPath(path, colors.blackInner, alpha = alpha, style = strokes.inner)
                    }
                }
                if (piece.type == ChessPieceType.KNIGHT) {
                    val fold = if (piece.color == ChessColor.WHITE) colors.whiteOutline else colors.blackInner
                    drawLine(
                        color = fold,
                        start = PieceShapes.knightFoldStart,
                        end = PieceShapes.knightFoldEnd,
                        strokeWidth = strokes.foldWidth,
                        cap = StrokeCap.Round,
                        alpha = alpha,
                    )
                }
            }
        }
    }
}

private val InnerPivot = Offset(0.5f, 0.52f)
