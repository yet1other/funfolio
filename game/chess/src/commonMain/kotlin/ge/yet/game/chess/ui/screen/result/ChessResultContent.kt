package ge.yet.game.chess.ui.screen.result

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
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.compose.pluralStringResource
import dev.icerock.moko.resources.compose.stringResource
import ge.yet.game.chess.component.result.ChessResultComponent
import ge.yet.game.chess.component.result.ChessResultKind
import ge.yet.game.chess.component.result.ChessResultSnapshot
import ge.yet.game.chess.domain.rules.ChessColor
import ge.yet.game.chess.generated.resources.MR
import ge.yet.game.chess.generated.resources.chess_level_beaten
import ge.yet.game.chess.generated.resources.chess_moves_count
import ge.yet.game.chess.generated.resources.chess_new_game
import ge.yet.game.chess.generated.resources.chess_reason_fifty
import ge.yet.game.chess.generated.resources.chess_reason_material
import ge.yet.game.chess.generated.resources.chess_reason_repetition
import ge.yet.game.chess.generated.resources.chess_reason_resigned
import ge.yet.game.chess.generated.resources.chess_reason_stalemate
import ge.yet.game.chess.generated.resources.chess_result_checkmate
import ge.yet.game.chess.generated.resources.chess_result_draw
import ge.yet.game.chess.generated.resources.chess_result_hints
import ge.yet.game.chess.generated.resources.chess_result_line
import ge.yet.game.chess.generated.resources.chess_result_resigned
import ge.yet.game.chess.generated.resources.chess_result_review
import ge.yet.game.chess.generated.resources.chess_result_stalemate
import ge.yet.game.chess.generated.resources.chess_result_wins
import ge.yet.game.chess.ui.common.colorRes
import ge.yet.game.uikit.components.result.ResultPanel
import ge.yet.game.uikit.components.result.ResultPanelAction
import ge.yet.game.uikit.components.result.ResultPanelPlacement
import ge.yet.game.uikit.game.NewBestSequence
import ge.yet.game.uikit.game.NewBestStampStyle

internal object ChessResultTags {
    const val Panel = "chess_result_panel"
}

/**
 * The result panel over the final board (canvas checkmate phone). The board
 * is the Playing screen beneath, kept in place with its chrome faded out, so
 * the board and the XL label stay visible above the panel. The panel is
 * anchored to the bottom with 12 dp side and bottom insets (in landscape, to
 * the info side). It blocks input to the board; focus lands on the headline.
 */
@Composable
internal fun ChessResultContent(component: ChessResultComponent, modifier: Modifier = Modifier) {
    BoxWithConstraints(
        modifier
            .fillMaxSize()
            // Taps never reach the final board under the panel.
            .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } } },
    ) {
        val landscape = maxWidth > maxHeight
        ChessResultPanel(
            snapshot = component.snapshot,
            onNewGame = component::onNewGame,
            onReview = component::onReview,
            modifier = Modifier
                .align(if (landscape) Alignment.CenterEnd else Alignment.BottomCenter)
                .padding(12.dp)
                .widthIn(max = if (landscape) 360.dp else 420.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .testTag(ChessResultTags.Panel),
        )
    }
}

/**
 * The shared [ResultPanel] over the final board ([ResultPanelPlacement.OverBoard]):
 * the headline, no score line, one detail line ("White wins · 34 moves", two
 * lines at most), the hints line, the outlined stamp-only new-best moment, New
 * game and Review. Take back is absent: undo ends with the game (owner override).
 */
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
    val outcome = when (snapshot.kind) {
        ChessResultKind.CHECKMATE -> wins(snapshot)
        ChessResultKind.RESIGNED -> stringResource(
            MR.strings.chess_reason_resigned,
            stringResource(colorRes(if (snapshot.whiteWon == true) ChessColor.BLACK else ChessColor.WHITE)),
        ).trimEnd('.') + " · " + wins(snapshot)
        ChessResultKind.STALEMATE -> stringResource(MR.strings.chess_reason_stalemate).trimEnd('.')
        ChessResultKind.REPETITION -> stringResource(MR.strings.chess_reason_repetition).trimEnd('.')
        ChessResultKind.FIFTY_MOVES -> stringResource(MR.strings.chess_reason_fifty).trimEnd('.')
        ChessResultKind.INSUFFICIENT_MATERIAL -> stringResource(MR.strings.chess_reason_material).trimEnd('.')
    }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    ResultPanel(
        headline = headline,
        score = null,
        detail = stringResource(MR.strings.chess_result_line, outcome, moves),
        primaryLabel = stringResource(MR.strings.chess_new_game),
        onPrimary = onNewGame,
        secondaryActions = listOf(ResultPanelAction(stringResource(MR.strings.chess_result_review), onReview)),
        placement = ResultPanelPlacement.OverBoard,
        headlineModifier = Modifier.focusRequester(focus),
        modifier = modifier,
        supporting = {
            if (snapshot.vsAi && snapshot.hintsUsed > 0) {
                Text(
                    text = stringResource(MR.strings.chess_result_hints, snapshot.hintsUsed),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            snapshot.newBestLevel?.let { level ->
                NewBestSequence(
                    stampLabel = stringResource(MR.strings.chess_level_beaten, level),
                    stampStyle = NewBestStampStyle.Outlined,
                )
            }
        },
    )
}

@Composable
private fun wins(snapshot: ChessResultSnapshot): String = stringResource(
    MR.strings.chess_result_wins,
    stringResource(colorRes(if (snapshot.whiteWon == true) ChessColor.WHITE else ChessColor.BLACK)),
)
