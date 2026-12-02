package ge.yet.game.chess.ui.screen.game.sheet

import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import dev.icerock.moko.resources.compose.stringResource
import ge.yet.game.chess.domain.model.ChessPly
import ge.yet.game.chess.domain.rules.ChessColor
import ge.yet.game.chess.generated.resources.MR
import ge.yet.game.chess.generated.resources.chess_black
import ge.yet.game.chess.generated.resources.chess_moves_empty
import ge.yet.game.chess.generated.resources.chess_moves_row
import ge.yet.game.chess.generated.resources.chess_moves_row_black
import ge.yet.game.chess.generated.resources.chess_moves_row_white
import ge.yet.game.chess.generated.resources.chess_moves_title
import ge.yet.game.chess.generated.resources.chess_white
import ge.yet.game.uikit.components.scoresheet.ScoreSheet
import ge.yet.game.uikit.components.scoresheet.ScoreSheetPly
import ge.yet.game.uikit.components.scoresheet.ScoreSheetRow
import ge.yet.game.uikit.components.sheet.ClaudeBottomSheet

/** The full move list as a score sheet in a sheet that opens to almost the full height. */
@Composable
internal fun MoveListSheet(plies: List<ChessPly>, onDismiss: () -> Unit) {
    val sheetPlies = remember(plies) { plies.map { it.toScoreSheetPly() } }
    ClaudeBottomSheet(onDismiss = onDismiss) {
        ScoreSheet(
            title = stringResource(MR.strings.chess_moves_title),
            emptyText = stringResource(MR.strings.chess_moves_empty),
            firstLabel = stringResource(MR.strings.chess_white),
            secondLabel = stringResource(MR.strings.chess_black),
            plies = sheetPlies,
            rowDescription = { rowDescription(it) },
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(MOVE_SHEET_HEIGHT)
                .testTag(ChessSheetTags.Moves),
        )
    }
}

internal fun ChessPly.toScoreSheetPly() = ScoreSheetPly(index = index, first = color == ChessColor.WHITE, notation = san)

@Composable
private fun rowDescription(row: ScoreSheetRow): String {
    val white = row.first
    val black = row.second
    return when {
        white != null && black != null -> stringResource(MR.strings.chess_moves_row, row.number, white.notation, black.notation)
        white != null -> stringResource(MR.strings.chess_moves_row_white, row.number, white.notation)
        else -> stringResource(MR.strings.chess_moves_row_black, row.number, black?.notation.orEmpty())
    }
}

/** The sheet opens to almost the full height. */
private const val MOVE_SHEET_HEIGHT = 0.94f
