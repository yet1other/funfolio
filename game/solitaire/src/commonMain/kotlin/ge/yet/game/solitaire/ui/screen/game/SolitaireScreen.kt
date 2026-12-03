package ge.yet.game.solitaire.ui.screen.game

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import dev.icerock.moko.resources.compose.pluralStringResource
import dev.icerock.moko.resources.compose.stringResource
import ge.yet.game.solitaire.component.game.SolitaireComponent
import ge.yet.game.solitaire.component.game.SolitaireVisualEvent
import ge.yet.game.solitaire.component.game.store.SolitaireStore
import ge.yet.game.solitaire.component.game.store.SolitaireStore.Intent
import ge.yet.game.solitaire.domain.model.CardSource
import ge.yet.game.solitaire.domain.model.CardTarget
import ge.yet.game.solitaire.domain.model.Move
import ge.yet.game.solitaire.domain.model.SolitaireState
import ge.yet.game.solitaire.generated.resources.MR
import ge.yet.game.solitaire.generated.resources.solitaire_moved_column
import ge.yet.game.solitaire.generated.resources.solitaire_moved_foundation
import ge.yet.game.solitaire.generated.resources.solitaire_moves
import ge.yet.game.solitaire.generated.resources.solitaire_no_move
import ge.yet.game.solitaire.generated.resources.solitaire_no_sure_win
import ge.yet.game.solitaire.generated.resources.solitaire_score_line
import ge.yet.game.solitaire.generated.resources.solitaire_waste
import ge.yet.game.solitaire.ui.common.cardName
import ge.yet.game.solitaire.ui.common.scoreText
import ge.yet.game.solitaire.ui.table.MoveAnnouncer
import ge.yet.game.solitaire.ui.table.SolitaireColors
import ge.yet.game.solitaire.ui.table.SolitaireEffects
import ge.yet.game.solitaire.ui.table.SolitaireTable
import ge.yet.game.solitaire.ui.table.SolitaireTableSemantics
import ge.yet.game.solitaire.ui.table.TableActions
import ge.yet.game.solitaire.ui.table.TableGeometry
import ge.yet.game.solitaire.ui.table.TableLayout
import ge.yet.game.solitaire.ui.table.TableModel
import ge.yet.game.solitaire.ui.table.TableMotion
import ge.yet.game.solitaire.ui.table.rememberFreshEvents
import ge.yet.game.solitaire.ui.table.rememberSolitaireColors
import ge.yet.game.solitaire.ui.tutorial.SolitaireTutorialOverlay
import ge.yet.game.uikit.coordinates.windowToViewport
import ge.yet.game.uikit.game.popup.PopupTier
import ge.yet.game.uikit.motion.rememberReducedMotion
import kotlin.math.PI
import kotlin.math.sin

@Composable
internal fun SolitaireScreen(component: SolitaireComponent, modifier: Modifier = Modifier, chromeVisible: Boolean = true) {
    val state by component.model.subscribeAsState()
    SolitaireScreen(
        state = state,
        // Under the result panel the table still reports what it played, and nothing else.
        onIntent = { intent -> if (chromeVisible || intent is Intent.EventPlayed) component.accept(intent) },
        modifier = modifier,
        chromeVisible = chromeVisible,
    )
}

/**
 * The playing screen: one full-screen table with the action row pinned to its bottom, or a
 * 200 dp side panel in landscape (the fit rule). [chromeVisible] false keeps the table in place
 * and fades the actions, for the table under the result panel.
 */
@Composable
internal fun SolitaireScreen(
    state: SolitaireStore.State,
    onIntent: (Intent) -> Unit,
    modifier: Modifier = Modifier,
    chromeVisible: Boolean = true,
) {
    val game = state.table
    if (state.loading || game == null) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    val colors = rememberSolitaireColors()
    val fresh = rememberFreshEvents(state)
    LaunchedEffect(fresh) { fresh.lastOrNull()?.let { onIntent(Intent.EventPlayed(it.id)) } }

    val chromeAlpha by animateFloatAsState(if (chromeVisible) 1f else 0f, label = "solitaireChrome")
    val chrome = Modifier
        .graphicsLayer { alpha = chromeAlpha }
        .then(if (chromeVisible) Modifier else Modifier.clearAndSetSemantics { })
    val line = scoreLine(state, game)
    val actions = ActionsModel(
        canUndo = state.canUndo && chromeVisible,
        canHint = state.canHint && chromeVisible,
        hintSearching = state.hintSearching,
        fourColour = state.fourColour,
    )
    var viewportInWindow by remember { mutableStateOf(Offset.Zero) }
    var tableInWindow by remember { mutableStateOf(Offset.Zero) }
    var layout by remember { mutableStateOf<TableLayout?>(null) }

    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .background(colors.page)
            .onGloballyPositioned { viewportInWindow = it.positionInWindow() },
    ) {
        val landscape = maxWidth > maxHeight
        val table = @Composable { tableModifier: Modifier ->
            TableArea(
                state, game, fresh, colors, landscape, chromeVisible, onIntent,
                onLayout = { layout = it },
                modifier = tableModifier.onGloballyPositioned { tableInWindow = it.positionInWindow() },
            )
        }
        if (landscape) {
            // On a wide window the table shrinks; the panel never does.
            Row(Modifier.fillMaxSize()) {
                table(Modifier.weight(1f).fillMaxHeight())
                SidePanel(line, actions, colors, onIntent, chrome.width(PANEL_DP.dp))
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                table(Modifier.weight(1f).fillMaxWidth())
                ActionRow(line, actions, colors, onIntent, chrome)
            }
        }
        if (chromeVisible) MoveAnnouncer(announcement(state, game))
        val lesson = state.lesson
        val placed = layout
        if (lesson != null && placed != null && placed.game === lesson.table && !state.sheetOpen && chromeVisible) {
            SolitaireTutorialOverlay(
                step = lesson.step,
                layout = placed,
                tableInViewport = windowToViewport(tableInWindow, viewportInWindow),
                onSkip = { onIntent(Intent.CompleteTutorial) },
            )
        }
    }

    if (state.sheetOpen && chromeVisible) NewDealSheet(state, colors, onIntent)
    state.dialog?.let { if (chromeVisible) UnfinishedDealDialog(it, onIntent) }
}

