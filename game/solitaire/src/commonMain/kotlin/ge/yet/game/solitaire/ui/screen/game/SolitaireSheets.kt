package ge.yet.game.solitaire.ui.screen.game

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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.icerock.moko.resources.compose.stringResource
import ge.yet.game.solitaire.component.game.store.SolitaireStore
import ge.yet.game.solitaire.component.game.store.SolitaireStore.Dialog
import ge.yet.game.solitaire.component.game.store.SolitaireStore.Intent
import ge.yet.game.solitaire.domain.model.DrawMode
import ge.yet.game.solitaire.generated.resources.MR
import ge.yet.game.solitaire.generated.resources.solitaire_deal
import ge.yet.game.solitaire.generated.resources.solitaire_draw_title
import ge.yet.game.solitaire.generated.resources.solitaire_four_colour
import ge.yet.game.solitaire.generated.resources.solitaire_keep_playing
import ge.yet.game.solitaire.generated.resources.solitaire_new_deal
import ge.yet.game.solitaire.generated.resources.solitaire_new_deal_text
import ge.yet.game.solitaire.generated.resources.solitaire_new_deal_title
import ge.yet.game.solitaire.generated.resources.solitaire_replay_deal
import ge.yet.game.solitaire.generated.resources.solitaire_replay_text
import ge.yet.game.solitaire.generated.resources.solitaire_replay_title
import ge.yet.game.solitaire.generated.resources.solitaire_saved_deal_unreadable
import ge.yet.game.solitaire.ui.common.modeText
import ge.yet.game.solitaire.ui.table.SolitaireColors
import ge.yet.game.uikit.components.button.PrimaryTerracottaButton
import ge.yet.game.uikit.components.choice.ChoiceRow
import ge.yet.game.uikit.components.choice.ChoiceTileDefaults
import ge.yet.game.uikit.components.dialog.PaperDialog
import ge.yet.game.uikit.components.sheet.CapsSheetSection
import ge.yet.game.uikit.components.sheet.ClaudeBottomSheet
import ge.yet.game.uikit.components.toggle.PaperToggleRow
import ge.yet.game.uikit.theme.AnthropicSerif

internal object SolitaireSheetTags {
    const val NewDeal = "solitaire_new_deal_sheet"
    const val Deal = "solitaire_deal"
}

/** The new-deal sheet: Draw 1 / Draw 3, the four-colour deck and Deal. */
@Composable
internal fun NewDealSheet(state: SolitaireStore.State, colors: SolitaireColors, onIntent: (Intent) -> Unit) {
    // On the first open there is no deal to return to: putting the sheet away deals the drafted one.
    ClaudeBottomSheet(onDismiss = { onIntent(if (state.preview) Intent.Deal else Intent.DismissNewDeal) }) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .testTag(SolitaireSheetTags.NewDeal),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = stringResource(MR.strings.solitaire_new_deal),
                style = TextStyle(fontFamily = AnthropicSerif, fontSize = 22.sp),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() },
            )
            if (state.corruptSave) {
                Text(
                    text = stringResource(MR.strings.solitaire_saved_deal_unreadable),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            CapsSheetSection(stringResource(MR.strings.solitaire_draw_title), colors.secondaryText) {
                ChoiceRow(
                    options = DrawMode.entries,
                    selected = state.draftMode,
                    style = ChoiceTileDefaults.compact(colors.chip, colors.chipSelected, colors.chipSelectedInk),
                    label = { modeText(it) },
                    onSelect = { onIntent(Intent.SelectMode(it)) },
                )
            }
            PaperToggleRow(
                label = stringResource(MR.strings.solitaire_four_colour),
                checked = state.fourColour,
                onCheckedChange = { onIntent(Intent.SetFourColour(it)) },
            )
            PrimaryTerracottaButton(
                text = stringResource(MR.strings.solitaire_deal),
                onClick = { onIntent(Intent.Deal) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(SolitaireSheetTags.Deal),
            )
        }
    }
}

/** ⋯ → New deal or Replay deal while a deal is in progress. */
@Composable
internal fun UnfinishedDealDialog(dialog: Dialog, onIntent: (Intent) -> Unit) {
    val replay = dialog == Dialog.REPLAY
    PaperDialog(
        title = stringResource(if (replay) MR.strings.solitaire_replay_title else MR.strings.solitaire_new_deal_title),
        text = stringResource(if (replay) MR.strings.solitaire_replay_text else MR.strings.solitaire_new_deal_text),
        confirmLabel = stringResource(if (replay) MR.strings.solitaire_replay_deal else MR.strings.solitaire_new_deal),
        onConfirm = { onIntent(Intent.Confirm) },
        dismissLabel = stringResource(MR.strings.solitaire_keep_playing),
        onDismiss = { onIntent(Intent.DismissDialog) },
        destructive = true,
    )
}
