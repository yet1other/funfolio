package ge.yet.game.chess.ui.board

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import dev.icerock.moko.resources.compose.stringResource
import ge.yet.game.chess.domain.model.ChessPly
import ge.yet.game.chess.domain.rules.ChessSquare
import ge.yet.game.chess.generated.resources.MR
import ge.yet.game.chess.generated.resources.chess_cell_empty
import ge.yet.game.chess.generated.resources.chess_cell_piece
import ge.yet.game.chess.generated.resources.chess_state_capture
import ge.yet.game.chess.generated.resources.chess_state_check
import ge.yet.game.chess.generated.resources.chess_state_last_from
import ge.yet.game.chess.generated.resources.chess_state_legal
import ge.yet.game.chess.generated.resources.chess_state_selected
import ge.yet.game.chess.ui.common.colorRes
import ge.yet.game.chess.ui.common.moveAnnouncement
import ge.yet.game.chess.ui.common.pieceRes
import kotlin.math.roundToInt

internal const val CellTagPrefix = "chess_cell_"

/**
 * One invisible node per cell over the board Canvas, so a screen reader reads
 * "e4, white knight, selected" and can play with double-tap (tap-tap, no
 * gesture). Pointer input stays on the Canvas; these nodes carry only semantics.
 */
@Composable
internal fun ChessBoardSemantics(model: ChessBoardModel, geometry: BoardGeometry, onTap: (Int) -> Unit) {
    val density = LocalDensity.current
    val cellDp = with(density) { geometry.cell.toDp() }
    val selected = stringResource(MR.strings.chess_state_selected)
    val legal = stringResource(MR.strings.chess_state_legal)
    val capture = stringResource(MR.strings.chess_state_capture)
    val check = stringResource(MR.strings.chess_state_check)
    val last = model.lastPlies.lastOrNull()
    val lastFrom = last?.let { stringResource(MR.strings.chess_state_last_from, ChessSquare.name(it.move.from)) }
    for (square in 0 until 64) {
        val name = ChessSquare.name(square)
        val piece = model.pieces[square]
        val base = if (piece == null) {
            stringResource(MR.strings.chess_cell_empty, name)
        } else {
            stringResource(MR.strings.chess_cell_piece, name, stringResource(colorRes(piece.color)).lowercase(), stringResource(pieceRes(piece.type)))
        }
        val states = buildList {
            if (square == model.selected) add(selected)
            model.targets.firstOrNull { it.to == square }?.let { add(if (piece != null) capture else legal) }
            if (square == model.checkedKing) add(check)
            if (last != null && square == last.move.to && lastFrom != null) add(lastFrom)
        }
        val description = (listOf(base) + states).joinToString(", ")
        Box(
            Modifier
                .offset { IntOffset(geometry.cellLeft(square).roundToInt(), geometry.cellTop(square).roundToInt()) }
                .size(cellDp)
                .testTag("$CellTagPrefix$name")
                .semantics {
                    contentDescription = description
                    role = Role.Button
                    onClick { onTap(square); true }
                },
        )
    }
}

/** Speaks the last ply politely, once per ply: "White knight g1 to f3 (Nf3)". */
@Composable
internal fun MoveAnnouncer(ply: ChessPly?) {
    if (ply == null) return
    val text = moveAnnouncement(ply)
    Box(Modifier.size(with(LocalDensity.current) { 1f.toDp() }).semantics {
        contentDescription = text
        liveRegion = LiveRegionMode.Polite
    })
}