/** The table for the size its neighbours leave it, with its effects. The win's punch shakes this layer only. */
@Composable
private fun TableArea(
    state: SolitaireStore.State,
    game: SolitaireState,
    fresh: List<SolitaireVisualEvent>,
    colors: SolitaireColors,
    landscape: Boolean,
    chromeVisible: Boolean,
    onIntent: (Intent) -> Unit,
    onLayout: (TableLayout) -> Unit,
    modifier: Modifier,
) {
    val reduced = rememberReducedMotion()
    val motion = remember { TableMotion() }
    val punch = remember { Animatable(1f) }
    BoxWithConstraints(
        modifier
            .graphicsLayer {
                val t = punch.value
                if (t < 1f) translationX = sin(t * 3f * PI.toFloat()) * PopupTier.XL.punch.toPx() * (1f - t)
            }
            .testTag(SolitaireScreenTags.Table),
    ) {
        val geometry = remember(maxWidth, maxHeight, landscape) { TableGeometry(maxWidth.value, maxHeight.value, landscape) }
        val layout = remember(game, geometry) { TableLayout.of(game, geometry) }
        val settling = state.finishing || game.isWon
        val model = TableModel(
            layout = layout,
            selected = state.selected,
            targets = state.targets,
            hint = state.hint?.move,
            fourColour = state.fourColour,
            lastMoved = if (settling) emptySet() else remember(game) { TableLayout.lastMoved(game) },
            interactive = state.interactive && chromeVisible,
        )
        // Before this frame is drawn: cards that moved start where they were.
        SideEffect {
            motion.sync(layout, fresh, reduced)
            onLayout(layout)
        }
        LaunchedEffect(fresh, reduced) { if (fresh.isNotEmpty()) motion.play(fresh, reduced) }
        motion.RunClock()
        val actions = remember(onIntent) { StoreActions(onIntent) }
        SolitaireTable(model, motion, colors, actions, Modifier.fillMaxSize())
        if (chromeVisible) SolitaireTableSemantics(model, actions)
        SolitaireEffects(fresh, layout, colors, reduced, punch)
    }
}

private class StoreActions(private val accept: (Intent) -> Unit) : TableActions {
    override fun onStock() = accept(Intent.StockTap)
    override fun onTap(source: CardSource) = accept(Intent.Tap(source))
    override fun onSelect(source: CardSource) = accept(Intent.Select(source))
    override fun onTarget(target: CardTarget) = accept(Intent.MoveTo(target))
    override fun onDrop(source: CardSource, target: CardTarget) = accept(Intent.Drop(source, target))
    override fun onElsewhere() = accept(Intent.ClearSelection)
}

/** "1 240 · 34 moves", or "No move for 4 of diamonds", or the hint's note. */
@Composable
private fun scoreLine(state: SolitaireStore.State, game: SolitaireState): ScoreLine {
    val refused = (state.events.lastOrNull() as? SolitaireVisualEvent.Refused)?.card
    return when {
        state.hint?.noSureWin == true -> ScoreLine(stringResource(MR.strings.solitaire_no_sure_win))
        refused != null && state.selected == null && state.hint == null -> ScoreLine(stringResource(MR.strings.solitaire_no_move, cardName(refused)), refused = true)
        else -> ScoreLine(
            stringResource(
                MR.strings.solitaire_score_line,
                scoreText(game.score.toLong()),
                pluralStringResource(MR.plurals.solitaire_moves, game.moveCount, game.moveCount),
            ),
        )
    }
}

/** The last action in words for screen readers. */
@Composable
private fun announcement(state: SolitaireStore.State, game: SolitaireState): String? {
    (state.events.lastOrNull() as? SolitaireVisualEvent.Refused)?.card?.let { return stringResource(MR.strings.solitaire_no_move, cardName(it)) }
    if (state.hint?.noSureWin == true) return stringResource(MR.strings.solitaire_no_sure_win)
    // A refusal that ended leaves no event: the move before it is not news.
    val played = game.history.lastOrNull()?.takeIf { state.events.isNotEmpty() } ?: return null
    val card = played.card
    return when (val move = played.move) {
        Move.Draw -> game.waste.lastOrNull()?.let { stringResource(MR.strings.solitaire_waste, cardName(it)) }
        Move.Recycle -> null
        Move.WasteToFoundation, is Move.ColumnToFoundation -> card?.let { stringResource(MR.strings.solitaire_moved_foundation, cardName(it)) }
        is Move.WasteToColumn -> card?.let { stringResource(MR.strings.solitaire_moved_column, cardName(it), move.column + 1) }
        is Move.ColumnToColumn -> card?.let { stringResource(MR.strings.solitaire_moved_column, cardName(it), move.to + 1) }
        is Move.FoundationToColumn -> card?.let { stringResource(MR.strings.solitaire_moved_column, cardName(it), move.column + 1) }
    }
}
