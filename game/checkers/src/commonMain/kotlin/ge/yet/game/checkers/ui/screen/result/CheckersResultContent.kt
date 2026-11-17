package ge.yet.game.checkers.ui.screen.result

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import dev.icerock.moko.resources.compose.pluralStringResource
import dev.icerock.moko.resources.compose.stringResource
import ge.yet.game.checkers.component.game.CheckersComponent
import ge.yet.game.checkers.component.result.CheckersResultComponent
import ge.yet.game.checkers.component.result.CheckersResultKind
import ge.yet.game.checkers.component.result.CheckersResultSnapshot
import ge.yet.game.checkers.domain.rules.CheckersColor
import ge.yet.game.checkers.generated.resources.MR
import ge.yet.game.checkers.generated.resources.checkers_level_beaten
import ge.yet.game.checkers.generated.resources.checkers_moves_count
import ge.yet.game.checkers.generated.resources.checkers_new_game
import ge.yet.game.checkers.generated.resources.checkers_reason_king_moves
import ge.yet.game.checkers.generated.resources.checkers_reason_no_moves
import ge.yet.game.checkers.generated.resources.checkers_reason_no_pieces
import ge.yet.game.checkers.generated.resources.checkers_reason_repetition
import ge.yet.game.checkers.generated.resources.checkers_reason_resigned
import ge.yet.game.checkers.generated.resources.checkers_result_draw
import ge.yet.game.checkers.generated.resources.checkers_result_detail
import ge.yet.game.checkers.generated.resources.checkers_result_draw_score
import ge.yet.game.checkers.generated.resources.checkers_result_hints
import ge.yet.game.checkers.generated.resources.checkers_result_loss
import ge.yet.game.checkers.generated.resources.checkers_result_review
import ge.yet.game.checkers.generated.resources.checkers_result_score
import ge.yet.game.checkers.generated.resources.checkers_result_win
import ge.yet.game.checkers.ui.common.colorRes
import ge.yet.game.checkers.ui.screen.game.CheckersScreen
import ge.yet.game.uikit.components.result.ResultPanel
import ge.yet.game.uikit.game.NewBestSequence

internal object CheckersResultTags {
    const val Panel = "checkers_result_panel"
}

/** The result panel over the dimmed final board; focus lands on the headline first. */
@Composable
internal fun CheckersResultContent(component: CheckersResultComponent, playing: CheckersComponent?, modifier: Modifier = Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) {
        if (playing != null) {
            val state by playing.model.subscribeAsState()
            CheckersScreen(state = state.copy(sheetOpen = false, selected = null, path = emptyList(), landings = emptyList(), steps = emptyList(), event = null), onIntent = {}, modifier = Modifier.fillMaxSize().alpha(0.35f))
        }
        CheckersResultPanel(
            snapshot = component.snapshot,
            onNewGame = component::onNewGame,
            onReview = component::onReview,
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(24.dp).widthIn(max = 420.dp).fillMaxWidth().testTag(CheckersResultTags.Panel),
        )
    }
}

/**
 * Headline Win, Loss or Draw, the winning side (or Draw) as the score line, and
 * "28 moves. <reason>" below it: the brief's "Black · 28 moves" split in two so the
 * display line never truncates.
 */
@Composable
internal fun CheckersResultPanel(snapshot: CheckersResultSnapshot, onNewGame: () -> Unit, onReview: () -> Unit, modifier: Modifier = Modifier) {
    val headline = stringResource(
        when {
            snapshot.isDraw -> MR.strings.checkers_result_draw
            snapshot.vsAi && !snapshot.playerWon -> MR.strings.checkers_result_loss
            else -> MR.strings.checkers_result_win
        },
    )
    val moves = pluralStringResource(MR.plurals.checkers_moves_count, snapshot.moves, snapshot.moves)
    val winner = snapshot.whiteWon?.let { if (it) CheckersColor.WHITE else CheckersColor.BLACK }
    // The display line stays short ("White", "Draw"); the move count joins the reason below.
    val score = if (winner == null) {
        stringResource(MR.strings.checkers_result_draw_score)
    } else {
        stringResource(MR.strings.checkers_result_score, stringResource(colorRes(winner)))
    }
    val loser = winner?.opposite?.let { stringResource(colorRes(it)) } ?: ""
    val reason = when (snapshot.kind) {
        CheckersResultKind.NO_PIECES -> stringResource(MR.strings.checkers_reason_no_pieces, loser)
        CheckersResultKind.NO_MOVES -> stringResource(MR.strings.checkers_reason_no_moves, loser)
        CheckersResultKind.REPETITION -> stringResource(MR.strings.checkers_reason_repetition)
        CheckersResultKind.KING_MOVES -> stringResource(MR.strings.checkers_reason_king_moves)
        CheckersResultKind.RESIGNED -> stringResource(MR.strings.checkers_reason_resigned, loser)
    }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    ResultPanel(
        headline = headline,
        score = score,
        primaryLabel = stringResource(MR.strings.checkers_new_game),
        onPrimary = onNewGame,
        secondaryLabel = stringResource(MR.strings.checkers_result_review),
        onSecondary = onReview,
        headlineModifier = Modifier.focusRequester(focus),
        modifier = modifier,
        supporting = {
            Text(stringResource(MR.strings.checkers_result_detail, moves, reason), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            if (snapshot.vsAi && snapshot.hintsUsed > 0) {
                Text(stringResource(MR.strings.checkers_result_hints, snapshot.hintsUsed), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            snapshot.newBestLevel?.let { level ->
                NewBestSequence(previousBest = 0L, newBest = level.toLong(), stampLabel = stringResource(MR.strings.checkers_level_beaten, level), format = { it.toString() })
            }
        },
    )
}
