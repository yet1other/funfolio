package ge.yet.game.backgammon.ui.screen.game

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.icerock.moko.resources.compose.stringResource
import ge.yet.game.backgammon.ai.BackgammonAiLevel
import ge.yet.game.backgammon.component.game.store.BackgammonStore.BackgammonDraft
import ge.yet.game.backgammon.domain.model.BackgammonMode
import ge.yet.game.backgammon.domain.model.BackgammonSideChoice
import ge.yet.game.backgammon.generated.resources.MR
import ge.yet.game.backgammon.generated.resources.backgammon_black
import ge.yet.game.backgammon.generated.resources.backgammon_keep_playing
import ge.yet.game.backgammon.generated.resources.backgammon_level_chip
import ge.yet.game.backgammon.generated.resources.backgammon_level_title
import ge.yet.game.backgammon.generated.resources.backgammon_mode_ai
import ge.yet.game.backgammon.generated.resources.backgammon_mode_title
import ge.yet.game.backgammon.generated.resources.backgammon_mode_two_players
import ge.yet.game.backgammon.generated.resources.backgammon_new_game
import ge.yet.game.backgammon.generated.resources.backgammon_resign
import ge.yet.game.backgammon.generated.resources.backgammon_resign_text
import ge.yet.game.backgammon.generated.resources.backgammon_resign_title
import ge.yet.game.backgammon.generated.resources.backgammon_side_random
import ge.yet.game.backgammon.generated.resources.backgammon_side_title
import ge.yet.game.backgammon.generated.resources.backgammon_start
import ge.yet.game.backgammon.generated.resources.backgammon_white
import ge.yet.game.backgammon.ui.board.BackgammonColors
import ge.yet.game.backgammon.ui.common.levelName
import ge.yet.game.uikit.components.button.PrimaryTerracottaButton
import ge.yet.game.uikit.components.dialog.PaperDialog
import ge.yet.game.uikit.components.sheet.ClaudeBottomSheet
import ge.yet.game.uikit.theme.AnthropicSerif
import ge.yet.game.uikit.theme.OliveGray
import ge.yet.game.uikit.theme.WarmSand
import ge.yet.game.uikit.theme.WarmSilver

internal object BackgammonSheetTags {
    const val NewGame = "backgammon_new_game_sheet"
    const val Start = "backgammon_start"
}

/**
 * The new-game sheet ([ClaudeBottomSheet]): Mode (vs AI / Two players), the
 * level as five 44 dp chips under a label that names it ("Level · Club"),
 * your colour (White / Black / Random) for AI games, and Start.
 */
@Composable
internal fun NewGameSheet(
    draft: BackgammonDraft,
    colors: BackgammonColors,
    onDraft: (BackgammonDraft) -> Unit,
    onStart: () -> Unit,
    onDismiss: () -> Unit,
) {
    ClaudeBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .testTag(BackgammonSheetTags.NewGame),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = stringResource(MR.strings.backgammon_new_game),
                style = TextStyle(fontFamily = AnthropicSerif, fontSize = 22.sp),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() },
            )
            Section(stringResource(MR.strings.backgammon_mode_title), colors) {
                Choices(
                    options = listOf(BackgammonMode.AI, BackgammonMode.TWO_PLAYERS),
                    selected = draft.mode,
                    colors = colors,
                    label = { stringResource(if (it == BackgammonMode.AI) MR.strings.backgammon_mode_ai else MR.strings.backgammon_mode_two_players) },
                    onSelect = { onDraft(draft.copy(mode = it)) },
                )
            }
            if (draft.mode == BackgammonMode.AI) {
                Section(stringResource(MR.strings.backgammon_level_title, stringResource(levelName(draft.level))), colors) {
                    Choices(
                        options = BackgammonAiLevel.entries,
                        selected = draft.level,
                        colors = colors,
                        label = { it.number.toString() },
                        description = { stringResource(MR.strings.backgammon_level_chip, it.number, stringResource(levelName(it))) },
                        onSelect = { onDraft(draft.copy(level = it)) },
                    )
                }
                Section(stringResource(MR.strings.backgammon_side_title), colors) {
                    Choices(
                        options = BackgammonSideChoice.entries,
                        selected = draft.side,
                        colors = colors,
                        label = {
                            stringResource(
                                when (it) {
                                    BackgammonSideChoice.WHITE -> MR.strings.backgammon_white
                                    BackgammonSideChoice.BLACK -> MR.strings.backgammon_black
                                    BackgammonSideChoice.RANDOM -> MR.strings.backgammon_side_random
                                },
                            )
                        },
                        onSelect = { onDraft(draft.copy(side = it)) },
                    )
                }
            }
            PrimaryTerracottaButton(
                text = stringResource(MR.strings.backgammon_start),
                onClick = onStart,
                modifier = Modifier.fillMaxWidth().testTag(BackgammonSheetTags.Start),
            )
        }
    }
}

/** The canvas section label: 11 sp semibold, uppercase, in the secondary ink. */
@Composable
private fun Section(title: String, colors: BackgammonColors, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title.uppercase(),
            style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.6.sp),
            color = if (colors.isDark) WarmSilver else OliveGray,
            modifier = Modifier.semantics { heading() },
        )
        content()
    }
}

/**
 * A row of single-choice tiles sharing the width, 44 dp tall with 12 dp
 * corners; the selected one is filled with the mark ink (dark: #D07A5D).
 */
@Composable
private fun <T> Choices(
    options: List<T>,
    selected: T,
    colors: BackgammonColors,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    description: (@Composable (T) -> String)? = null,
) {
    Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        options.forEach { option ->
            val isSelected = option == selected
            val spoken = description?.invoke(option)
            val shape = RoundedCornerShape(12.dp)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .background(
                        when {
                            isSelected -> colors.tabActive
                            colors.isDark -> MaterialTheme.colorScheme.outlineVariant
                            else -> WarmSand
                        },
                        shape,
                    )
                    .selectable(selected = isSelected, role = Role.RadioButton, onClick = { onSelect(option) })
                    .then(if (spoken != null) Modifier.semantics { contentDescription = spoken } else Modifier)
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label(option),
                    style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                    color = if (isSelected) colors.tabActiveInk else MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/** Resign, confirmed in the shared [PaperDialog]: the opponent wins a single game. */
@Composable
internal fun ResignDialog(winner: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    PaperDialog(
        title = stringResource(MR.strings.backgammon_resign_title),
        text = stringResource(MR.strings.backgammon_resign_text, winner),
        confirmLabel = stringResource(MR.strings.backgammon_resign),
        onConfirm = onConfirm,
        dismissLabel = stringResource(MR.strings.backgammon_keep_playing),
        onDismiss = onDismiss,
        destructive = true,
    )
}
