package ge.yet.game.backgammon.ui.screen.game

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.unit.dp
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import ge.yet.game.backgammon.component.game.BackgammonComponent
import ge.yet.game.backgammon.component.game.store.BackgammonStore
import ge.yet.game.backgammon.component.game.store.BackgammonStore.Intent
import ge.yet.game.backgammon.domain.model.BackgammonMode
import ge.yet.game.backgammon.domain.model.BackgammonRecord
import ge.yet.game.backgammon.domain.model.BackgammonSide
import ge.yet.game.backgammon.ui.board.BackgammonBoardCanvas
import ge.yet.game.backgammon.ui.board.BackgammonBoardModel
import ge.yet.game.backgammon.ui.board.BackgammonColors
import ge.yet.game.backgammon.ui.board.BoardGeometry
import ge.yet.game.backgammon.ui.board.TableMetrics
import ge.yet.game.backgammon.ui.board.rememberBackgammonColors
import ge.yet.game.backgammon.ui.board.rememberFreshEvent
import ge.yet.game.backgammon.component.game.BackgammonVisualEvent
import ge.yet.game.uikit.motion.rememberReducedMotion

internal object BackgammonScreenTags {
    const val Board = "backgammon_board"
    const val OpponentRow = "backgammon_opponent_row"
    const val PlayerRow = "backgammon_player_row"
    const val Actions = "backgammon_actions"
    const val Primary = "backgammon_primary"
}

@Composable
internal fun BackgammonScreen(
    component: BackgammonComponent,
    modifier: Modifier = Modifier,
    chromeVisible: Boolean = true,
    interactive: Boolean = true,
) {
    val state by component.model.subscribeAsState()
    BackgammonScreen(
        state = state,
        onIntent = if (interactive) component::accept else { intent -> if (intent is Intent.EventPlayed) component.accept(intent) },
        modifier = modifier,
        chromeVisible = chromeVisible,
    )
}

/**
 * The playing screen: one full-screen table. [chromeVisible] false keeps the
 * board where it is and fades the rows out, for the final board under the
 * result panel.
 */
@Composable
internal fun BackgammonScreen(
    state: BackgammonStore.State,
    onIntent: (Intent) -> Unit,
    modifier: Modifier = Modifier,
    chromeVisible: Boolean = true,
) {
    val record = state.record
    if (state.loading || record == null) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    val colors = rememberBackgammonColors()
    val reduced = rememberReducedMotion()
    val bottom = bottomSide(record)
    // Each one-shot event plays once; a recreated screen shows the settled table.
    val fresh = rememberFreshEvent(state.event, state.playedEventId)
    LaunchedEffect(fresh?.id) { fresh?.let { onIntent(Intent.EventPlayed(it.id)) } }

    val chromeAlpha by animateFloatAsState(if (chromeVisible) 1f else 0f, label = "backgammonChrome")
    val chrome = Modifier
        .graphicsLayer { alpha = chromeAlpha }
        .then(if (chromeVisible) Modifier else Modifier.clearAndSetSemantics { })

    BoxWithConstraints(modifier.fillMaxSize()) {
        val metrics = TableMetrics.of(maxWidth.value, maxHeight.value)
        val opponentRow = @Composable { m: Modifier ->
            SideRow(state, record, bottom.opponent, colors, dice = false, fresh = fresh, reduced = reduced, modifier = m.testTag(BackgammonScreenTags.OpponentRow))
        }
        val playerRow = @Composable { m: Modifier ->
            SideRow(state, record, bottom, colors, dice = true, fresh = fresh, reduced = reduced, modifier = m.testTag(BackgammonScreenTags.PlayerRow))
        }
        val actions = @Composable { m: Modifier -> ActionRow(state, record, onIntent, m.testTag(BackgammonScreenTags.Actions)) }
        val board = @Composable {
            BoardArea(state, record, metrics, bottom, colors, fresh, reduced, onIntent, chromeVisible)
        }
        if (!metrics.landscape) {
            BackgammonPortraitLayout(
                metrics = metrics,
                modifier = Modifier.fillMaxSize(),
                top = { opponentRow(chrome.semantics { traversalIndex = 1f }) },
                board = board,
                bottom = {
                    Column(chrome.verticalScroll(rememberScrollState()).semantics { traversalIndex = 3f }) {
                        playerRow(Modifier)
                        actions(Modifier)
                    }
                },
            )
        } else {
            BackgammonLandscapeLayout(
                metrics = metrics,
                modifier = Modifier.fillMaxSize(),
                board = board,
                panel = {
                    Column(
                        chrome.verticalScroll(rememberScrollState()).semantics { traversalIndex = 3f },
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        opponentRow(Modifier)
                        playerRow(Modifier)
                        actions(Modifier)
                    }
                },
            )
        }
    }
}

/** The side whose home board is at the bottom right: the player against the AI, White between two players. */
internal fun bottomSide(record: BackgammonRecord): BackgammonSide =
    if (record.setup.mode == BackgammonMode.AI) record.setup.humanSide else BackgammonSide.WHITE

@Composable
private fun BoardArea(
    state: BackgammonStore.State,
    record: BackgammonRecord,
    metrics: TableMetrics,
    bottom: BackgammonSide,
    colors: BackgammonColors,
    fresh: BackgammonVisualEvent?,
    reduced: Boolean,
    onIntent: (Intent) -> Unit,
    chromeVisible: Boolean,
) {
    val density = LocalDensity.current
    val geometry = remember(metrics, density.density, bottom) { BoardGeometry(metrics, density.density, bottom) }
    val game = record.game
    val model = BackgammonBoardModel(
        board = game.board,
        sideToMove = game.sideToMove,
        selected = state.selected,
        targets = state.targets,
        lastTurn = record.lastTurn,
        hint = state.hint,
        interactive = state.interactive && chromeVisible,
        noLegalMove = state.noLegalMove && !game.isOver,
    )
    Box(
        Modifier
            .size(metrics.boardWidthDp.dp, metrics.boardHeightDp.dp)
            .semantics { traversalIndex = 2f }
            .testTag(BackgammonScreenTags.Board),
    ) {
        BackgammonBoardCanvas(
            model = model,
            geometry = geometry,
            colors = colors,
            event = fresh,
            reducedMotion = reduced,
            onTap = { onIntent(Intent.Tap(it)) },
            onDrop = { from, to -> onIntent(Intent.Drop(from, to)) },
            modifier = Modifier.fillMaxSize(),
        )
    }
}
