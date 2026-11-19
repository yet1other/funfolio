package ge.yet.game.dominoes.ui.screen.result

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.compose.stringResource
import ge.yet.game.dominoes.component.result.DominoesMatchResultComponent
import ge.yet.game.dominoes.component.result.DominoesMatchSnapshot
import ge.yet.game.dominoes.component.result.DominoesRoundResultComponent
import ge.yet.game.dominoes.component.result.DominoesRoundSnapshot
import ge.yet.game.dominoes.generated.resources.MR
import ge.yet.game.dominoes.generated.resources.dominoes_change_level
import ge.yet.game.dominoes.generated.resources.dominoes_level_beaten
import ge.yet.game.dominoes.generated.resources.dominoes_match_wins
import ge.yet.game.dominoes.generated.resources.dominoes_match_won
import ge.yet.game.dominoes.generated.resources.dominoes_new_match
import ge.yet.game.dominoes.generated.resources.dominoes_next_round
import ge.yet.game.dominoes.generated.resources.dominoes_review
import ge.yet.game.dominoes.generated.resources.dominoes_round_blocked
import ge.yet.game.dominoes.generated.resources.dominoes_round_points
import ge.yet.game.dominoes.generated.resources.dominoes_round_to
import ge.yet.game.dominoes.generated.resources.dominoes_round_to_you
import ge.yet.game.dominoes.generated.resources.dominoes_score_entry
import ge.yet.game.dominoes.ui.common.seatName
import ge.yet.game.uikit.components.result.ResultPanel
import ge.yet.game.uikit.components.result.ResultPanelAction
import ge.yet.game.uikit.components.result.ResultPanelPlacement
import ge.yet.game.uikit.game.NewBestSequence
import ge.yet.game.uikit.game.NewBestStampStyle

internal object DominoesResultTags {
    const val Panel = "dominoes_result_panel"
}

/** The round result over the table, which stays where it was (rows faded). */
@Composable
internal fun DominoesRoundResultContent(component: DominoesRoundResultComponent, modifier: Modifier = Modifier) {
    OverTable(modifier) { panelModifier ->
        DominoesRoundResultPanel(component.snapshot, component::onNextRound, component::onReview, panelModifier)
    }
}

/** The match result over the final table. */
@Composable
internal fun DominoesMatchResultContent(component: DominoesMatchResultComponent, modifier: Modifier = Modifier) {
    OverTable(modifier) { panelModifier ->
        DominoesMatchResultPanel(component.snapshot, component::onNewMatch, component::onChangeLevel, component::onReview, panelModifier)
    }
}

/**
 * The panel is anchored to the bottom with 10 dp insets (to the panel side in
 * landscape) and takes every touch, so the table under it is still.
 */
@Composable
private fun OverTable(modifier: Modifier, panel: @Composable (Modifier) -> Unit) {
    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } } },
    ) {
        val landscape = maxWidth > maxHeight
        panel(
            Modifier
                .align(if (landscape) Alignment.CenterEnd else Alignment.BottomCenter)
                .padding(10.dp)
                .widthIn(max = if (landscape) 360.dp else 420.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .testTag(DominoesResultTags.Panel),
        )
    }
}

/**
 * The shared [ResultPanel] (OverBoard, no score): "Round to you", "Round to Kip"
 * or "Blocked · no score"; the detail "Kip 12 · Mo 4 · Ada 7 → +23"; Next round
 * and Review table.
 */
@Composable
internal fun DominoesRoundResultPanel(
    snapshot: DominoesRoundSnapshot,
    onNextRound: () -> Unit,
    onReview: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val winner = snapshot.winner
    val headline = when {
        winner == null -> stringResource(MR.strings.dominoes_round_blocked)
        snapshot.playerWon -> stringResource(MR.strings.dominoes_round_to_you)
        else -> stringResource(MR.strings.dominoes_round_to, stringResource(seatName(winner)))
    }
    val pips = snapshot.pipsLeft.indices
        .filter { it != winner }
        .map { stringResource(MR.strings.dominoes_score_entry, stringResource(seatName(it)), snapshot.pipsLeft[it]) }
        .joinToString(" · ")
    val detail = if (winner == null) pips else stringResource(MR.strings.dominoes_round_points, pips, snapshot.points)
    Panel(
        headline = headline,
        detail = detail,
        primary = stringResource(MR.strings.dominoes_next_round),
        onPrimary = onNextRound,
        secondary = listOf(ResultPanelAction(stringResource(MR.strings.dominoes_review), onReview)),
        stamp = null,
        modifier = modifier,
    )
}

/**
 * The match result: "Match won" or "Kip wins the match", the detail "You 104 ·
 * Kip 71 · Mo 58", the outlined stamp-only [NewBestSequence] on the first win at
 * a level, New match, Change level and Review table.
 */
@Composable
internal fun DominoesMatchResultPanel(
    snapshot: DominoesMatchSnapshot,
    onNewMatch: () -> Unit,
    onChangeLevel: () -> Unit,
    onReview: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val headline = if (snapshot.playerWon) {
        stringResource(MR.strings.dominoes_match_won)
    } else {
        stringResource(MR.strings.dominoes_match_wins, stringResource(seatName(snapshot.winner)))
    }
    val detail = snapshot.scores.indices
        .map { stringResource(MR.strings.dominoes_score_entry, stringResource(seatName(it)), snapshot.scores[it]) }
        .joinToString(" · ")
    Panel(
        headline = headline,
        detail = detail,
        primary = stringResource(MR.strings.dominoes_new_match),
        onPrimary = onNewMatch,
        secondary = listOf(
            ResultPanelAction(stringResource(MR.strings.dominoes_change_level), onChangeLevel),
            ResultPanelAction(stringResource(MR.strings.dominoes_review), onReview),
        ),
        stamp = snapshot.newBestLevel?.let { stringResource(MR.strings.dominoes_level_beaten, it) },
        modifier = modifier,
    )
}

@Composable
private fun Panel(
    headline: String,
    detail: String,
    primary: String,
    onPrimary: () -> Unit,
    secondary: List<ResultPanelAction>,
    stamp: String?,
    modifier: Modifier,
) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    ResultPanel(
        headline = headline,
        score = null,
        detail = detail,
        primaryLabel = primary,
        onPrimary = onPrimary,
        secondaryActions = secondary,
        placement = ResultPanelPlacement.OverBoard,
        headlineModifier = Modifier.focusRequester(focus),
        modifier = modifier,
        supporting = stamp?.let { label ->
            { NewBestSequence(stampLabel = label, stampStyle = NewBestStampStyle.Outlined) }
        },
    )
}
