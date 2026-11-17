package ge.yet.game.chess.ui.screen.game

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
import ge.yet.game.chess.component.game.ChessComponent
import ge.yet.game.chess.component.game.ChessVisualEvent
import ge.yet.game.chess.component.game.store.ChessStore
import ge.yet.game.chess.component.game.store.ChessStore.Intent
import ge.yet.game.chess.domain.model.ChessMode
import ge.yet.game.chess.domain.model.ChessPosition
import ge.yet.game.chess.domain.rules.ChessColor
import ge.yet.game.chess.generated.resources.MR
import ge.yet.game.chess.generated.resources.chess_ai_name
import ge.yet.game.chess.generated.resources.chess_board_description
import ge.yet.game.chess.generated.resources.chess_hint
import ge.yet.game.chess.generated.resources.chess_new_game
import ge.yet.game.chess.generated.resources.chess_popup_check
import ge.yet.game.chess.generated.resources.chess_popup_checkmate
import ge.yet.game.chess.generated.resources.chess_popup_draw
import ge.yet.game.chess.generated.resources.chess_saved_game_unreadable
import ge.yet.game.chess.generated.resources.chess_to_move
import ge.yet.game.chess.generated.resources.chess_undo
import ge.yet.game.chess.generated.resources.chess_you
import ge.yet.game.chess.ui.board.BoardGeometry
import ge.yet.game.chess.ui.board.ChessBoard
import ge.yet.game.chess.ui.board.ChessBoardEffects
import ge.yet.game.chess.ui.board.ChessBoardModel
import ge.yet.game.chess.ui.board.ChessBoardSemantics
import ge.yet.game.chess.ui.board.EffectLabels
import ge.yet.game.chess.ui.board.MoveAnnouncer
import ge.yet.game.chess.ui.board.rememberChessBoardColors
import ge.yet.game.chess.ui.common.colorRes
import ge.yet.game.chess.ui.common.levelRes
import ge.yet.game.chess.ui.common.rememberChessChromeColors
import ge.yet.game.chess.ui.tutorial.ChessTutorialOverlay
import ge.yet.game.uikit.motion.rememberReducedMotion

internal object ChessScreenTags {
    const val Board = "chess_board"
    const val MoveStrip = "chess_move_strip"
}

@Composable
internal fun ChessScreen(component: ChessComponent, modifier: Modifier = Modifier) {
    val state by component.model.subscribeAsState()
    ChessScreen(state = state, onIntent = component::accept, modifier = modifier)
}

@Composable
internal fun ChessScreen(state: ChessStore.State, onIntent: (Intent) -> Unit, modifier: Modifier = Modifier) {
    val position = state.position
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        if (state.loading || position == null) {
            CircularProgressIndicator()
            return@Box
        }
        var movesOpen by remember { mutableStateOf(false) }
        val setup = position.setup
        // The player sits at the bottom: White, or Black when playing Black against the AI.
        val bottom = if (setup.mode == ChessMode.AI) setup.humanColor else ChessColor.WHITE
        val top = bottom.opposite
        ChessFitLayout(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp),
            top = {
                PlayerRowFor(state, position, top, Modifier.widthIn(max = 640.dp).semantics { traversalIndex = 1f })
            },
            board = { BoardArea(state, position, flipped = bottom == ChessColor.BLACK, onIntent = onIntent) },
            bottom = {
                Column(
                    modifier = Modifier
                        .widthIn(max = 640.dp)
                        .verticalScroll(rememberScrollState())
                        .semantics { traversalIndex = 3f },
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PlayerRowFor(state, position, bottom, Modifier.fillMaxWidth())
                    MoveStrip(
                        plies = position.plies,
                        note = if (state.corruptSave) stringResource(MR.strings.chess_saved_game_unreadable) else null,
                        onOpen = { movesOpen = true },
                        modifier = Modifier.testTag(ChessScreenTags.MoveStrip),
                    )
                    ActionRow(
                        undoLabel = stringResource(MR.strings.chess_undo),
                        hintLabel = stringResource(MR.strings.chess_hint),
                        newGameLabel = stringResource(MR.strings.chess_new_game),
                        undoEnabled = state.undoAvailable,
                        hintVisible = state.tutorial == null && setup.mode == ChessMode.AI && setup.level.offersHint,
                        hintEnabled = state.hintAvailable,
                        onUndo = { onIntent(Intent.Undo) },
                        onHint = { onIntent(Intent.Hint) },
                        onNewGame = { onIntent(Intent.OpenNewGame) },
                    )
                }
            },
        )
        if (movesOpen) {
            val largeType = LocalDensity.current.fontScale >= LARGE_TYPE_SCALE
            MoveListSheet(plies = position.plies, largeType = largeType, onDismiss = { movesOpen = false })
        }
        if (state.sheetOpen && state.tutorial == null) {
            NewGameSheet(
                draft = state.draft,
                canResign = setup.mode == ChessMode.AI && !position.isOver && position.plies.isNotEmpty(),
                onDraft = { onIntent(Intent.EditDraft(it)) },
                onStart = { onIntent(Intent.StartGame) },
                onResign = { onIntent(Intent.Resign) },
                onDismiss = { onIntent(Intent.DismissNewGame) },
            )
        }
    }
}

