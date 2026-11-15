package ge.yet.game.uikit.game

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import ge.yet.game.uikit.theme.InkMark
import ge.yet.game.uikit.theme.InkMarkDark
import ge.yet.game.uikit.theme.Piece6Dark
import ge.yet.game.uikit.theme.StoneGray
import ge.yet.game.uikit.theme.pieceColor

/**
 * The pressed glyphs shared by every game. Each piece color has one mark, so
 * color is never the only signal. The first [FamilyMarkCount] are the family
 * marks of pieces 1–6; [Slash] belongs to the seventh piece (StoneGray), which
 * only Falling Blocks uses.
 */
enum class PieceMark { Dot, Bar, Ring, Cross, Chevron, Square, Slash }

/** The six family marks, before [PieceMark.Slash]. */
const val FamilyMarkCount = 6

/** Colour id of the seventh piece: StoneGray with the slash mark. */
const val SeventhPieceId = 7

/** The mark of piece [colorId]: the family marks for 1..6, the slash for 7; other ids wrap over 1..6. */
fun pieceMark(colorId: Int): PieceMark =
    if (colorId == SeventhPieceId) PieceMark.Slash else PieceMark.entries[(colorId - 1).mod(FamilyMarkCount)]

/**
 * Piece [colorId]'s fill, with DarkWarm (6) lifted to [Piece6Dark] on true
 * black, and StoneGray for the seventh piece.
 */
fun themedPieceColor(colorId: Int, isDark: Boolean): Color = when {
    colorId == SeventhPieceId -> StoneGray
    isDark && colorId == 6 -> Piece6Dark
    else -> pieceColor(colorId)
}

/** Ivory ink on dark pieces, NearBlack ink on light ones (Ochre, Blue, Piece6Dark). */
fun inkMarkFor(fill: Color): Color = if (fill.luminance() > InkLuminanceThreshold) InkMarkDark else InkMark

private const val InkLuminanceThreshold = 0.25f

/** Mark size relative to its cell. */
const val PieceMarkCellFraction = 0.4f

/**
 * Draws [mark] centred on [center] inside a cell of [cellSize] px. The glyph
 * spans [PieceMarkCellFraction] of the cell. With [doubled], two half-size
 * glyphs sit side by side (Fruit Merge tiers 7–10).
 */
fun DrawScope.drawPieceMark(
    mark: PieceMark,
    center: Offset,
    cellSize: Float,
    color: Color,
    doubled: Boolean = false,
) {
    if (doubled) {
        val offset = cellSize * PieceMarkCellFraction * 0.32f
        val half = cellSize * 0.62f
        drawSingleMark(mark, center - Offset(offset, 0f), half, color)
        drawSingleMark(mark, center + Offset(offset, 0f), half, color)
    } else {
        drawSingleMark(mark, center, cellSize, color)
    }
}

private fun DrawScope.drawSingleMark(mark: PieceMark, center: Offset, cellSize: Float, color: Color) {
    val extent = cellSize * PieceMarkCellFraction
    val stroke = (extent * 0.18f).coerceAtLeast(1f)
    when (mark) {
        PieceMark.Dot -> drawCircle(color, radius = extent * 0.25f, center = center)
        PieceMark.Bar -> drawRoundRect(
            color = color,
            topLeft = center - Offset(extent / 2f, stroke),
            size = Size(extent, stroke * 2f),
            cornerRadius = CornerRadius(stroke),
        )
        PieceMark.Ring -> drawCircle(
            color = color,
            radius = extent * 0.35f - stroke / 2f,
            center = center,
            style = Stroke(stroke * 1.4f),
        )
        PieceMark.Cross -> {
            val h = extent * 0.4f
            drawLine(color, center - Offset(h, 0f), center + Offset(h, 0f), stroke * 1.4f, StrokeCap.Round)
            drawLine(color, center - Offset(0f, h), center + Offset(0f, h), stroke * 1.4f, StrokeCap.Round)
        }
        PieceMark.Chevron -> {
            val w = extent * 0.4f
            val h = extent * 0.22f
            val path = Path().apply {
                moveTo(center.x - w, center.y + h)
                lineTo(center.x, center.y - h)
                lineTo(center.x + w, center.y + h)
            }
            drawPath(path, color, style = Stroke(stroke * 1.4f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        PieceMark.Slash -> {
            val h = extent * 0.36f
            drawLine(color, center + Offset(-h, h), center + Offset(h, -h), stroke * 1.4f, StrokeCap.Round)
        }
        PieceMark.Square -> {
            val side = extent * 0.7f
            drawRoundRect(
                color = color,
                topLeft = center - Offset(side / 2f, side / 2f),
                size = Size(side, side),
                cornerRadius = CornerRadius(stroke * 0.6f),
                style = Stroke(stroke),
            )
        }
    }
}
