package ge.yet.game.poker.ui.screen.game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.icerock.moko.resources.compose.pluralStringResource
import dev.icerock.moko.resources.compose.stringResource
import ge.yet.game.poker.ai.PokerAiLevel
import ge.yet.game.poker.component.game.store.PokerStore.PokerDraft
import ge.yet.game.poker.domain.model.PokerSetup
import ge.yet.game.poker.generated.resources.MR
import ge.yet.game.poker.generated.resources.poker_four_colour
import ge.yet.game.poker.generated.resources.poker_leave_table
import ge.yet.game.poker.generated.resources.poker_leave_text
import ge.yet.game.poker.generated.resources.poker_leave_title
import ge.yet.game.poker.generated.resources.poker_level_beaten
import ge.yet.game.poker.generated.resources.poker_level_title
import ge.yet.game.poker.generated.resources.poker_new_table
import ge.yet.game.poker.generated.resources.poker_pots_title
import ge.yet.game.poker.generated.resources.poker_seats
import ge.yet.game.poker.generated.resources.poker_seats_title
import ge.yet.game.poker.generated.resources.poker_sit_down
import ge.yet.game.poker.generated.resources.poker_stay
import ge.yet.game.poker.generated.resources.poker_table_note
import ge.yet.game.poker.ui.board.ChipGlyph
import ge.yet.game.poker.ui.board.MarkGlyph
import ge.yet.game.poker.ui.board.PokerColors
import ge.yet.game.poker.ui.common.chipsText
import ge.yet.game.poker.ui.common.levelName
import ge.yet.game.poker.ui.common.seatMark
import ge.yet.game.uikit.components.button.PrimaryTerracottaButton
import ge.yet.game.uikit.components.choice.ChoiceRow
import ge.yet.game.uikit.components.choice.ChoiceTileDefaults
import ge.yet.game.uikit.components.dialog.PaperDialog
import ge.yet.game.uikit.components.sheet.CapsSheetSection
import ge.yet.game.uikit.components.sheet.ClaudeBottomSheet
import ge.yet.game.uikit.components.toggle.PaperToggleRow
import ge.yet.game.uikit.theme.AnthropicSerif
import ge.yet.game.uikit.theme.TabularFigures

internal object PokerSheetTags {
    const val NewTable = "poker_new_table_sheet"
    const val SitDown = "poker_sit_down"
    const val Pots = "poker_pots_sheet"
}

/**
 * The new-table sheet ([ClaudeBottomSheet]): Seats 2 – 6, the level as three 44 dp chips
 * (Loose / Steady / Sharp; a beaten level reads so), the fixed line "Blinds 10 / 20 · stack
 * 2 000 · play chips", the four-colour deck and "Sit down".
 */
@Composable
internal fun NewTableSheet(
    draft: PokerDraft,
    levelsBeaten: Set<Int>,
    fourColour: Boolean,
    colors: PokerColors,
    onDraft: (PokerDraft) -> Unit,
    onFourColour: (Boolean) -> Unit,
    onSitDown: () -> Unit,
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
                .testTag(PokerSheetTags.NewTable),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            SheetTitle(stringResource(MR.strings.poker_new_table))
            CapsSheetSection(stringResource(MR.strings.poker_seats_title), colors.secondaryText) {
                ChoiceRow(
                    options = (PokerSetup.MIN_SEATS..PokerSetup.MAX_SEATS).toList(),
                    selected = draft.seats,
                    style = choiceStyle,
                    label = { it.toString() },
                    description = { pluralStringResource(MR.plurals.poker_seats, it, it) },
                    onSelect = { onDraft(draft.copy(seats = it)) },
                )
            }
            CapsSheetSection(stringResource(MR.strings.poker_level_title), colors.secondaryText) {
                ChoiceRow(
                    options = PokerAiLevel.entries,
                    selected = draft.level,
                    style = choiceStyle,
                    label = { stringResource(levelName(it)) },
                    description = { level ->
                        val name = stringResource(levelName(level))
                        if (level.number in levelsBeaten) stringResource(MR.strings.poker_level_beaten, name) else name
                    },
                    onSelect = { onDraft(draft.copy(level = it)) },
                )
            }
            Text(
                text = stringResource(MR.strings.poker_table_note, PokerSetup.SMALL_BLIND, PokerSetup.BIG_BLIND, chipsText(PokerSetup.STARTING_STACK)),
                style = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, fontFeatureSettings = TabularFigures),
                color = colors.secondaryText,
            )
            PaperToggleRow(
                label = stringResource(MR.strings.poker_four_colour),
                checked = fourColour,
                onCheckedChange = onFourColour,
            )
            PrimaryTerracottaButton(
                text = stringResource(MR.strings.poker_sit_down),
                onClick = onSitDown,
                modifier = Modifier.fillMaxWidth().testTag(PokerSheetTags.SitDown),
            )
        }
    }
}

/** One pot of the full ledger: its label ("Main pot 340", "Side pot 120"), the seats that can win it and how it reads. */
@Immutable
internal data class PotLine(val label: String, val seats: List<Int>, val description: String)

/** More than one side pot: a tap on the ledger opens every pot with the seats that can win it. */
@Composable
internal fun PotsSheet(lines: List<PotLine>, colors: PokerColors, onDismiss: () -> Unit) {
    ClaudeBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .testTag(PokerSheetTags.Pots),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SheetTitle(stringResource(MR.strings.poker_pots_title))
            lines.forEach { line ->
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 44.dp).clearAndSetSemantics { contentDescription = line.description },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ChipGlyph(colors.secondaryText, Modifier.size(12.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        line.label,
                        style = TextStyle(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = TabularFigures),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    line.seats.forEach { MarkGlyph(seatMark(it), colors.text, Modifier.padding(start = 4.dp).size(16.dp)) }
                }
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

/** ⋯ → Leave table, confirmed in the shared [PaperDialog]: "Leave this table? Your chips reset." */
@Composable
internal fun LeaveDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    PaperDialog(
        title = stringResource(MR.strings.poker_leave_title),
        text = stringResource(MR.strings.poker_leave_text),
        confirmLabel = stringResource(MR.strings.poker_leave_table),
        onConfirm = onConfirm,
        dismissLabel = stringResource(MR.strings.poker_stay),
        onDismiss = onDismiss,
        destructive = true,
    )
}
