package ge.yet.game.checkers.ui.screen.result

import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.icerock.moko.resources.compose.pluralStringResource
import dev.icerock.moko.resources.compose.stringResource
import ge.yet.game.checkers.component.result.CheckersResultComponent
import ge.yet.game.checkers.component.result.CheckersResultKind
import ge.yet.game.checkers.component.result.CheckersResultSnapshot
import ge.yet.game.checkers.domain.rules.CheckersColor
import ge.yet.game.checkers.generated.resources.MR
import ge.yet.game.checkers.generated.resources.checkers_level_beaten
import ge.yet.game.checkers.generated.resources.checkers_moves_count
import ge.yet.game.checkers.generated.resources.checkers_new_game
import ge.yet.game.checkers.generated.resources.checkers_reason_king_moves
import ge.yet.game.checkers.generated.resources.checkers_reason_repetition
import ge.yet.game.checkers.generated.resources.checkers_reason_resigned
import ge.yet.game.checkers.generated.resources.checkers_result_draw
import ge.yet.game.checkers.generated.resources.checkers_result_hints
import ge.yet.game.checkers.generated.resources.checkers_result_line
import ge.yet.game.checkers.generated.resources.checkers_result_loss
import ge.yet.game.checkers.generated.resources.checkers_result_review
import ge.yet.game.checkers.generated.resources.checkers_result_win
import ge.yet.game.checkers.generated.resources.checkers_result_wins
import ge.yet.game.checkers.ui.common.colorRes
import ge.yet.game.uikit.components.result.ResultPanel
import ge.yet.game.uikit.game.NewBestSequence

internal object CheckersResultTags {
    const val Panel = "checkers_result_panel"
}

/**
 * The result panel over the final board (canvas win phone). The board is the
 * Playing screen beneath, kept in place with its chrome faded out, so the
 * board and the XL "Win" stay visible above the panel. The panel is anchored
 * to the bottom with 12 dp side and bottom insets (in landscape, to the info
 * side). It blocks input to the board; focus lands on the headline.
 */
@Composable
internal fun CheckersResultContent(component: CheckersResultComponent, modifier: Modifier = Modifier) {
    BoxWithConstraints(
        modifier
            .fillMaxSize()
            // Taps never reach the final board under the panel.
            .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } } },
    ) {
        val landscape = maxWidth > maxHeight
        CheckersResultPanel(
            snapshot = component.snapshot,
            onNewGame = component::onNewGame,
            onReview = component::onReview,
            modifier = Modifier
                .align(if (landscape) Alignment.CenterEnd else Alignment.BottomCenter)
                .padding(12.dp)
                .widthIn(max = if (landscape) 360.dp else 420.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .testTag(CheckersResultTags.Panel),
        )
    }
}

/**
 * The shared [ResultPanel], filled as it intends: the headline (Win, Loss or
 * Draw), the score slot with the game's score ("1–0", "0–1", "½–½"), one
 * 13 sp line ("White wins · 28 moves", two lines at most), the new-best
 * stamp, New game and Review. Take back is absent: undo ends with the game
 * (owner override).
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
    val outcome = when (snapshot.kind) {
        CheckersResultKind.NO_PIECES, CheckersResultKind.NO_MOVES ->
            stringResource(MR.strings.checkers_result_wins, stringResource(colorRes(winner ?: CheckersColor.WHITE)))
        CheckersResultKind.RESIGNED ->
            stringResource(MR.strings.checkers_reason_resigned, stringResource(colorRes(winner?.opposite ?: CheckersColor.WHITE))).trimEnd('.')
        CheckersResultKind.REPETITION -> stringResource(MR.strings.checkers_reason_repetition).trimEnd('.')
        CheckersResultKind.KING_MOVES -> stringResource(MR.strings.checkers_reason_king_moves).trimEnd('.')
    }
    val score = when (snapshot.whiteWon) {
        true -> "1–0"
        false -> "0–1"
        null -> "½–½"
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
            Text(
                text = stringResource(MR.strings.checkers_result_line, outcome, moves),
                style = TextStyle(fontSize = 13.sp, lineHeight = 18.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 2,
            )
            if (snapshot.vsAi && snapshot.hintsUsed > 0) {
                Text(
                    text = stringResource(MR.strings.checkers_result_hints, snapshot.hintsUsed),
                    style = TextStyle(fontSize = 13.sp, lineHeight = 18.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            snapshot.newBestLevel?.let { level ->
                NewBestSequence(
                    previousBest = 0L,
                    newBest = level.toLong(),
                    stampLabel = stringResource(MR.strings.checkers_level_beaten, level).uppercase(),
                    format = { it.toString() },
                )
            }
        },
    )
}
