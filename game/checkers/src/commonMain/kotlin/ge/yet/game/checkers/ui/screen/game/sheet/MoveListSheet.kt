package ge.yet.game.checkers.ui.screen.game.sheet

import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import dev.icerock.moko.resources.compose.stringResource
import ge.yet.game.checkers.domain.model.CheckersPly
import ge.yet.game.checkers.domain.rules.CheckersColor
import ge.yet.game.checkers.generated.resources.MR
import ge.yet.game.checkers.generated.resources.checkers_black
import ge.yet.game.checkers.generated.resources.checkers_moves_empty
import ge.yet.game.checkers.generated.resources.checkers_moves_row
import ge.yet.game.checkers.generated.resources.checkers_moves_row_black
import ge.yet.game.checkers.generated.resources.checkers_moves_row_white
import ge.yet.game.checkers.generated.resources.checkers_moves_title
import ge.yet.game.checkers.generated.resources.checkers_white
import ge.yet.game.uikit.components.scoresheet.ScoreSheet
import ge.yet.game.uikit.components.scoresheet.ScoreSheetPly
import ge.yet.game.uikit.components.scoresheet.ScoreSheetRow
import ge.yet.game.uikit.components.sheet.ClaudeBottomSheet

/** The full move list as a score sheet in a sheet that opens to almost the full height. */
@Composable
internal fun MoveListSheet(plies: List<CheckersPly>, onDismiss: () -> Unit) {
    val sheetPlies = remember(plies) { plies.map { it.toScoreSheetPly() } }
    ClaudeBottomSheet(onDismiss = onDismiss) {
        ScoreSheet(
            title = stringResource(MR.strings.checkers_moves_title),
            emptyText = stringResource(MR.strings.checkers_moves_empty),
            firstLabel = stringResource(MR.strings.checkers_white),
            secondLabel = stringResource(MR.strings.checkers_black),
            plies = sheetPlies,
            rowDescription = { rowDescription(it) },
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(MOVE_SHEET_HEIGHT)
                .testTag(CheckersSheetTags.Moves),
        )
    }
}

internal fun CheckersPly.toScoreSheetPly() = ScoreSheetPly(index = index, first = color == CheckersColor.WHITE, notation = move.notation)

@Composable
private fun rowDescription(row: ScoreSheetRow): String {
    val white = row.first
    val black = row.second
    return when {
        white != null && black != null -> stringResource(MR.strings.checkers_moves_row, row.number, white.notation, black.notation)
        white != null -> stringResource(MR.strings.checkers_moves_row_white, row.number, white.notation)
        else -> stringResource(MR.strings.checkers_moves_row_black, row.number, black?.notation.orEmpty())
    }
}

/** The sheet opens to almost the full height. */
private const val MOVE_SHEET_HEIGHT = 0.94f
