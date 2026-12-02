package ge.yet.game.chess.ui.screen.game.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.compose.stringResource
import ge.yet.game.chess.ai.ChessAiLevel
import ge.yet.game.chess.component.game.store.ChessStore.ChessDraft
import ge.yet.game.chess.domain.model.ChessMode
import ge.yet.game.chess.domain.model.ChessSideChoice
import ge.yet.game.chess.generated.resources.MR
import ge.yet.game.chess.generated.resources.chess_black
import ge.yet.game.chess.generated.resources.chess_level_title
import ge.yet.game.chess.generated.resources.chess_mode_ai
import ge.yet.game.chess.generated.resources.chess_mode_title
import ge.yet.game.chess.generated.resources.chess_mode_two_players
import ge.yet.game.chess.generated.resources.chess_new_game
import ge.yet.game.chess.generated.resources.chess_side_random
import ge.yet.game.chess.generated.resources.chess_side_title
import ge.yet.game.chess.generated.resources.chess_start
import ge.yet.game.chess.generated.resources.chess_white
import ge.yet.game.chess.ui.common.levelRes
import ge.yet.game.uikit.components.button.PrimaryTerracottaButton
import ge.yet.game.uikit.components.choice.ChoiceFlow
import ge.yet.game.uikit.components.choice.ChoiceRow
import ge.yet.game.uikit.components.sheet.ClaudeBottomSheet
import ge.yet.game.uikit.components.sheet.SheetSection

/** Mode, level and side, then Start. Resign lives in the game's ⋯ menu. */
@Composable
internal fun NewGameSheet(
    draft: ChessDraft,
    onDraft: (ChessDraft) -> Unit,
    onStart: () -> Unit,
    onDismiss: () -> Unit,
) {
    ClaudeBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .testTag(ChessSheetTags.NewGame),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(MR.strings.chess_new_game),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics { heading() },
            )
            SheetSection(stringResource(MR.strings.chess_mode_title)) {
                ChoiceRow(
                    options = ChessMode.entries,
                    selected = draft.mode,
                    onSelect = { onDraft(draft.copy(mode = it)) },
                    label = { stringResource(modeRes(it)) },
                )
            }
            if (draft.mode == ChessMode.AI) {
                SheetSection(stringResource(MR.strings.chess_level_title)) {
                    ChoiceFlow(
                        options = ChessAiLevel.entries,
                        selected = draft.level,
                        onSelect = { onDraft(draft.copy(level = it)) },
                        label = { "${it.number} ${stringResource(levelRes(it))}" },
                    )
                }
                SheetSection(stringResource(MR.strings.chess_side_title)) {
                    ChoiceRow(
                        options = ChessSideChoice.entries,
                        selected = draft.side,
                        onSelect = { onDraft(draft.copy(side = it)) },
                        label = { stringResource(sideRes(it)) },
                    )
                }
            }
            PrimaryTerracottaButton(
                text = stringResource(MR.strings.chess_start),
                onClick = onStart,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(ChessSheetTags.Start),
            )
        }
    }
}

private fun modeRes(mode: ChessMode) = when (mode) {
    ChessMode.AI -> MR.strings.chess_mode_ai
    ChessMode.TWO_PLAYERS -> MR.strings.chess_mode_two_players
}

private fun sideRes(side: ChessSideChoice) = when (side) {
    ChessSideChoice.WHITE -> MR.strings.chess_white
    ChessSideChoice.BLACK -> MR.strings.chess_black
    ChessSideChoice.RANDOM -> MR.strings.chess_side_random
}
