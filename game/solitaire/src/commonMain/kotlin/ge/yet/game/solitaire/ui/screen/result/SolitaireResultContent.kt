package ge.yet.game.solitaire.ui.screen.result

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
import ge.yet.game.solitaire.component.result.SolitaireResultComponent
import ge.yet.game.solitaire.component.result.SolitaireResultSnapshot
import ge.yet.game.solitaire.generated.resources.MR
import ge.yet.game.solitaire.generated.resources.solitaire_best_score
import ge.yet.game.solitaire.generated.resources.solitaire_moves
import ge.yet.game.solitaire.generated.resources.solitaire_new_deal
import ge.yet.game.solitaire.generated.resources.solitaire_replay_deal
import ge.yet.game.solitaire.generated.resources.solitaire_score_line
import ge.yet.game.solitaire.generated.resources.solitaire_solved
import ge.yet.game.solitaire.ui.common.modeText
import ge.yet.game.solitaire.ui.common.scoreText
import ge.yet.game.uikit.components.result.ResultOverBoard
import ge.yet.game.uikit.components.result.ResultPanel
import ge.yet.game.uikit.components.result.ResultPanelPlacement
import ge.yet.game.uikit.game.NewBestSequence

internal object SolitaireResultTags {
    const val Panel = "solitaire_result_panel"
}

/** The win panel over the final table: anchored to the bottom, or to the panel side in landscape. */
@Composable
internal fun SolitaireResultContent(component: SolitaireResultComponent, modifier: Modifier = Modifier) {
    ResultOverBoard(modifier) {
        val landscape = maxWidth > maxHeight
        SolitaireResultPanel(
            component.snapshot,
            component::onNewDeal,
            component::onReplayDeal,
            Modifier
                .align(if (landscape) Alignment.CenterEnd else Alignment.BottomCenter)
                .padding(10.dp)
                .widthIn(max = if (landscape) 360.dp else 420.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .testTag(SolitaireResultTags.Panel),
        )
    }
}

@Composable
internal fun SolitaireResultPanel(
    snapshot: SolitaireResultSnapshot,
    onNewDeal: () -> Unit,
    onReplayDeal: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    val best = stringResource(MR.strings.solitaire_best_score)
    ResultPanel(
        headline = stringResource(MR.strings.solitaire_solved),
        score = scoreText(snapshot.score.toLong()),
        scoreDescription = snapshot.score.toString(),
        detail = stringResource(
            MR.strings.solitaire_score_line,
            modeText(snapshot.mode),
            pluralStringResource(MR.plurals.solitaire_moves, snapshot.moves, snapshot.moves),
        ),
        primaryLabel = stringResource(MR.strings.solitaire_new_deal),
        onPrimary = onNewDeal,
        secondaryLabel = stringResource(MR.strings.solitaire_replay_deal),
        onSecondary = onReplayDeal,
        placement = ResultPanelPlacement.OverBoard,
        headlineModifier = Modifier.focusRequester(focus),
        modifier = modifier,
        supporting = snapshot.newBest?.let { newBest ->
            {
                val previous = snapshot.previousBest
                if (previous == null) {
                    // The mode's first win has no best to strike through.
                    NewBestSequence(stampLabel = best)
                } else {
                    NewBestSequence(previousBest = previous.toLong(), newBest = newBest.toLong(), stampLabel = best, format = ::scoreText)
                }
            }
        },
    )
}
