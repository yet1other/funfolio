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
import androidx.compose.runtime.Stable
import androidx.compose.runtime.saveable.rememberSaveable
import ge.yet.game.backgammon.ui.common.sideName
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import dev.icerock.moko.resources.compose.stringResource
import ge.yet.game.backgammon.generated.resources.MR
import ge.yet.game.backgammon.generated.resources.backgammon_popup_backgammon
import ge.yet.game.backgammon.generated.resources.backgammon_popup_gammon
import ge.yet.game.backgammon.generated.resources.backgammon_popup_hit
import ge.yet.game.backgammon.generated.resources.backgammon_popup_win
import ge.yet.game.backgammon.ui.board.BackgammonBoardEffects
import ge.yet.game.backgammon.ui.board.BackgammonBoardSemantics
import ge.yet.game.backgammon.ui.board.MoveAnnouncer
import ge.yet.game.backgammon.ui.board.EffectLabels
import ge.yet.game.backgammon.ui.tutorial.BackgammonTutorialOverlay
import ge.yet.game.backgammon.ui.tutorial.tutorialStep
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

    val anchors = remember { TableAnchors() }
    var resigning by rememberSaveable { mutableStateOf(false) }
    val tutorial = if (chromeVisible) tutorialStep(state) else null
    // The tutorial ends on the real action: the first checker move.
    LaunchedEffect(state.tutorialSeen, record.game.turnMoves.isNotEmpty()) {
        if (!state.tutorialSeen && state.humanToMove && record.game.turnMoves.isNotEmpty()) onIntent(Intent.CompleteTutorial)
    }

    BoxWithConstraints(modifier.fillMaxSize().onGloballyPositioned { anchors.root = it.boundsInRoot() }) {
        val metrics = TableMetrics.of(maxWidth.value, maxHeight.value)
        val opponentRow = @Composable { m: Modifier ->
            SideRow(state, record, bottom.opponent, colors, dice = false, fresh = fresh, reduced = reduced, modifier = m.testTag(BackgammonScreenTags.OpponentRow))
        }
        val playerRow = @Composable { m: Modifier ->
            SideRow(state, record, bottom, colors, dice = true, fresh = fresh, reduced = reduced, modifier = m.testTag(BackgammonScreenTags.PlayerRow))
        }
        val actions = @Composable { m: Modifier ->
            ActionRow(
                state, record, onIntent, m.testTag(BackgammonScreenTags.Actions),
                onResign = { resigning = true },
                primaryModifier = if (tutorial != null) Modifier.onGloballyPositioned { anchors.primary = it.boundsInRoot() } else Modifier,
            )
        }
        val density = LocalDensity.current
        val geometry = remember(metrics, density.density, bottom) { BoardGeometry(metrics, density.density, bottom) }
        val board = @Composable {
            BoardArea(
                state, record, metrics, geometry, colors, fresh, reduced, onIntent, chromeVisible,
                Modifier.onGloballyPositioned { if (tutorial != null) anchors.board = it.boundsInRoot() },
            )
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
        if (tutorial != null && anchors.board != Rect.Zero) {
            BackgammonTutorialOverlay(
                step = tutorial,
                state = state,
                geometry = geometry,
                boardOrigin = anchors.board.topLeft - anchors.root.topLeft,
                primary = anchors.primary.translate(-anchors.root.topLeft),
                onSkip = { onIntent(Intent.CompleteTutorial) },
            )
        }
    }
    if (state.sheetOpen && chromeVisible) {
        NewGameSheet(
            draft = state.draft,
            colors = colors,
            onDraft = { onIntent(Intent.EditDraft(it)) },
            onStart = { onIntent(Intent.NewGame) },
            // On the first open there is no game to return to: putting the sheet away starts the drafted one.
            onDismiss = { onIntent(if (record.started()) Intent.DismissNewGame else Intent.NewGame) },
        )
    }
    if (resigning && chromeVisible && !record.game.isOver) {
        val loser = if (record.setup.mode == BackgammonMode.AI) record.setup.humanSide else record.game.sideToMove
        ResignDialog(
            winner = stringResource(sideName(loser.opponent)),
            onConfirm = {
                resigning = false
                onIntent(Intent.Resign)
            },
            onDismiss = { resigning = false },
        )
    }
}

/** A game counts as started once a checker moved or it ended; until then the new-game sheet cannot be put away. */
private fun BackgammonRecord.started(): Boolean = game.isOver || game.turnMoves.isNotEmpty() || lastTurn.isNotEmpty()

/** Where the board and the primary button sit, for the tutorial's spotlights (root pixels). */
@Stable
private class TableAnchors {
    var root by mutableStateOf(Rect.Zero)
    var board by mutableStateOf(Rect.Zero)
    var primary by mutableStateOf(Rect.Zero)
}

/** The side whose home board is at the bottom right: the player against the AI, White between two players. */
internal fun bottomSide(record: BackgammonRecord): BackgammonSide =
    if (record.setup.mode == BackgammonMode.AI) record.setup.humanSide else BackgammonSide.WHITE

@Composable
private fun BoardArea(
    state: BackgammonStore.State,
    record: BackgammonRecord,
    metrics: TableMetrics,
    geometry: BoardGeometry,
    colors: BackgammonColors,
    fresh: BackgammonVisualEvent?,
    reduced: Boolean,
    onIntent: (Intent) -> Unit,
    chromeVisible: Boolean,
    modifier: Modifier = Modifier,
) {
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
    val labels = EffectLabels(
        hit = stringResource(MR.strings.backgammon_popup_hit),
        win = stringResource(MR.strings.backgammon_popup_win),
        gammon = stringResource(MR.strings.backgammon_popup_gammon),
        backgammon = stringResource(MR.strings.backgammon_popup_backgammon),
    )
    BackgammonBoardEffects(
        event = fresh,
        geometry = geometry,
        labels = labels,
        colors = colors,
        reducedMotion = reduced,
        modifier = modifier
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
        if (chromeVisible) BackgammonBoardSemantics(model, geometry) { onIntent(Intent.Tap(it)) }
        MoveAnnouncer(game.turnMoves.lastOrNull() ?: record.lastTurn.lastOrNull(), geometry.bottom)
    }
}
