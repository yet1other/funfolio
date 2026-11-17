package ge.yet.game.chess.ui.screen.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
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
import ge.yet.game.chess.ui.piece.PieceStrokes
import ge.yet.game.chess.ui.piece.drawChessPiece
import kotlin.math.roundToInt

internal const val PromotionTileTag = "chess_promotion_tile"

private val Choices = listOf(ChessPieceType.QUEEN, ChessPieceType.ROOK, ChessPieceType.BISHOP, ChessPieceType.KNIGHT)

/**
 * The inline picker: four tiles (Q, R, B, N) over the promotion cell, growing
 * away from the board edge and clamped inside the board. Each tile is at least
 * 48 dp. Tapping outside, or Back, cancels the move (the store handles both).
 * When the board is narrower than 4 × 48 dp the tiles form a 2 × 2 block.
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
    val tile = maxOf(geometry.cell, with(density) { 48.dp.toPx() })
    val vertical = geometry.boardSize >= tile * 4
    val cols = if (vertical) 1 else 2
    val rows = if (vertical) 4 else 2
    val width = tile * cols
    val height = tile * rows
    val cell = geometry.cellRect(to)
    // Grow away from the edge: down from a top-row cell, up from a bottom-row cell.
    val growDown = geometry.row(to) < 4
    val rawTop = if (growDown) cell.top else cell.bottom - height
    val top = rawTop.coerceIn(0f, geometry.boardSize - height)
    val left = (cell.center.x - width / 2f).coerceIn(geometry.margin, geometry.margin + geometry.boardSize - width)
    val strokes = remember(tile, density.density, colors) { PieceStrokes(tile * 0.8f, density.density, colors) }

    Box(modifier.fillMaxSize().clickable(onClickLabel = null, onClick = { onPick(null) })) {
        Choices.forEachIndexed { index, type ->
            val col = if (vertical) 0 else index % 2
            val row = if (vertical) (if (growDown) index else 3 - index) else index / 2
            val description = stringResource(MR.strings.chess_promote_to, stringResource(pieceRes(type)))
            val piece = ChessPiece.of(color, type)
            Box(
                modifier = Modifier
                    .offset { IntOffset((left + col * tile).roundToInt(), (top + row * tile).roundToInt()) }
                    .size(with(density) { tile.toDp() })
                    .padding(2.dp)
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(8.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
                    .clickable { onPick(type) }
                    .semantics {
                        role = Role.Button
                        contentDescription = description
                    }
                    .testTag("${PromotionTileTag}_${type.name.lowercase()}"),
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val s = size.minDimension * 0.8f
                    drawChessPiece(piece, Offset((size.width - s) / 2f, (size.height - s) / 2f), s, colors, strokes)
                }
            }
        }
    }
}