@Composable
private fun PlayerRowFor(state: ChessStore.State, position: ChessPosition, color: ChessColor, modifier: Modifier) {
    val setup = position.setup
    val name = when {
        setup.mode == ChessMode.AI && color == setup.humanColor -> stringResource(MR.strings.chess_you)
        setup.mode == ChessMode.AI -> stringResource(MR.strings.chess_ai_name, stringResource(levelRes(setup.level)))
        else -> stringResource(colorRes(color))
    }
    val toMove = !position.isOver && position.sideToMove == color
    val thinking = state.thinking?.takeIf { setup.aiColor == color }
    val captured = if (color == ChessColor.WHITE) position.capturedByWhite else position.capturedByBlack
    val lead = if (color == ChessColor.WHITE) position.materialBalance else -position.materialBalance
    PlayerRow(
        name = name,
        toMove = toMove,
        thinkingId = thinking?.id,
        thinkingMillis = thinking?.maxMillis ?: 0L,
        captured = captured,
        materialLead = lead,
        colors = rememberChessBoardColors(),
        modifier = modifier,
        gain = (state.event as? ChessVisualEvent.Moved)
            ?.takeIf { it.ply.color == color && it.materialGain > 0 }
            ?.let { it.id to it.materialGain },
    )
}

@Composable
private fun BoardArea(state: ChessStore.State, position: ChessPosition, flipped: Boolean, onIntent: (Intent) -> Unit) {
    val colors = rememberChessBoardColors()
    val reduced = rememberReducedMotion()
    val density = LocalDensity.current
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val side = with(density) { minOf(maxWidth, maxHeight).toPx() }
        val margin = with(density) { BoardGeometry.MARGIN_DP.dp.toPx() }
        val geometry = remember(side, margin, flipped) { BoardGeometry.fit(side, margin, flipped) }
        val sizeDp = with(density) { geometry.totalSize.toDp() }
        val model = ChessBoardModel(
            pieces = position.pieces,
            selected = state.selected ?: state.promotion?.from,
            targets = state.targets,
            lastPlies = position.plies.takeLast(2),
            checkedKing = position.checkedKing,
            hint = state.hint,
            event = state.event,
            playerColor = position.setup.takeIf { it.mode == ChessMode.AI }?.humanColor,
        )
        val toMove = stringResource(MR.strings.chess_to_move, stringResource(colorRes(position.sideToMove)))
        val description = stringResource(MR.strings.chess_board_description, toMove)
        val labels = EffectLabels(
            check = stringResource(MR.strings.chess_popup_check),
            checkmate = stringResource(MR.strings.chess_popup_checkmate),
            draw = stringResource(MR.strings.chess_popup_draw),
        )
        Box(
            Modifier
                .align(Alignment.Center)
                .size(sizeDp)
                .semantics {
                    contentDescription = description
                    traversalIndex = 2f
                }
                .testTag(ChessScreenTags.Board),
        ) {
            ChessBoardEffects(event = state.event, geometry = geometry, labels = labels, chrome = rememberChessChromeColors(), reducedMotion = reduced) {
                ChessBoard(
                    model = model,
                    geometry = geometry,
                    colors = colors,
                    reducedMotion = reduced,
                    canDrag = { square ->
                        val piece = position.pieces[square]
                        piece != null && position.humanToMove && piece.color == position.sideToMove &&
                            state.thinking == null && state.promotion == null
                    },
                    onTap = { onIntent(Intent.TapSquare(it)) },
                    onDrop = { from, to -> onIntent(Intent.Drop(from, to)) },
                    modifier = Modifier.fillMaxSize(),
                )
                ChessBoardSemantics(model, geometry) { onIntent(Intent.TapSquare(it)) }
            }
            state.promotion?.let { pending ->
                PromotionPicker(
                    to = pending.to,
                    color = position.sideToMove,
                    geometry = geometry,
                    colors = colors,
                    onPick = { onIntent(Intent.Promote(it)) },
                )
            }
            state.tutorial?.let { step ->
                ChessTutorialOverlay(step = step, state = state, geometry = geometry, onSkip = { onIntent(Intent.SkipTutorial) })
            }
            MoveAnnouncer(position.lastPly)
        }
    }
}

private const val LARGE_TYPE_SCALE = 1.5f
