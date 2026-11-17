package ge.yet.game.chess.ui.screen.result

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
import ge.yet.game.chess.component.game.ChessComponent
import ge.yet.game.chess.component.result.ChessResultComponent
import ge.yet.game.chess.component.result.ChessResultKind
import ge.yet.game.chess.component.result.ChessResultSnapshot
import ge.yet.game.chess.domain.rules.ChessColor
import ge.yet.game.chess.generated.resources.MR
import ge.yet.game.chess.generated.resources.chess_level_beaten
import ge.yet.game.chess.generated.resources.chess_moves_count
import ge.yet.game.chess.generated.resources.chess_new_game
import ge.yet.game.chess.generated.resources.chess_reason_checkmate
import ge.yet.game.chess.generated.resources.chess_reason_fifty
import ge.yet.game.chess.generated.resources.chess_reason_material
import ge.yet.game.chess.generated.resources.chess_reason_repetition
import ge.yet.game.chess.generated.resources.chess_reason_resigned
import ge.yet.game.chess.generated.resources.chess_reason_stalemate
import ge.yet.game.chess.generated.resources.chess_result_checkmate
import ge.yet.game.chess.generated.resources.chess_result_draw
import ge.yet.game.chess.generated.resources.chess_result_detail
import ge.yet.game.chess.generated.resources.chess_result_draw_score
import ge.yet.game.chess.generated.resources.chess_result_hints
import ge.yet.game.chess.generated.resources.chess_result_resigned
import ge.yet.game.chess.generated.resources.chess_result_review
import ge.yet.game.chess.generated.resources.chess_result_stalemate
import ge.yet.game.chess.generated.resources.chess_result_wins
import ge.yet.game.chess.ui.common.colorRes
import ge.yet.game.chess.ui.screen.game.ChessScreen
import ge.yet.game.uikit.components.result.ResultPanel
import ge.yet.game.uikit.game.NewBestSequence

internal object ChessResultTags {
    const val Panel = "chess_result_panel"
}

/**
 * The result panel over the final board. The board behind is the Playing
 * screen, dimmed and not interactive. Focus lands on the headline first.
 */
@Composable
internal fun ChessResultContent(
    component: ChessResultComponent,
    playing: ChessComponent?,
    modifier: Modifier = Modifier,
) {
    Box(modifier, contentAlignment = Alignment.Center) {
        if (playing != null) {
            val state by playing.model.subscribeAsState()
            ChessScreen(state = state.copy(sheetOpen = false, selected = null, targets = emptyList(), event = null), onIntent = {}, modifier = Modifier.fillMaxSize().alpha(0.35f))
        }
        ChessResultPanel(
            snapshot = component.snapshot,
            onNewGame = component::onNewGame,
            onReview = component::onReview,
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(24.dp)
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .testTag(ChessResultTags.Panel),
        )
    }
}

@Composable
internal fun ChessResultPanel(
    snapshot: ChessResultSnapshot,
    onNewGame: () -> Unit,
    onReview: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val headline = stringResource(
        when (snapshot.kind) {
            ChessResultKind.CHECKMATE -> MR.strings.chess_result_checkmate
            ChessResultKind.STALEMATE -> MR.strings.chess_result_stalemate
            ChessResultKind.RESIGNED -> MR.strings.chess_result_resigned
            else -> MR.strings.chess_result_draw
        },
    )
    val moves = pluralStringResource(MR.plurals.chess_moves_count, snapshot.moves, snapshot.moves)
    // The display line stays short ("White wins", "Draw"); the move count joins the reason below,
    // so the brief's "White wins · 34 moves" never truncates at display size.
    val score = when (val white = snapshot.whiteWon) {
        null -> stringResource(MR.strings.chess_result_draw_score)
        else -> stringResource(MR.strings.chess_result_wins, stringResource(colorRes(if (white) ChessColor.WHITE else ChessColor.BLACK)))
    }
    val reason = when (snapshot.kind) {
        ChessResultKind.CHECKMATE -> stringResource(MR.strings.chess_reason_checkmate)
        ChessResultKind.STALEMATE -> stringResource(MR.strings.chess_reason_stalemate)
        ChessResultKind.REPETITION -> stringResource(MR.strings.chess_reason_repetition)
        ChessResultKind.FIFTY_MOVES -> stringResource(MR.strings.chess_reason_fifty)
        ChessResultKind.INSUFFICIENT_MATERIAL -> stringResource(MR.strings.chess_reason_material)
        ChessResultKind.RESIGNED -> stringResource(
            MR.strings.chess_reason_resigned,
            stringResource(colorRes(if (snapshot.whiteWon == true) ChessColor.BLACK else ChessColor.WHITE)),
        )
    }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    ResultPanel(
        headline = headline,
        score = score,
        primaryLabel = stringResource(MR.strings.chess_new_game),
        onPrimary = onNewGame,
        secondaryLabel = stringResource(MR.strings.chess_result_review),
        onSecondary = onReview,
        headlineModifier = Modifier.focusRequester(focus),
        modifier = modifier,
        supporting = {
            Text(
                text = stringResource(MR.strings.chess_result_detail, moves, reason),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (snapshot.vsAi && snapshot.hintsUsed > 0) {
                Text(
                    text = stringResource(MR.strings.chess_result_hints, snapshot.hintsUsed),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            snapshot.newBestLevel?.let { level ->
                NewBestSequence(
                    previousBest = 0L,
                    newBest = level.toLong(),
                    stampLabel = stringResource(MR.strings.chess_level_beaten, level),
                    format = { it.toString() },
                )
            }
        },
    )
}
