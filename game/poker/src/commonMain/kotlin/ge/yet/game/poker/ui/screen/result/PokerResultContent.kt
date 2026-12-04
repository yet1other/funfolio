package ge.yet.game.poker.ui.screen.result

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.compose.pluralStringResource
import dev.icerock.moko.resources.compose.stringResource
import ge.yet.game.poker.ai.PokerAiLevel
import ge.yet.game.poker.component.result.PokerResultComponent
import ge.yet.game.poker.component.result.PokerResultSnapshot
import ge.yet.game.poker.domain.model.TableEnd
import ge.yet.game.poker.generated.resources.MR
import ge.yet.game.poker.generated.resources.poker_best_stack
import ge.yet.game.poker.generated.resources.poker_change_table
import ge.yet.game.poker.generated.resources.poker_free_new_table
import ge.yet.game.poker.generated.resources.poker_hands
import ge.yet.game.poker.generated.resources.poker_left_table
import ge.yet.game.poker.generated.resources.poker_new_table
import ge.yet.game.poker.generated.resources.poker_out_of_chips
import ge.yet.game.poker.generated.resources.poker_result_best
import ge.yet.game.poker.generated.resources.poker_result_detail
import ge.yet.game.poker.generated.resources.poker_result_score
import ge.yet.game.poker.generated.resources.poker_seats
import ge.yet.game.poker.generated.resources.poker_table_won
import ge.yet.game.poker.ui.common.chipsText
import ge.yet.game.poker.ui.common.levelName
import ge.yet.game.uikit.components.result.ResultOverBoard
import ge.yet.game.uikit.components.result.ResultPanel
import ge.yet.game.uikit.components.result.ResultPanelAction
import ge.yet.game.uikit.components.result.ResultPanelPlacement
import ge.yet.game.uikit.game.NewBestSequence

internal object PokerResultTags {
    const val Panel = "poker_result_panel"
}

/**
 * The result over the final table, which stays where it was (rows faded). The panel is anchored
 * to the bottom with 10 dp insets (to the panel side in landscape) and takes every touch.
 */
@Composable
internal fun PokerResultContent(component: PokerResultComponent, modifier: Modifier = Modifier) {
    ResultOverBoard(modifier) {
        val landscape = maxWidth > maxHeight
        PokerResultPanel(
            snapshot = component.snapshot,
            onNewTable = component::onNewTable,
            onChangeTable = component::onChangeTable,
            modifier = Modifier
                .align(if (landscape) Alignment.CenterEnd else Alignment.BottomCenter)
                .padding(10.dp)
                .widthIn(max = if (landscape) 360.dp else 420.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .testTag(PokerResultTags.Panel),
        )
    }
}

/**
 * The shared [ResultPanel] (OverBoard):
 * - Bust: "Out of chips", no score, "Best stack 3 140 · 38 hands", Free new table · Change table;
 * - Won: the final stack "12 000", "Table won", "6 seats · Sharp · 112 hands", New table · Change table;
 * - Left: "Left the table", "Best stack 2 400 · 12 hands", New table · Change table.
 * A new best stack runs the count form of [NewBestSequence] ("Best stack").
 */
@Composable
internal fun PokerResultPanel(
    snapshot: PokerResultSnapshot,
    onNewTable: () -> Unit,
    onChangeTable: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hands = pluralStringResource(MR.plurals.poker_hands, snapshot.hands, snapshot.hands)
    val kind = snapshot.kind
    val headline = stringResource(
        when (kind) {
            TableEnd.BUST -> MR.strings.poker_out_of_chips
            TableEnd.WON -> MR.strings.poker_table_won
            TableEnd.LEFT -> MR.strings.poker_left_table
        },
    )
    val detail = if (kind == TableEnd.WON) {
        val level = PokerAiLevel.ofNumber(snapshot.level)?.let { stringResource(levelName(it)) }.orEmpty()
        stringResource(MR.strings.poker_result_detail, pluralStringResource(MR.plurals.poker_seats, snapshot.seats, snapshot.seats), level, hands)
    } else {
        stringResource(MR.strings.poker_result_best, chipsText(snapshot.bestStack), hands)
    }
    val score = if (kind == TableEnd.WON) chipsText(snapshot.finalStack) else null
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    val bestLabel = stringResource(MR.strings.poker_best_stack)
    ResultPanel(
        headline = headline,
        score = score,
        scoreDescription = score?.let { stringResource(MR.strings.poker_result_score, it) },
        detail = detail,
        primaryLabel = stringResource(if (kind == TableEnd.BUST) MR.strings.poker_free_new_table else MR.strings.poker_new_table),
        onPrimary = onNewTable,
        secondaryActions = listOf(ResultPanelAction(stringResource(MR.strings.poker_change_table), onChangeTable)),
        placement = ResultPanelPlacement.OverBoard,
        headlineModifier = Modifier.focusRequester(focus),
        modifier = modifier,
        supporting = if (snapshot.newBest) {
            {
                NewBestSequence(
                    previousBest = snapshot.previousBest.toLong(),
                    newBest = snapshot.bestStack.toLong(),
                    stampLabel = bestLabel,
                    format = { chipsText(it) },
                )
            }
        } else {
            null
        },
    )
}
