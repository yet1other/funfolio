package ge.yet.game.chess.ui.screen.game

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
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
import ge.yet.game.chess.generated.resources.chess_board_description
import ge.yet.game.chess.generated.resources.chess_flip
import ge.yet.game.chess.generated.resources.chess_hint
import ge.yet.game.chess.generated.resources.chess_more
import ge.yet.game.chess.generated.resources.chess_new_game
import ge.yet.game.chess.generated.resources.chess_popup_check
import ge.yet.game.chess.generated.resources.chess_popup_checkmate
import ge.yet.game.chess.generated.resources.chess_popup_draw
import ge.yet.game.chess.generated.resources.chess_resign
import ge.yet.game.chess.generated.resources.chess_saved_game_unreadable
import ge.yet.game.chess.generated.resources.chess_tab_thinking
import ge.yet.game.chess.generated.resources.chess_tab_to_move
import ge.yet.game.chess.generated.resources.chess_tab_you
import ge.yet.game.chess.generated.resources.chess_to_move
import ge.yet.game.chess.generated.resources.chess_undo
import ge.yet.game.chess.ui.board.BoardGeometry
import ge.yet.game.chess.ui.board.ChessBoard
import ge.yet.game.chess.ui.board.ChessBoardEffects
import ge.yet.game.chess.ui.board.ChessBoardModel
import ge.yet.game.chess.ui.board.ChessBoardSemantics
import ge.yet.game.chess.ui.board.EffectLabels
import ge.yet.game.chess.ui.board.MoveAnnouncer
import ge.yet.game.chess.ui.board.rememberChessBoardColors
import ge.yet.game.chess.ui.common.ChessChromeColors
import ge.yet.game.chess.ui.common.colorRes
import ge.yet.game.chess.ui.common.rememberChessChromeColors
import ge.yet.game.chess.ui.tutorial.ChessTutorialOverlay
import ge.yet.game.uikit.components.icon.Undo
import ge.yet.game.uikit.motion.rememberReducedMotion

internal object ChessScreenTags {
    const val Board = "chess_board"
    const val MoveStrip = "chess_move_strip"
}

@Composable
internal fun ChessScreen(
    component: ChessComponent,
    modifier: Modifier = Modifier,
    chromeVisible: Boolean = true,
    interactive: Boolean = true,
) {
    val state by component.model.subscribeAsState()
    ChessScreen(
        state = state,
        onIntent = if (interactive) component::accept else { _ -> },
        modifier = modifier,
        chromeVisible = chromeVisible,
    )
}

/**
 * The playing screen. [chromeVisible] false keeps the board where it is and
 * fades the rows, strip and actions out, for the final board under the result
 * panel.
 */
@Composable
internal fun ChessScreen(
    state: ChessStore.State,
    onIntent: (Intent) -> Unit,
    modifier: Modifier = Modifier,
    chromeVisible: Boolean = true,
) {
    val position = state.position
    if (state.loading || position == null) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    var movesOpen by remember { mutableStateOf(false) }
    // Two players only: the board view can be turned so Black sits at the bottom. Nothing else rotates.
    var flipped by rememberSaveable { mutableStateOf(false) }
    val setup = position.setup
    val bottom = when {
        setup.mode == ChessMode.AI -> setup.humanColor
        flipped -> ChessColor.BLACK
        else -> ChessColor.WHITE
    }
    val top = bottom.opposite
    val chrome = rememberChessChromeColors()
    val chromeAlpha by animateFloatAsState(if (chromeVisible) 1f else 0f, label = "chessChrome")
    val chromeModifier = Modifier
        .graphicsLayer { alpha = chromeAlpha }
        .then(if (chromeVisible) Modifier else Modifier.clearAndSetSemantics { })
    val note = if (state.corruptSave) stringResource(MR.strings.chess_saved_game_unreadable) else null
    val board = @Composable {
        BoardArea(state, position, flipped = bottom == ChessColor.BLACK, onIntent = onIntent)
    }
    val actions = @Composable { padding: PaddingValues ->
        ChessActions(state, position, chrome, onIntent, onFlip = { flipped = !flipped }, contentPadding = padding)
    }
    BoxWithConstraints(modifier.fillMaxSize()) {
        if (maxHeight >= maxWidth) {
            ChessPortraitLayout(
                modifier = Modifier.fillMaxSize(),
                top = {
                    PlayerRowFor(state, position, top, chrome, chromeModifier.semantics { traversalIndex = 1f })
                },
                board = board,
                bottom = {
                    Column(chromeModifier.verticalScroll(rememberScrollState()).semantics { traversalIndex = 3f }) {
                        PlayerRowFor(state, position, bottom, chrome, Modifier)
                        MoveStrip(
                            plies = position.plies,
                            note = note,
                            chrome = chrome,
                            onOpen = { movesOpen = true },
                            modifier = Modifier.padding(horizontal = 12.dp).testTag(ChessScreenTags.MoveStrip),
                        )
                        actions(ActionRowPadding)
                    }
                },
            )
        } else {
            ChessLandscapeLayout(
                modifier = Modifier.fillMaxSize(),
                board = board,
                panel = {
                    Column(
                        modifier = chromeModifier.semantics { traversalIndex = 3f },
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PlayerRowFor(state, position, top, chrome, Modifier, PaddingValues(0.dp))
                        PlayerRowFor(state, position, bottom, chrome, Modifier, PaddingValues(0.dp))
                        if (note != null) {
                            Text(
                                text = note,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                            )
                        }
                        MoveListBox(
                            plies = position.plies,
                            chrome = chrome,
                            onOpen = { movesOpen = true },
                            modifier = Modifier.weight(1f).testTag(ChessScreenTags.MoveStrip),
                        )
                        actions(PaddingValues(0.dp))
                    }
                },
            )
        }
    }
    if (movesOpen) {
        val largeType = LocalDensity.current.fontScale >= LARGE_TYPE_SCALE
        MoveListSheet(plies = position.plies, largeType = largeType, onDismiss = { movesOpen = false })
    }
    if (state.sheetOpen && state.tutorial == null) {
        NewGameSheet(
            draft = state.draft,
            onDraft = { onIntent(Intent.EditDraft(it)) },
            onStart = { onIntent(Intent.StartGame) },
            onDismiss = { onIntent(Intent.DismissNewGame) },
        )
    }
}

