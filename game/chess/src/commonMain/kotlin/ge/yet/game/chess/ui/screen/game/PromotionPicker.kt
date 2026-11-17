package ge.yet.game.chess.ui.screen.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.compose.stringResource
import ge.yet.game.chess.domain.rules.ChessColor
import ge.yet.game.chess.domain.rules.ChessPiece
import ge.yet.game.chess.domain.rules.ChessPieceType
import ge.yet.game.chess.generated.resources.MR
import ge.yet.game.chess.generated.resources.chess_promote_to
import ge.yet.game.chess.ui.board.BoardGeometry
import ge.yet.game.chess.ui.board.ChessBoardColors
import ge.yet.game.chess.ui.common.pieceRes
import ge.yet.game.chess.ui.common.rememberChessChromeColors
import ge.yet.game.chess.ui.piece.PieceStrokes
import ge.yet.game.chess.ui.piece.drawChessPiece
import kotlin.math.roundToInt

internal const val PromotionTileTag = "chess_promotion_tile"

private val Choices = listOf(ChessPieceType.QUEEN, ChessPieceType.ROOK, ChessPieceType.BISHOP, ChessPieceType.KNIGHT)

/**
 * The inline picker (canvas `promo`): one Ivory (dark #252523) card with 14 dp
 * corners and a hairline, 4 dp padding, holding four tiles (Q, R, B, N) 2 dp
 * apart; the queen tile is pre-highlighted. It starts 4 dp left of the
 * promotion cell and grows away from the board edge, clamped inside the board.
 * Each tile is at least 48 dp. Tapping outside, or Back, cancels the move (the
 * store handles both). When the board is shorter than the column the tiles
 * form a 2 × 2 block.
 */
@Composable
internal fun PromotionPicker(
    to: Int,
    color: ChessColor,
    geometry: BoardGeometry,
    colors: ChessBoardColors,
    onPick: (ChessPieceType?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val chrome = rememberChessChromeColors()
    val tile = maxOf(geometry.cell * 0.86f, with(density) { 48.dp.toPx() })
    val pad = with(density) { 4.dp.toPx() }
    val gap = with(density) { 2.dp.toPx() }
    val vertical = geometry.boardSize >= tile * 4 + gap * 3 + pad * 2
    val cols = if (vertical) 1 else 2
    val rows = if (vertical) 4 else 2
    val width = tile * cols + gap * (cols - 1) + pad * 2
    val height = tile * rows + gap * (rows - 1) + pad * 2
    val cell = geometry.cellRect(to)
    // Grow away from the edge: down from a top-row cell, up from a bottom-row cell.
    val growDown = geometry.row(to) < 4
    val edge = with(density) { 2.dp.toPx() }
    val rawTop = if (growDown) cell.top + edge else cell.bottom - edge - height
    val top = rawTop.coerceIn(0f, geometry.boardSize - height)
    val left = (cell.left - pad).coerceIn(geometry.margin, geometry.margin + geometry.boardSize - width)
    val pieceSize = tile - with(density) { 12.dp.toPx() }
    val strokes = remember(pieceSize, density.density, colors) { PieceStrokes(pieceSize, density.density, colors) }
    val shape = RoundedCornerShape(14.dp)

    Box(modifier.fillMaxSize().clickable(onClickLabel = null, onClick = { onPick(null) })) {
        Box(
            Modifier
                .offset { IntOffset(left.roundToInt(), top.roundToInt()) }
                .size(with(density) { width.toDp() }, with(density) { height.toDp() })
                .background(chrome.chip, shape)
                .border(1.dp, chrome.stripLine, shape),
        )
        Choices.forEachIndexed { index, type ->
            val col = if (vertical) 0 else index % 2
            val row = if (vertical) (if (growDown) index else 3 - index) else index / 2
            val description = stringResource(MR.strings.chess_promote_to, stringResource(pieceRes(type)))
            val piece = ChessPiece.of(color, type)
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset((left + pad + col * (tile + gap)).roundToInt(), (top + pad + row * (tile + gap)).roundToInt())
                    }
                    .size(with(density) { tile.toDp() })
                    .background(if (type == ChessPieceType.QUEEN) chrome.pickerHighlight else Color.Transparent, RoundedCornerShape(8.dp))
                    .clickable { onPick(type) }
                    .semantics {
                        role = Role.Button
                        contentDescription = description
                    }
                    .testTag("${PromotionTileTag}_${type.name.lowercase()}"),
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    drawChessPiece(piece, Offset((size.width - pieceSize) / 2f, (size.height - pieceSize) / 2f), pieceSize, colors, strokes)
                }
            }
        }
    }
}
