package ge.yet.game.checkers.ui.screen.game.sheet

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
import ge.yet.game.checkers.ai.CheckersAiLevel
import ge.yet.game.checkers.component.game.store.CheckersStore.CheckersDraft
import ge.yet.game.checkers.domain.model.CheckersMode
import ge.yet.game.checkers.domain.model.CheckersSideChoice
import ge.yet.game.checkers.generated.resources.MR
import ge.yet.game.checkers.generated.resources.checkers_black
import ge.yet.game.checkers.generated.resources.checkers_level_title
import ge.yet.game.checkers.generated.resources.checkers_mode_ai
import ge.yet.game.checkers.generated.resources.checkers_mode_title
import ge.yet.game.checkers.generated.resources.checkers_mode_two_players
import ge.yet.game.checkers.generated.resources.checkers_new_game
import ge.yet.game.checkers.generated.resources.checkers_resign
import ge.yet.game.checkers.generated.resources.checkers_side_random
import ge.yet.game.checkers.generated.resources.checkers_side_title
import ge.yet.game.checkers.generated.resources.checkers_start
import ge.yet.game.checkers.generated.resources.checkers_white
import ge.yet.game.checkers.ui.common.levelRes
import ge.yet.game.uikit.components.button.PrimaryTerracottaButton
import ge.yet.game.uikit.components.button.SecondaryWarmSandButton
import ge.yet.game.uikit.components.choice.ChoiceFlow
import ge.yet.game.uikit.components.choice.ChoiceRow
import ge.yet.game.uikit.components.sheet.ClaudeBottomSheet
import ge.yet.game.uikit.components.sheet.SheetSection

/** Mode, level and side, then Start. Resign appears while an AI game is in progress. */
@Composable
internal fun NewGameSheet(
    draft: CheckersDraft,
    canResign: Boolean,
    onDraft: (CheckersDraft) -> Unit,
    onStart: () -> Unit,
    onResign: () -> Unit,
    onDismiss: () -> Unit,
) {
    ClaudeBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .testTag(CheckersSheetTags.NewGame),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(MR.strings.checkers_new_game),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics { heading() },
            )
            SheetSection(stringResource(MR.strings.checkers_mode_title)) {
                ChoiceRow(
                    options = CheckersMode.entries,
                    selected = draft.mode,
                    onSelect = { onDraft(draft.copy(mode = it)) },
                    label = { stringResource(modeRes(it)) },
                )
            }
            if (draft.mode == CheckersMode.AI) {
                SheetSection(stringResource(MR.strings.checkers_level_title)) {
                    ChoiceFlow(
                        options = CheckersAiLevel.entries,
                        selected = draft.level,
                        onSelect = { onDraft(draft.copy(level = it)) },
                        label = { "${it.number} ${stringResource(levelRes(it))}" },
                    )
                }
                SheetSection(stringResource(MR.strings.checkers_side_title)) {
                    ChoiceRow(
                        options = CheckersSideChoice.entries,
                        selected = draft.side,
                        onSelect = { onDraft(draft.copy(side = it)) },
                        label = { stringResource(sideRes(it)) },
                    )
                }
            }
            PrimaryTerracottaButton(
                text = stringResource(MR.strings.checkers_start),
                onClick = onStart,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(CheckersSheetTags.Start),
            )
            if (canResign) {
                SecondaryWarmSandButton(
                    text = stringResource(MR.strings.checkers_resign),
                    onClick = onResign,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

private fun modeRes(mode: CheckersMode) = when (mode) {
    CheckersMode.AI -> MR.strings.checkers_mode_ai
    CheckersMode.TWO_PLAYERS -> MR.strings.checkers_mode_two_players
}

private fun sideRes(side: CheckersSideChoice) = when (side) {
    CheckersSideChoice.WHITE -> MR.strings.checkers_white
    CheckersSideChoice.BLACK -> MR.strings.checkers_black
    CheckersSideChoice.RANDOM -> MR.strings.checkers_side_random
}
