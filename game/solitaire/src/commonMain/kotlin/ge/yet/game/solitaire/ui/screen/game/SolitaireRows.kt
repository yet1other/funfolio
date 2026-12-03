package ge.yet.game.solitaire.ui.screen.game

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.icerock.moko.resources.compose.stringResource
import ge.yet.game.solitaire.component.game.store.SolitaireStore.Intent
import ge.yet.game.solitaire.generated.resources.MR
import ge.yet.game.solitaire.generated.resources.solitaire_four_colour
import ge.yet.game.solitaire.generated.resources.solitaire_hint
import ge.yet.game.solitaire.generated.resources.solitaire_more
import ge.yet.game.solitaire.generated.resources.solitaire_new_deal
import ge.yet.game.solitaire.generated.resources.solitaire_replay_deal
import ge.yet.game.solitaire.generated.resources.solitaire_undo
import ge.yet.game.solitaire.ui.common.HintBulb
import ge.yet.game.solitaire.ui.common.MoreDots
import ge.yet.game.solitaire.ui.table.SolitaireColors
import ge.yet.game.uikit.components.button.PaperIconButton
import ge.yet.game.uikit.components.icon.Undo
import ge.yet.game.uikit.theme.FunfolioShapeTokens
import ge.yet.game.uikit.theme.TabularFigures

internal object SolitaireScreenTags {
    const val Table = "solitaire_table"
    const val Actions = "solitaire_actions"
    const val Score = "solitaire_score"
    const val Undo = "solitaire_undo"
    const val Hint = "solitaire_hint"
    const val More = "solitaire_more"
}

internal const val ACTION_ROW_DP = 52f

/** The landscape side panel, 8 dp of it the gap to the table; it never gets narrower. */
internal const val PANEL_DP = 208f

/** The score line, or the refused card or the hint's note in its place. */
@Immutable
internal data class ScoreLine(val text: String, val refused: Boolean = false)

@Immutable
internal data class ActionsModel(
    val canUndo: Boolean,
    val canHint: Boolean,
    val hintSearching: Boolean,
    val fourColour: Boolean,
)

/** The action row, pinned to the bottom: Undo, Hint, the score and the moves, ⋯. It grows when large type wraps. */
@Composable
internal fun ActionRow(line: ScoreLine, model: ActionsModel, colors: SolitaireColors, onIntent: (Intent) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag(SolitaireScreenTags.Actions)
            .background(colors.page)
            .heightIn(min = ACTION_ROW_DP.dp)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        UndoAndHint(model, onIntent)
        ScoreText(line, colors, TextAlign.Center, Modifier.weight(1f))
        MoreButton(model.fourColour, colors, onIntent)
    }
}

/** The landscape panel: the score at the top, the actions at the bottom. The mode is only in the host bar's tab. */
@Composable
internal fun SidePanel(line: ScoreLine, model: ActionsModel, colors: SolitaireColors, onIntent: (Intent) -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxHeight()
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag(SolitaireScreenTags.Actions),
    ) {
        Box(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            ScoreText(line, colors, TextAlign.Start, Modifier.fillMaxWidth())
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            UndoAndHint(model, onIntent)
            MoreButton(model.fourColour, colors, onIntent)
        }
    }
}

@Composable
private fun UndoAndHint(model: ActionsModel, onIntent: (Intent) -> Unit) {
    PaperIconButton(
        icon = Undo,
        contentDescription = stringResource(MR.strings.solitaire_undo),
        onClick = { onIntent(Intent.Undo) },
        enabled = model.canUndo,
        modifier = Modifier.size(ActionSize).testTag(SolitaireScreenTags.Undo),
    )
    PaperIconButton(
        icon = HintBulb,
        contentDescription = stringResource(MR.strings.solitaire_hint),
        onClick = { onIntent(Intent.Hint) },
        enabled = model.canHint || model.hintSearching,
        loading = model.hintSearching,
        modifier = Modifier.size(ActionSize).testTag(SolitaireScreenTags.Hint),
    )
}

@Composable
private fun ScoreText(line: ScoreLine, colors: SolitaireColors, align: TextAlign, modifier: Modifier) {
    Text(
        text = line.text,
        style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = TabularFigures),
        color = if (line.refused) colors.refused else colors.text,
        textAlign = align,
        modifier = modifier.testTag(SolitaireScreenTags.Score),
    )
}

/** ⋯: New deal, Replay deal and the Four-colour deck toggle. */
@Composable
private fun MoreButton(fourColour: Boolean, colors: SolitaireColors, onIntent: (Intent) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        PaperIconButton(
            icon = MoreDots,
            contentDescription = stringResource(MR.strings.solitaire_more),
            onClick = { open = true },
            modifier = Modifier.size(ActionSize).testTag(SolitaireScreenTags.More),
        )
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            containerColor = if (colors.isDark) MaterialTheme.colorScheme.outlineVariant else MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(FunfolioShapeTokens.md),
        ) {
            val item = @Composable { label: String, intent: Intent ->
                DropdownMenuItem(
                    text = { Text(label, style = MenuText) },
                    onClick = {
                        open = false
                        onIntent(intent)
                    },
                )
            }
            item(stringResource(MR.strings.solitaire_new_deal), Intent.RequestNewDeal)
            item(stringResource(MR.strings.solitaire_replay_deal), Intent.RequestReplay)
            DropdownMenuItem(
                text = { Text(stringResource(MR.strings.solitaire_four_colour), style = MenuText) },
                trailingIcon = { Checkbox(checked = fourColour, onCheckedChange = null) },
                onClick = { onIntent(Intent.SetFourColour(!fourColour)) },
                modifier = Modifier.semantics { selected = fourColour },
            )
        }
    }
}

private val ActionSize = 44.dp
private val MenuText = TextStyle(fontSize = 15.sp)