/**
 * Chess vs AI: Undo, Hint (levels 1–3) and the ⋯ overflow with New game and
 * Resign. Two players: Undo and Flip, with New game in the overflow so a game
 * can still be left mid-way. New game is never a primary button during play.
 */
@Composable
private fun ChessActions(
    state: ChessStore.State,
    position: ChessPosition,
    chrome: ChessChromeColors,
    onIntent: (Intent) -> Unit,
    onFlip: () -> Unit,
    contentPadding: PaddingValues,
) {
    val setup = position.setup
    val newGame = OverflowItem(stringResource(MR.strings.chess_new_game)) { onIntent(Intent.OpenNewGame) }
    ActionRow(contentPadding = contentPadding) {
        ChessActionButton(
            label = stringResource(MR.strings.chess_undo),
            icon = Undo,
            enabled = state.undoAvailable,
            onClick = { onIntent(Intent.Undo) },
            chrome = chrome,
            modifier = Modifier.weight(1f),
        )
        if (setup.mode == ChessMode.AI) {
            if (state.tutorial == null && setup.level.offersHint) {
                ChessActionButton(
                    label = stringResource(MR.strings.chess_hint),
                    enabled = state.hintAvailable,
                    onClick = { onIntent(Intent.Hint) },
                    chrome = chrome,
                    modifier = Modifier.weight(1f),
                )
            }
            val canResign = !position.isOver && position.plies.isNotEmpty() && state.tutorial == null
            val resign = OverflowItem(stringResource(MR.strings.chess_resign)) { onIntent(Intent.Resign) }
            OverflowActionButton(stringResource(MR.strings.chess_more), listOfNotNull(newGame, resign.takeIf { canResign }), chrome)
        } else {
            ChessActionButton(
                label = stringResource(MR.strings.chess_flip),
                onClick = onFlip,
                chrome = chrome,
                modifier = Modifier.weight(1f),
            )
            OverflowActionButton(stringResource(MR.strings.chess_more), listOf(newGame), chrome)
        }
    }
}

/**
 * One side's row. Vs AI: "You · White" for the player, the colour for the
 * computer ("Black · Thinking" while it searches). Two players: the colour,
 * "· to move" on the side to move.
 */
@Composable
private fun PlayerRowFor(
    state: ChessStore.State,
    position: ChessPosition,
    color: ChessColor,
    chrome: ChessChromeColors,
    modifier: Modifier,
    contentPadding: PaddingValues = PlayerRowPadding,
) {
    val setup = position.setup
    val colorName = stringResource(colorRes(color))
    val toMove = !position.isOver && position.sideToMove == color
    val thinking = state.thinking?.takeIf { setup.aiColor == color }
    val label = when {
        setup.mode == ChessMode.AI && color == setup.humanColor -> stringResource(MR.strings.chess_tab_you, colorName)
        thinking != null -> stringResource(MR.strings.chess_tab_thinking, colorName)
        setup.mode == ChessMode.TWO_PLAYERS && toMove -> stringResource(MR.strings.chess_tab_to_move, colorName)
        else -> colorName
    }
    val inCheck = position.checkedKing?.let { position.pieces[it]?.color == color } == true
    val captured = if (color == ChessColor.WHITE) position.capturedByWhite else position.capturedByBlack
    val lead = if (color == ChessColor.WHITE) position.materialBalance else -position.materialBalance
    PlayerRow(
        label = label,
        active = toMove,
        inCheck = inCheck,
        thinkingId = thinking?.id,
        thinkingMillis = thinking?.maxMillis ?: 0L,
        captured = captured,
        materialLead = lead,
        owner = colorName,
        boardColors = rememberChessBoardColors(),
        chrome = chrome,
        modifier = modifier,
        contentPadding = contentPadding,
        gain = (state.event as? ChessVisualEvent.Moved)
            ?.takeIf { it.ply.color == color && it.materialGain > 0 }
            ?.let { it.id to it.materialGain },
    )
}

@Composable
private fun BoardArea(state: ChessStore.State, position: ChessPosition, flipped: Boolean, onIntent: (Intent) -> Unit) {
    val colors = rememberChessBoardColors()
    val chrome = rememberChessChromeColors()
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
                .align(Alignment.TopCenter)
                .size(sizeDp)
                .semantics {
                    contentDescription = description
                    traversalIndex = 2f
                }
                .testTag(ChessScreenTags.Board),
        ) {
            ChessBoardEffects(event = state.event, geometry = geometry, labels = labels, chrome = chrome, reducedMotion = reduced) {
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
