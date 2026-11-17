package ge.yet.game.checkers.ui.screen.game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.unit.dp
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import dev.icerock.moko.resources.compose.stringResource
import ge.yet.game.checkers.component.game.CheckersComponent
import ge.yet.game.checkers.component.game.CheckersVisualEvent
import ge.yet.game.checkers.component.game.store.CheckersStore
import ge.yet.game.checkers.component.game.store.CheckersStore.Intent
import ge.yet.game.checkers.domain.model.CheckersMode
import ge.yet.game.checkers.domain.model.CheckersPosition
import ge.yet.game.checkers.domain.rules.CheckersColor
import ge.yet.game.checkers.generated.resources.MR
import ge.yet.game.checkers.generated.resources.checkers_ai_name
import ge.yet.game.checkers.generated.resources.checkers_board_description
import ge.yet.game.checkers.generated.resources.checkers_hint
import ge.yet.game.checkers.generated.resources.checkers_new_game
import ge.yet.game.checkers.generated.resources.checkers_popup_draw
import ge.yet.game.checkers.generated.resources.checkers_popup_king
import ge.yet.game.checkers.generated.resources.checkers_popup_multi
import ge.yet.game.checkers.generated.resources.checkers_popup_win
import ge.yet.game.checkers.generated.resources.checkers_saved_game_unreadable
import ge.yet.game.checkers.generated.resources.checkers_to_move
import ge.yet.game.checkers.generated.resources.checkers_undo
import ge.yet.game.checkers.generated.resources.checkers_you
import ge.yet.game.checkers.ui.board.BoardGeometry
import ge.yet.game.checkers.ui.board.CheckersAnnouncer
import ge.yet.game.checkers.ui.board.CheckersBoard
import ge.yet.game.checkers.ui.board.CheckersBoardEffects
import ge.yet.game.checkers.ui.board.CheckersBoardModel
import ge.yet.game.checkers.ui.board.CheckersBoardSemantics
import ge.yet.game.checkers.ui.board.EffectLabels
import ge.yet.game.checkers.ui.board.rememberCheckersBoardColors
import ge.yet.game.checkers.ui.common.colorRes
import ge.yet.game.checkers.ui.common.levelRes
import ge.yet.game.checkers.ui.common.rememberCheckersChromeColors
import ge.yet.game.checkers.ui.tutorial.CheckersTutorialOverlay
import ge.yet.game.uikit.motion.rememberReducedMotion

internal object CheckersScreenTags {
    const val Board = "checkers_board"
    const val MoveStrip = "checkers_move_strip"
}

@Composable
internal fun CheckersScreen(component: CheckersComponent, modifier: Modifier = Modifier) {
    val state by component.model.subscribeAsState()
    CheckersScreen(state = state, onIntent = component::accept, modifier = modifier)
}

@Composable
internal fun CheckersScreen(state: CheckersStore.State, onIntent: (Intent) -> Unit, modifier: Modifier = Modifier) {
    val position = state.position
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        if (state.loading || position == null) {
            CircularProgressIndicator()
            return@Box
        }
        var movesOpen by remember { mutableStateOf(false) }
        val setup = position.setup
        val bottom = if (setup.mode == CheckersMode.AI) setup.humanColor else CheckersColor.WHITE
        CheckersFitLayout(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp),
            top = { PlayerRowFor(state, position, bottom.opposite, Modifier.widthIn(max = 640.dp).semantics { traversalIndex = 1f }) },
            board = { BoardArea(state, position, flipped = bottom == CheckersColor.BLACK, onIntent = onIntent) },
            bottom = {
                Column(
                    modifier = Modifier.widthIn(max = 640.dp).verticalScroll(rememberScrollState()).semantics { traversalIndex = 3f },
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PlayerRowFor(state, position, bottom, Modifier.fillMaxWidth())
                    MoveStrip(
                        plies = position.plies,
                        note = if (state.corruptSave) stringResource(MR.strings.checkers_saved_game_unreadable) else null,
                        onOpen = { movesOpen = true },
                        modifier = Modifier.testTag(CheckersScreenTags.MoveStrip),
                    )
                    ActionRow(
                        undoLabel = stringResource(MR.strings.checkers_undo),
                        hintLabel = stringResource(MR.strings.checkers_hint),
                        newGameLabel = stringResource(MR.strings.checkers_new_game),
                        undoEnabled = state.undoAvailable,
                        hintVisible = state.tutorial == null && setup.mode == CheckersMode.AI && setup.level.offersHint,
                        hintEnabled = state.hintAvailable,
                        onUndo = { onIntent(Intent.Undo) },
                        onHint = { onIntent(Intent.Hint) },
                        onNewGame = { onIntent(Intent.OpenNewGame) },
                    )
                }
            },
        )
        if (movesOpen) {
            MoveListSheet(plies = position.plies, largeType = LocalDensity.current.fontScale >= 1.5f, onDismiss = { movesOpen = false })
        }
        if (state.sheetOpen && state.tutorial == null) {
            NewGameSheet(
                draft = state.draft,
                canResign = setup.mode == CheckersMode.AI && !position.isOver && position.plies.isNotEmpty(),
                onDraft = { onIntent(Intent.EditDraft(it)) },
                onStart = { onIntent(Intent.StartGame) },
                onResign = { onIntent(Intent.Resign) },
                onDismiss = { onIntent(Intent.DismissNewGame) },
            )
        }
    }
}

