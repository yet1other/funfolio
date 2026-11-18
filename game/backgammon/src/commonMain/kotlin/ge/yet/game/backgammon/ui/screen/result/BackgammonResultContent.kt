package ge.yet.game.backgammon.ui.screen.result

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
import dev.icerock.moko.resources.compose.pluralStringResource
import dev.icerock.moko.resources.compose.stringResource
import ge.yet.game.backgammon.component.result.BackgammonResultComponent
import ge.yet.game.backgammon.component.result.BackgammonResultSnapshot
import ge.yet.game.backgammon.domain.model.BackgammonSide
import ge.yet.game.backgammon.domain.model.BackgammonWinKind
import ge.yet.game.backgammon.generated.resources.MR
import ge.yet.game.backgammon.generated.resources.backgammon_change_level
import ge.yet.game.backgammon.generated.resources.backgammon_kind_backgammon
import ge.yet.game.backgammon.generated.resources.backgammon_kind_gammon
import ge.yet.game.backgammon.generated.resources.backgammon_kind_single
import ge.yet.game.backgammon.generated.resources.backgammon_level_beaten
import ge.yet.game.backgammon.generated.resources.backgammon_new_game
import ge.yet.game.backgammon.generated.resources.backgammon_points
import ge.yet.game.backgammon.generated.resources.backgammon_result_detail
import ge.yet.game.backgammon.generated.resources.backgammon_result_resigned
import ge.yet.game.backgammon.generated.resources.backgammon_result_wins
import ge.yet.game.backgammon.generated.resources.backgammon_result_you_win
import ge.yet.game.backgammon.generated.resources.backgammon_review
import ge.yet.game.backgammon.ui.common.sideName
import ge.yet.game.uikit.components.result.ResultPanel
import ge.yet.game.uikit.components.result.ResultPanelAction
import ge.yet.game.uikit.components.result.ResultPanelPlacement
import ge.yet.game.uikit.game.NewBestSequence
import ge.yet.game.uikit.game.NewBestStampStyle

internal object BackgammonResultTags {
    const val Panel = "backgammon_result_panel"
}

/**
 * The result over the final table: the board stays where it was (rows
 * faded), the panel is anchored to the bottom with 10 dp insets (to the panel
 * side in landscape) and takes every touch, so the board under it is still.
 */
@Composable
internal fun BackgammonResultContent(component: BackgammonResultComponent, modifier: Modifier = Modifier) {
    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } } },
    ) {
        val landscape = maxWidth > maxHeight
        BackgammonResultPanel(
            snapshot = component.snapshot,
            onNewGame = component::onNewGame,
            onChangeLevel = component::onChangeLevel,
            onReview = component::onReview,
            modifier = Modifier
                .align(if (landscape) Alignment.CenterEnd else Alignment.BottomCenter)
                .padding(10.dp)
                .widthIn(max = if (landscape) 360.dp else 420.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .testTag(BackgammonResultTags.Panel),
        )
    }
}

/**
 * The shared [ResultPanel] over the board ([ResultPanelPlacement.OverBoard],
 * no score): "You win" or "Black wins", the detail "Gammon · 2 points", the
 * outlined stamp-only [NewBestSequence] on the first win at a level, New game,
 * and Change level with Review in one row. There is no Take back.
 */
@Composable
internal fun BackgammonResultPanel(
    snapshot: BackgammonResultSnapshot,
    onNewGame: () -> Unit,
    onChangeLevel: () -> Unit,
    onReview: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val winner = if (snapshot.whiteWon) BackgammonSide.WHITE else BackgammonSide.BLACK
    val headline = if (snapshot.vsAi && snapshot.playerWon) {
        stringResource(MR.strings.backgammon_result_you_win)
    } else {
        stringResource(MR.strings.backgammon_result_wins, stringResource(sideName(winner)))
    }
    val kind = stringResource(
        when (snapshot.kind) {
            BackgammonWinKind.SINGLE -> MR.strings.backgammon_kind_single
            BackgammonWinKind.GAMMON -> MR.strings.backgammon_kind_gammon
            BackgammonWinKind.BACKGAMMON -> MR.strings.backgammon_kind_backgammon
        },
    )
    val points = pluralStringResource(MR.plurals.backgammon_points, snapshot.points, snapshot.points)
    var detail = stringResource(MR.strings.backgammon_result_detail, kind, points)
    if (snapshot.resigned) {
        val resigned = stringResource(MR.strings.backgammon_result_resigned, stringResource(sideName(winner.opponent)))
        detail = stringResource(MR.strings.backgammon_result_detail, resigned, detail)
    }
    val secondary = buildList {
        if (snapshot.vsAi) add(ResultPanelAction(stringResource(MR.strings.backgammon_change_level), onChangeLevel))
        add(ResultPanelAction(stringResource(MR.strings.backgammon_review), onReview))
    }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    ResultPanel(
        headline = headline,
        score = null,
        detail = detail,
        primaryLabel = stringResource(MR.strings.backgammon_new_game),
        onPrimary = onNewGame,
        secondaryActions = secondary,
        placement = ResultPanelPlacement.OverBoard,
        headlineModifier = Modifier.focusRequester(focus),
        modifier = modifier,
        supporting = snapshot.newBestLevel?.let { level ->
            {
                NewBestSequence(
                    stampLabel = stringResource(MR.strings.backgammon_level_beaten, level),
                    stampStyle = NewBestStampStyle.Outlined,
                )
            }
        },
    )
}
