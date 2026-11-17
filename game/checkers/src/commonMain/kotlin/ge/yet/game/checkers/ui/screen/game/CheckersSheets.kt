package ge.yet.game.checkers.ui.screen.game

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.compose.stringResource
import ge.yet.game.checkers.ai.CheckersAiLevel
import ge.yet.game.checkers.component.game.store.CheckersStore.CheckersDraft
import ge.yet.game.checkers.domain.model.CheckersMode
import ge.yet.game.checkers.domain.model.CheckersPly
import ge.yet.game.checkers.domain.model.CheckersSideChoice
import ge.yet.game.checkers.generated.resources.MR
import ge.yet.game.checkers.generated.resources.checkers_black
import ge.yet.game.checkers.generated.resources.checkers_level_title
import ge.yet.game.checkers.generated.resources.checkers_mode_ai
import ge.yet.game.checkers.generated.resources.checkers_mode_title
import ge.yet.game.checkers.generated.resources.checkers_mode_two_players
import ge.yet.game.checkers.generated.resources.checkers_moves_empty
import ge.yet.game.checkers.generated.resources.checkers_moves_title
import ge.yet.game.checkers.generated.resources.checkers_new_game
import ge.yet.game.checkers.generated.resources.checkers_resign
import ge.yet.game.checkers.generated.resources.checkers_side_random
import ge.yet.game.checkers.generated.resources.checkers_side_title
import ge.yet.game.checkers.generated.resources.checkers_start
import ge.yet.game.checkers.generated.resources.checkers_white
import ge.yet.game.checkers.ui.common.levelRes
import ge.yet.game.uikit.components.button.PrimaryTerracottaButton
import ge.yet.game.uikit.components.button.SecondaryWarmSandButton
import ge.yet.game.uikit.components.sheet.ClaudeBottomSheet
import ge.yet.game.uikit.theme.TabularFigures

internal object CheckersSheetTags {
    const val NewGame = "checkers_new_game_sheet"
    const val Start = "checkers_start"
    const val Moves = "checkers_moves_sheet"
}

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
            Section(stringResource(MR.strings.checkers_mode_title)) {
                ChoiceRow(
                    options = listOf(CheckersMode.AI, CheckersMode.TWO_PLAYERS),
                    selected = draft.mode,
                    label = {
                        stringResource(if (it == CheckersMode.AI) MR.strings.checkers_mode_ai else MR.strings.checkers_mode_two_players)
                    },
                    onSelect = { onDraft(draft.copy(mode = it)) },
                )
            }
            if (draft.mode == CheckersMode.AI) {
                Section(stringResource(MR.strings.checkers_level_title)) {
                    ChoiceFlow(
                        options = CheckersAiLevel.entries,
                        selected = draft.level,
                        label = { "${it.number} ${stringResource(levelRes(it))}" },
                        onSelect = { onDraft(draft.copy(level = it)) },
                    )
                }
                Section(stringResource(MR.strings.checkers_side_title)) {
                    ChoiceRow(
                        options = CheckersSideChoice.entries,
                        selected = draft.side,
                        label = {
                            stringResource(
                                when (it) {
                                    CheckersSideChoice.WHITE -> MR.strings.checkers_white
                                    CheckersSideChoice.BLACK -> MR.strings.checkers_black
                                    CheckersSideChoice.RANDOM -> MR.strings.checkers_side_random
                                },
                            )
                        },
                        onSelect = { onDraft(draft.copy(side = it)) },
                    )
                }
            }
            PrimaryTerracottaButton(
                text = stringResource(MR.strings.checkers_start),
                onClick = onStart,
                modifier = Modifier.fillMaxWidth().testTag(CheckersSheetTags.Start),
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

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.semantics { heading() },
        )
        content()
    }
}

/** A row of single-choice paper tiles sharing the width evenly; each is at least 48 dp and announces its selection. */
@Composable
private fun <T> ChoiceRow(options: List<T>, selected: T, label: @Composable (T) -> String, onSelect: (T) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        options.forEach { option ->
            ChoiceTile(label(option), option == selected, { onSelect(option) }, Modifier.weight(1f))
        }
    }
}

/**
 * Single-choice tiles at their own one-line width that wrap onto the next line
 * instead of squeezing a label onto two lines ("1 Novice" stays whole).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> ChoiceFlow(options: List<T>, selected: T, label: @Composable (T) -> String, onSelect: (T) -> Unit) {
    FlowRow(
        modifier = Modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        options.forEach { option ->
            ChoiceTile(label(option), option == selected, { onSelect(option) }, Modifier.widthIn(min = 48.dp))
        }
    }
}

@Composable
private fun ChoiceTile(text: String, isSelected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .background(if (isSelected) scheme.primaryContainer else scheme.surfaceVariant, shape)
            .border(if (isSelected) 2.dp else 0.dp, if (isSelected) scheme.primary else scheme.surfaceVariant, shape)
            .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = if (isSelected) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}

/** The full move list: numbered rows with White's and Black's plies; one column at large type. */
@Composable
internal fun MoveListSheet(plies: List<CheckersPly>, largeType: Boolean, onDismiss: () -> Unit) {
    ClaudeBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .testTag(CheckersSheetTags.Moves),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = stringResource(MR.strings.checkers_moves_title),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics { heading() }.padding(bottom = 8.dp),
            )
            if (plies.isEmpty()) {
                Text(stringResource(MR.strings.checkers_moves_empty), style = MaterialTheme.typography.bodyMedium)
            }
            val style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = TabularFigures)
            if (largeType) {
                plies.forEach { ply ->
                    val number = if (ply.index % 2 == 0) "${ply.index / 2 + 1}." else "${ply.index / 2 + 1}…"
                    Text("$number ${ply.move.notation}", style = style)
                }
            } else {
                plies.chunked(2).forEachIndexed { index, pair ->
                    Row(Modifier.fillMaxWidth()) {
                        Text("${index + 1}.", style = style, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(48.dp))
                        Text(pair[0].move.notation, style = style, modifier = Modifier.weight(1f))
                        Text(pair.getOrNull(1)?.move?.notation ?: "", style = style, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
