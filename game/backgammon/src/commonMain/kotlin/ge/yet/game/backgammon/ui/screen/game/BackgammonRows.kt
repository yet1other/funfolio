package ge.yet.game.backgammon.ui.screen.game

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.icerock.moko.resources.compose.stringResource
import ge.yet.game.backgammon.component.game.BackgammonVisualEvent
import ge.yet.game.backgammon.component.game.store.BackgammonStore
import ge.yet.game.backgammon.component.game.store.BackgammonStore.Intent
import ge.yet.game.backgammon.domain.model.BackgammonMode
import ge.yet.game.backgammon.domain.model.BackgammonRecord
import ge.yet.game.backgammon.domain.model.BackgammonSide
import ge.yet.game.backgammon.generated.resources.MR
import ge.yet.game.backgammon.generated.resources.backgammon_dice
import ge.yet.game.backgammon.generated.resources.backgammon_dice_and
import ge.yet.game.backgammon.generated.resources.backgammon_done
import ge.yet.game.backgammon.generated.resources.backgammon_hint
import ge.yet.game.backgammon.generated.resources.backgammon_last_turn
import ge.yet.game.backgammon.generated.resources.backgammon_more
import ge.yet.game.backgammon.generated.resources.backgammon_new_game
import ge.yet.game.backgammon.generated.resources.backgammon_no_legal_move
import ge.yet.game.backgammon.generated.resources.backgammon_pips
import ge.yet.game.backgammon.generated.resources.backgammon_pips_off
import ge.yet.game.backgammon.generated.resources.backgammon_point_range
import ge.yet.game.backgammon.generated.resources.backgammon_resign
import ge.yet.game.backgammon.generated.resources.backgammon_roll
import ge.yet.game.backgammon.generated.resources.backgammon_saved_game_unreadable
import ge.yet.game.backgammon.generated.resources.backgammon_tab_ai
import ge.yet.game.backgammon.generated.resources.backgammon_tab_you
import ge.yet.game.backgammon.generated.resources.backgammon_undo
import ge.yet.game.backgammon.ui.board.BackgammonColors
import ge.yet.game.backgammon.ui.board.BackgammonDice
import ge.yet.game.backgammon.ui.board.DiceModel
import ge.yet.game.backgammon.ui.common.MoreDots
import ge.yet.game.backgammon.ui.common.moveFrom
import ge.yet.game.backgammon.ui.common.moveTo
import ge.yet.game.backgammon.ui.common.sideName
import ge.yet.game.uikit.components.button.PaperIconButton
import ge.yet.game.uikit.components.button.PrimaryTerracottaButton
import ge.yet.game.uikit.components.icon.Undo
import ge.yet.game.uikit.theme.LocalFunfolioColors
import ge.yet.game.uikit.theme.TabularFigures

/** Canvas row text: 12 sp in the secondary ink, tabular figures. */
private val RowTextStyle = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontFeatureSettings = TabularFigures)

/**
 * One side's row. The opponent row (34 dp): the turn tab and "Pips 167 ·
 * Off 0". The player row (52 dp): the turn tab, the dice and the pip count;
 * the pip count gives way to "No legal move" (refused colour, semibold), to
 * the opponent's last turn before you roll ("Black 12–17, 12–20"), or to the
 * unreadable-save note. At large type the text wraps; the board does not move.
 */
@Composable
internal fun SideRow(
    state: BackgammonStore.State,
    record: BackgammonRecord,
    side: BackgammonSide,
    colors: BackgammonColors,
    dice: Boolean,
    fresh: BackgammonVisualEvent?,
    reduced: Boolean,
    modifier: Modifier = Modifier,
) {
    val game = record.game
    val setup = record.setup
    val name = stringResource(sideName(side))
    val label = when {
        setup.mode == BackgammonMode.AI && side == setup.humanSide -> stringResource(MR.strings.backgammon_tab_you, name)
        setup.mode == BackgammonMode.AI -> stringResource(MR.strings.backgammon_tab_ai, name)
        else -> name
    }
    val active = !game.isOver && game.sideToMove == side
    val pips = state.pips(side)
    val secondary = if (colors.isDark) ge.yet.game.uikit.theme.WarmSilver else ge.yet.game.uikit.theme.OliveGray
    var textColor = secondary
    var weight = FontWeight.Normal
    val text = if (!dice) {
        stringResource(MR.strings.backgammon_pips_off, pips, game.board.off(side))
    } else {
        val lastTurn = record.lastTurn
        when {
            state.noLegalMove && !game.isOver -> {
                textColor = colors.refused
                weight = FontWeight.SemiBold
                stringResource(MR.strings.backgammon_no_legal_move)
            }
            state.corruptSave -> {
                textColor = MaterialTheme.colorScheme.error
                stringResource(MR.strings.backgammon_saved_game_unreadable)
            }
            state.canRoll && lastTurn.isNotEmpty() -> {
                val view = side
                val moves = lastTurn.map { stringResource(MR.strings.backgammon_point_range, moveFrom(it, view), moveTo(it, view)) }
                stringResource(MR.strings.backgammon_last_turn, stringResource(sideName(lastTurn.first().side)), moves.joinToString(", "))
            }
            else -> stringResource(MR.strings.backgammon_pips, pips)
        }
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = (if (dice) PLAYER_ROW_DP else OPPONENT_ROW_DP).dp)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        TurnTab(label, active, colors)
        if (dice) {
            val model = DiceModel.of(game, state.noLegalMove)
            if (model != null) {
                val values = if (model.values.size > 2) model.values.take(2) else model.values
                val description = stringResource(
                    MR.strings.backgammon_dice,
                    stringResource(MR.strings.backgammon_dice_and, values[0].toString(), values[1].toString()),
                    model.usedCount,
                )
                BackgammonDice(
                    model = model,
                    colors = colors,
                    description = description,
                    reducedMotion = reduced,
                    rollId = (fresh as? BackgammonVisualEvent.Rolled)?.id,
                    refused = state.noLegalMove && !game.isOver,
                    refusedId = (fresh as? BackgammonVisualEvent.NoLegalMove)?.id,
                )
            }
        }
        Text(
            text = text,
            style = RowTextStyle.copy(fontWeight = weight),
            color = textColor,
            textAlign = TextAlign.End,
            modifier = Modifier
                .weight(1f)
                .semantics { if (dice && state.noLegalMove) liveRegion = LiveRegionMode.Polite },
        )
    }
}

