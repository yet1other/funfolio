package ge.yet.game.dominoes.ui.screen.game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.icerock.moko.resources.compose.pluralStringResource
import dev.icerock.moko.resources.compose.stringResource
import ge.yet.game.dominoes.ai.DominoesAiLevel
import ge.yet.game.dominoes.component.game.store.DominoesStore.DominoesDraft
import ge.yet.game.dominoes.generated.resources.MR
import ge.yet.game.dominoes.generated.resources.dominoes_deal
import ge.yet.game.dominoes.generated.resources.dominoes_keep_playing
import ge.yet.game.dominoes.generated.resources.dominoes_level_chip
import ge.yet.game.dominoes.generated.resources.dominoes_level_title
import ge.yet.game.dominoes.generated.resources.dominoes_new_match
import ge.yet.game.dominoes.generated.resources.dominoes_new_match_text
import ge.yet.game.dominoes.generated.resources.dominoes_new_match_title
import ge.yet.game.dominoes.generated.resources.dominoes_opponents
import ge.yet.game.dominoes.generated.resources.dominoes_opponents_title
import ge.yet.game.dominoes.generated.resources.dominoes_play_to
import ge.yet.game.dominoes.generated.resources.dominoes_rules
import ge.yet.game.dominoes.generated.resources.dominoes_rules_block
import ge.yet.game.dominoes.generated.resources.dominoes_rules_domino
import ge.yet.game.dominoes.generated.resources.dominoes_rules_draw
import ge.yet.game.dominoes.generated.resources.dominoes_rules_lead
import ge.yet.game.dominoes.generated.resources.dominoes_rules_match
import ge.yet.game.dominoes.generated.resources.dominoes_rules_play
import ge.yet.game.dominoes.ui.common.levelName
import ge.yet.game.dominoes.ui.table.DominoesColors
import ge.yet.game.uikit.components.button.PrimaryTerracottaButton
import ge.yet.game.uikit.components.choice.ChoiceRow
import ge.yet.game.uikit.components.choice.ChoiceTileDefaults
import ge.yet.game.uikit.components.dialog.PaperDialog
import ge.yet.game.uikit.components.sheet.CapsSheetSection
import ge.yet.game.uikit.components.sheet.ClaudeBottomSheet
import ge.yet.game.uikit.theme.AnthropicSerif

internal object DominoesSheetTags {
    const val NewMatch = "dominoes_new_match_sheet"
    const val Deal = "dominoes_deal"
    const val Rules = "dominoes_rules_sheet"
}

/** The match target, as the store plays it. */
internal const val MATCH_TARGET = 100

/**
 * The new-match sheet ([ClaudeBottomSheet]): Opponents 1 / 2 / 3, the level as
 * five 44 dp chips under a label that names it ("Level · Casual"), the note
 * "Play to 100 · draw from the boneyard" and Deal.
 */
@Composable
internal fun NewMatchSheet(
    draft: DominoesDraft,
    colors: DominoesColors,
    onDraft: (DominoesDraft) -> Unit,
    onDeal: () -> Unit,
    onDismiss: () -> Unit,
) {
    val choiceStyle = ChoiceTileDefaults.compact(
        containerColor = colors.button,
        selectedContainerColor = colors.chipSelected,
        selectedContentColor = colors.chipSelectedInk,
    )
    ClaudeBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .testTag(DominoesSheetTags.NewMatch),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            SheetTitle(stringResource(MR.strings.dominoes_new_match))
            CapsSheetSection(stringResource(MR.strings.dominoes_opponents_title), colors.secondaryText) {
                ChoiceRow(
                    options = listOf(1, 2, 3),
                    selected = draft.opponents,
                    style = choiceStyle,
                    label = { it.toString() },
                    description = { pluralStringResource(MR.plurals.dominoes_opponents, it, it) },
                    onSelect = { onDraft(draft.copy(opponents = it)) },
                )
            }
            CapsSheetSection(stringResource(MR.strings.dominoes_level_title, stringResource(levelName(draft.level))), colors.secondaryText) {
                ChoiceRow(
                    options = DominoesAiLevel.entries,
                    selected = draft.level,
                    style = choiceStyle,
                    label = { it.number.toString() },
                    description = { stringResource(MR.strings.dominoes_level_chip, it.number, stringResource(levelName(it))) },
                    onSelect = { onDraft(draft.copy(level = it)) },
                )
            }
            Text(
                text = stringResource(MR.strings.dominoes_play_to, MATCH_TARGET),
                style = TextStyle(fontSize = 13.sp),
                color = colors.secondaryText,
            )
            PrimaryTerracottaButton(
                text = stringResource(MR.strings.dominoes_deal),
                onClick = onDeal,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(DominoesSheetTags.Deal),
            )
        }
    }
}

/** The rules in a few lines ([ClaudeBottomSheet]), from ⋯ → Rules. */
@Composable
internal fun RulesSheet(colors: DominoesColors, onDismiss: () -> Unit) {
    ClaudeBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .testTag(DominoesSheetTags.Rules),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SheetTitle(stringResource(MR.strings.dominoes_rules))
            val lines = listOf(
                stringResource(MR.strings.dominoes_rules_lead),
                stringResource(MR.strings.dominoes_rules_play),
                stringResource(MR.strings.dominoes_rules_draw),
                stringResource(MR.strings.dominoes_rules_domino),
                stringResource(MR.strings.dominoes_rules_block),
                stringResource(MR.strings.dominoes_rules_match, MATCH_TARGET),
            )
            for (line in lines) {
                Text(line, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            }
            Box(Modifier.heightIn(min = 8.dp))
        }
    }
}

@Composable
private fun SheetTitle(text: String) {
    Text(
        text = text,
        style = TextStyle(fontFamily = AnthropicSerif, fontSize = 22.sp),
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.semantics { heading() },
    )
}

/** ⋯ → New match during a match, confirmed in the shared [PaperDialog]. */
@Composable
internal fun NewMatchDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    PaperDialog(
        title = stringResource(MR.strings.dominoes_new_match_title),
        text = stringResource(MR.strings.dominoes_new_match_text),
        confirmLabel = stringResource(MR.strings.dominoes_new_match),
        onConfirm = onConfirm,
        dismissLabel = stringResource(MR.strings.dominoes_keep_playing),
        onDismiss = onDismiss,
        destructive = true,
    )
}