@Composable
private fun PlayerRowFor(state: CheckersStore.State, position: CheckersPosition, color: CheckersColor, modifier: Modifier) {
    val setup = position.setup
    val name = when {
        setup.mode == CheckersMode.AI && color == setup.humanColor -> stringResource(MR.strings.checkers_you)
        setup.mode == CheckersMode.AI -> stringResource(MR.strings.checkers_ai_name, stringResource(levelRes(setup.level)))
        else -> stringResource(colorRes(color))
    }
    val thinking = state.thinking?.takeIf { setup.aiColor == color }
    val captured = position.plies.filter { it.color == color }.flatMap { it.jumped }
    val lead = position.count(color) - position.count(color.opposite)
    val gain = (state.event as? CheckersVisualEvent.Moved)?.ply?.takeIf { it.color == color && it.jumped.isNotEmpty() }
    PlayerRow(
        name = name,
        toMove = !position.isOver && position.sideToMove == color,
        thinkingId = thinking?.id,
        thinkingMillis = thinking?.maxMillis ?: 0L,
        captured = captured,
        materialLead = lead,
        colors = rememberCheckersBoardColors(),
        modifier = modifier,
        gain = gain?.let { (state.event as CheckersVisualEvent.Moved).id to it.jumped.size },
    )
}

@Composable
private fun BoardArea(state: CheckersStore.State, position: CheckersPosition, flipped: Boolean, onIntent: (Intent) -> Unit) {
    val colors = rememberCheckersBoardColors()
    val reduced = rememberReducedMotion()
    val density = LocalDensity.current
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val side = with(density) { minOf(maxWidth, maxHeight).toPx() }
        val margin = with(density) { BoardGeometry.MARGIN_DP.dp.toPx() }
        val geometry = remember(side, margin, flipped) { BoardGeometry.fit(side, margin, flipped) }
        val sizeDp = with(density) { geometry.totalSize.toDp() }
        val model = CheckersBoardModel(
            pieces = position.pieces,
            selected = state.selected,
            steps = state.steps,
            path = state.path,
            landings = state.landings,
            mustCapture = if (position.humanToMove && state.thinking == null) position.mustCapture else emptySet(),
            lastPly = position.lastPly,
            hint = state.hint,
            event = state.event,
        )
        val description = stringResource(MR.strings.checkers_board_description, stringResource(MR.strings.checkers_to_move, stringResource(colorRes(position.sideToMove))))
        val multiTexts = (3..12).associateWith { stringResource(MR.strings.checkers_popup_multi, it) }
        val labels = EffectLabels(
            king = stringResource(MR.strings.checkers_popup_king),
            win = stringResource(MR.strings.checkers_popup_win),
            draw = stringResource(MR.strings.checkers_popup_draw),
            multi = { n -> multiTexts[n] ?: "×$n" },
        )
        Box(
            Modifier
                .align(Alignment.Center)
                .size(sizeDp)
                .semantics {
                    contentDescription = description
                    traversalIndex = 2f
                }
                .testTag(CheckersScreenTags.Board),
        ) {
            CheckersBoardEffects(event = state.event, geometry = geometry, labels = labels, chrome = rememberCheckersChromeColors(), reducedMotion = reduced) {
                CheckersBoard(
                    model = model,
                    geometry = geometry,
                    colors = colors,
                    reducedMotion = reduced,
                    canDrag = { square ->
                        val piece = position.pieces[square]
                        piece != null && position.humanToMove && piece.color == position.sideToMove && state.thinking == null
                    },
                    onTap = { onIntent(Intent.TapSquare(it)) },
                    onDrag = { from, through -> onIntent(Intent.Drag(from, through)) },
                    modifier = Modifier.fillMaxSize(),
                )
                CheckersBoardSemantics(model, geometry) { onIntent(Intent.TapSquare(it)) }
            }
            state.tutorial?.let { step ->
                CheckersTutorialOverlay(step = step, state = state, geometry = geometry, onSkip = { onIntent(Intent.SkipTutorial) })
            }
            CheckersAnnouncer(position.lastPly, state.path, state.landings)
        }
    }
}