/** The canvas `.tab`: 11 sp semibold, 4 × 9 dp padding, 8 dp corners; mark ink for the side to move. */
@Composable
internal fun TurnTab(label: String, active: Boolean, colors: BackgammonColors, modifier: Modifier = Modifier) {
    Text(
        text = label,
        style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
        color = if (active) colors.tabActiveInk else colors.tabIdleInk,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .background(if (active) colors.tabActive else colors.tabIdle, RoundedCornerShape(8.dp))
            .padding(horizontal = 9.dp, vertical = 4.dp)
            .semantics { selected = active },
    )
}

/**
 * The action row (52 dp): Undo (44 × 44), the primary Roll / Done (44 dp tall,
 * the rest of the width; New game once the game is over) and the ⋯ overflow
 * (44 × 44) with Hint (levels 1–3), New game and Resign. The shared buttons
 * are held to the canvas's 44 dp.
 */
@Composable
internal fun ActionRow(
    state: BackgammonStore.State,
    record: BackgammonRecord,
    onIntent: (Intent) -> Unit,
    modifier: Modifier = Modifier,
    primaryModifier: Modifier = Modifier,
    onResign: () -> Unit = { onIntent(Intent.Resign) },
) {
    val game = record.game
    val over = game.isOver || state.reviewing
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = ACTION_ROW_DP.dp)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PaperIconButton(
            icon = Undo,
            contentDescription = stringResource(MR.strings.backgammon_undo),
            onClick = { onIntent(Intent.Undo) },
            enabled = state.canUndo,
            modifier = Modifier.size(ActionSize),
        )
        val (label, enabled, intent) = when {
            over -> Triple(stringResource(MR.strings.backgammon_new_game), true, Intent.OpenNewGame)
            !game.rolled -> Triple(stringResource(MR.strings.backgammon_roll), state.canRoll, Intent.Roll)
            else -> Triple(stringResource(MR.strings.backgammon_done), state.canDone, Intent.Done)
        }
        PrimaryTerracottaButton(
            text = label,
            onClick = { onIntent(intent) },
            enabled = enabled,
            modifier = Modifier.weight(1f).height(ActionSize).then(primaryModifier).testTag(BackgammonScreenTags.Primary),
        )
        Overflow(state, record, onIntent, onResign)
    }
}

@Composable
private fun Overflow(state: BackgammonStore.State, record: BackgammonRecord, onIntent: (Intent) -> Unit, onResign: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    val setup = record.setup
    val items = buildList {
        if (setup.mode == BackgammonMode.AI && setup.level.offersHint && !record.game.isOver && !state.reviewing) {
            add(Triple(stringResource(MR.strings.backgammon_hint), state.hintAvailable) { onIntent(Intent.Hint) })
        }
        add(Triple(stringResource(MR.strings.backgammon_new_game), true) { onIntent(Intent.OpenNewGame) })
        if (!record.game.isOver && !state.reviewing) add(Triple(stringResource(MR.strings.backgammon_resign), true, onResign))
    }
    val dark = LocalFunfolioColors.current.isDark
    Box {
        PaperIconButton(
            icon = MoreDots,
            contentDescription = stringResource(MR.strings.backgammon_more),
            onClick = { open = true },
            modifier = Modifier.size(ActionSize),
        )
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            containerColor = if (dark) MaterialTheme.colorScheme.outlineVariant else MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(14.dp),
        ) {
            items.forEach { (label, enabled, action) ->
                DropdownMenuItem(
                    text = { Text(label, style = TextStyle(fontSize = 15.sp)) },
                    enabled = enabled,
                    onClick = {
                        open = false
                        action()
                    },
                )
            }
        }
    }
}

private val ActionSize = 44.dp
