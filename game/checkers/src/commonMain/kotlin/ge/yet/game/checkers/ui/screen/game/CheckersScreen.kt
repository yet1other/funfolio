package ge.yet.game.checkers.ui.screen.game

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.unit.dp
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import dev.icerock.moko.resources.compose.pluralStringResource
import dev.icerock.moko.resources.compose.stringResource
import ge.yet.game.checkers.component.game.CheckersComponent
import ge.yet.game.checkers.component.game.CheckersVisualEvent
import ge.yet.game.checkers.component.game.store.CheckersStore
import ge.yet.game.checkers.component.game.store.CheckersStore.Intent
import ge.yet.game.checkers.domain.model.CheckersMode
import ge.yet.game.checkers.domain.model.CheckersPosition
import ge.yet.game.checkers.domain.rules.CheckersColor
import ge.yet.game.checkers.domain.rules.CheckersSquare
import ge.yet.game.checkers.generated.resources.MR
import ge.yet.game.checkers.generated.resources.checkers_board_description
import ge.yet.game.checkers.generated.resources.checkers_clear_path
import ge.yet.game.checkers.generated.resources.checkers_count_description
import ge.yet.game.checkers.generated.resources.checkers_hint
import ge.yet.game.checkers.generated.resources.checkers_more
import ge.yet.game.checkers.generated.resources.checkers_new_game
import ge.yet.game.checkers.generated.resources.checkers_note_blocked_piece
import ge.yet.game.checkers.generated.resources.checkers_note_blocked_step
import ge.yet.game.checkers.generated.resources.checkers_note_first_landing
import ge.yet.game.checkers.generated.resources.checkers_note_king
import ge.yet.game.checkers.generated.resources.checkers_note_landing
import ge.yet.game.checkers.generated.resources.checkers_note_must_capture
import ge.yet.game.checkers.generated.resources.checkers_pieces_left
import ge.yet.game.checkers.generated.resources.checkers_popup_draw
import ge.yet.game.checkers.generated.resources.checkers_popup_king
import ge.yet.game.checkers.generated.resources.checkers_popup_multi
import ge.yet.game.checkers.generated.resources.checkers_popup_win
import ge.yet.game.checkers.generated.resources.checkers_resign
import ge.yet.game.checkers.generated.resources.checkers_saved_game_unreadable
import ge.yet.game.checkers.generated.resources.checkers_tab_capture
import ge.yet.game.checkers.generated.resources.checkers_tab_must_capture
import ge.yet.game.checkers.generated.resources.checkers_tab_thinking
import ge.yet.game.checkers.generated.resources.checkers_tab_to_move
import ge.yet.game.checkers.generated.resources.checkers_tab_you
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
import ge.yet.game.checkers.ui.common.CheckersChromeColors
import ge.yet.game.checkers.ui.common.colorRes
import ge.yet.game.checkers.ui.common.rememberCheckersChromeColors
import ge.yet.game.checkers.ui.screen.game.sheet.MoveListSheet
import ge.yet.game.checkers.ui.screen.game.sheet.NewGameSheet
import ge.yet.game.checkers.ui.tutorial.CheckersTutorialOverlay
import ge.yet.game.uikit.components.icon.Undo
import ge.yet.game.uikit.motion.rememberReducedMotion

internal object CheckersScreenTags {
    const val Board = "checkers_board"
    const val MoveStrip = "checkers_move_strip"
    const val Note = "checkers_note"
}

@Composable
internal fun CheckersScreen(
    component: CheckersComponent,
    modifier: Modifier = Modifier,
    chromeVisible: Boolean = true,
    interactive: Boolean = true,
) {
    val state by component.model.subscribeAsState()
    CheckersScreen(
        state = state,
        onIntent = if (interactive) component::accept else { _ -> },
        modifier = modifier,
        chromeVisible = chromeVisible,
    )
}

/**
 * The playing screen (canvas Checkers phones). [chromeVisible] false keeps the
 * board where it is and fades the rows, note, strip and actions out, for the
 * final board under the result panel.
 */
@Composable
internal fun CheckersScreen(
    state: CheckersStore.State,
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
    val setup = position.setup
    val bottom = if (setup.mode == CheckersMode.AI) setup.humanColor else CheckersColor.WHITE
    val top = bottom.opposite
    val chrome = rememberCheckersChromeColors()
    val chromeAlpha by animateFloatAsState(if (chromeVisible) 1f else 0f, label = "checkersChrome")
    val chromeModifier = Modifier
        .graphicsLayer { alpha = chromeAlpha }
        .then(if (chromeVisible) Modifier else Modifier.clearAndSetSemantics { })
    val corrupt = if (state.corruptSave) stringResource(MR.strings.checkers_saved_game_unreadable) else null
    val note = noteFor(state, position)
    val board = @Composable {
        BoardArea(state, position, flipped = bottom == CheckersColor.BLACK, onIntent = onIntent)
    }
    val actions = @Composable { padding: PaddingValues ->
        CheckersActions(state, position, chrome, onIntent, contentPadding = padding)
    }
    BoxWithConstraints(modifier.fillMaxSize()) {
        if (maxHeight >= maxWidth) {
            CheckersPortraitLayout(
                modifier = Modifier.fillMaxSize(),
                top = { PlayerRowFor(state, position, top, chrome, chromeModifier.semantics { traversalIndex = 1f }) },
                board = board,
                bottom = {
                    Column(chromeModifier.verticalScroll(rememberScrollState()).semantics { traversalIndex = 3f }) {
                        PlayerRowFor(state, position, bottom, chrome, Modifier)
                        if (note != null) {
                            NoteLine(note, chrome, Modifier.padding(horizontal = 14.dp, vertical = 6.dp).testTag(CheckersScreenTags.Note))
                        }
                        MoveStrip(
                            plies = position.plies,
                            note = corrupt,
                            chrome = chrome,
                            onOpen = { movesOpen = true },
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp).testTag(CheckersScreenTags.MoveStrip),
                        )
                    }
                },
                // Canvas: the action row sits at the bottom, 6 dp above and 12 dp below.
                footer = { Box(chromeModifier.semantics { traversalIndex = 4f }) { actions(PaddingValues(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 18.dp)) } },
            )
        } else {
            CheckersLandscapeLayout(
                modifier = Modifier.fillMaxSize(),
                board = board,
                panel = {
                    Column(
                        modifier = chromeModifier.semantics { traversalIndex = 3f },
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PlayerRowFor(state, position, top, chrome, Modifier, PaddingValues(0.dp))
                        PlayerRowFor(state, position, bottom, chrome, Modifier, PaddingValues(0.dp))
                        if (note != null) NoteLine(note, chrome, Modifier.testTag(CheckersScreenTags.Note))
                        if (corrupt != null) {
                            Text(
                                text = corrupt,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                            )
                        }
                        MoveListBox(
                            plies = position.plies,
                            chrome = chrome,
                            onOpen = { movesOpen = true },
                            modifier = Modifier.weight(1f).testTag(CheckersScreenTags.MoveStrip),
                        )
                        actions(PaddingValues(0.dp))
                    }
                },
            )
        }
    }
    if (movesOpen) {
        MoveListSheet(plies = position.plies, onDismiss = { movesOpen = false })
    }
    // Never under the result panel: there input is off, so a modal sheet could not be closed.
    if (state.sheetOpen && state.tutorial == null && chromeVisible) {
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

/**
 * Undo plus one context action: Clear path while a capture path is being
 * built, Hint at levels 1–3, otherwise New game. When the context action is
 * not New game, a ⋯ overflow keeps New game (and Resign vs the AI) reachable.
 */
@Composable
private fun CheckersActions(
    state: CheckersStore.State,
    position: CheckersPosition,
    chrome: CheckersChromeColors,
    onIntent: (Intent) -> Unit,
    contentPadding: PaddingValues,
) {
    val setup = position.setup
    val building = state.path.size > 1
    val hint = !building && state.tutorial == null && setup.mode == CheckersMode.AI && setup.level.offersHint
    ActionRow(contentPadding = contentPadding) {
        CheckersActionButton(
            label = stringResource(MR.strings.checkers_undo),
            icon = Undo,
            enabled = state.undoAvailable,
            onClick = { onIntent(Intent.Undo) },
            chrome = chrome,
            modifier = Modifier.weight(1f),
        )
        when {
            // Tapping the path's origin again drops its landings and keeps the disc selected.
            building -> CheckersActionButton(
                label = stringResource(MR.strings.checkers_clear_path),
                onClick = { onIntent(Intent.TapSquare(state.path.first())) },
                chrome = chrome,
                modifier = Modifier.weight(1f),
            )
            hint -> CheckersActionButton(
                label = stringResource(MR.strings.checkers_hint),
                enabled = state.hintAvailable,
                onClick = { onIntent(Intent.Hint) },
                chrome = chrome,
                modifier = Modifier.weight(1f),
            )
            else -> CheckersActionButton(
                label = stringResource(MR.strings.checkers_new_game),
                onClick = { onIntent(Intent.OpenNewGame) },
                chrome = chrome,
                modifier = Modifier.weight(1f),
            )
        }
        if (building || hint) {
            val canResign = setup.mode == CheckersMode.AI && !position.isOver && position.plies.isNotEmpty() && state.tutorial == null
            val items = listOfNotNull(
                OverflowItem(stringResource(MR.strings.checkers_new_game)) { onIntent(Intent.OpenNewGame) },
                OverflowItem(stringResource(MR.strings.checkers_resign)) { onIntent(Intent.Resign) }.takeIf { canResign },
            )
            OverflowActionButton(stringResource(MR.strings.checkers_more), items, chrome)
        }
    }
}

/**
 * The canvas note under your row: where a capture path stands, why a step
 * was refused, that a capture is due, or that a disc was crowned.
 */
@Composable
private fun noteFor(state: CheckersStore.State, position: CheckersPosition): String? {
    if (position.isOver || state.tutorial != null) return null
    val setup = position.setup
    val event = state.event
    return when {
        state.path.size > 1 -> stringResource(MR.strings.checkers_note_landing, state.path.size - 1)
        state.path.size == 1 && state.landings.isNotEmpty() -> stringResource(MR.strings.checkers_note_first_landing)
        event is CheckersVisualEvent.Blocked && event.toward != null ->
            stringResource(MR.strings.checkers_note_blocked_step, CheckersSquare.name(event.from))
        event is CheckersVisualEvent.Blocked ->
            stringResource(MR.strings.checkers_note_blocked_piece, CheckersSquare.name(event.from))
        position.humanToMove && state.thinking == null && position.mustCapture.isNotEmpty() && state.selected == null -> {
            val who = if (setup.mode == CheckersMode.AI) stringResource(MR.strings.checkers_you) else stringResource(colorRes(position.sideToMove))
            stringResource(MR.strings.checkers_note_must_capture, who)
        }
        event is CheckersVisualEvent.Moved && event.ply.move.promotes ->
            stringResource(MR.strings.checkers_note_king, CheckersSquare.name(event.ply.move.to))
        else -> null
    }
}

/**
 * One side's row. Vs AI: "You · White" for the player ("You · capture" while
 * a path is built, "You · must capture" when a capture is due), the colour
 * for the computer ("Black · Thinking" while it searches). Two players: the
 * colour, with "· to move", "· capture" or "· must capture" on the side to move.
 */
@Composable
private fun PlayerRowFor(
    state: CheckersStore.State,
    position: CheckersPosition,
    color: CheckersColor,
    chrome: CheckersChromeColors,
    modifier: Modifier,
    contentPadding: PaddingValues = PlayerRowPadding,
) {
    val setup = position.setup
    val colorName = stringResource(colorRes(color))
    val toMove = !position.isOver && position.sideToMove == color
    val thinking = state.thinking?.takeIf { setup.aiColor == color }
    val human = setup.isHuman(color)
    val building = toMove && human && state.path.isNotEmpty()
    val must = toMove && human && thinking == null && position.mustCapture.isNotEmpty()
    val who = if (setup.mode == CheckersMode.AI) stringResource(MR.strings.checkers_you) else colorName
    val label = when {
        thinking != null -> stringResource(MR.strings.checkers_tab_thinking, colorName)
        building -> stringResource(MR.strings.checkers_tab_capture, who)
        must -> stringResource(MR.strings.checkers_tab_must_capture, who)
        setup.mode == CheckersMode.AI && human -> stringResource(MR.strings.checkers_tab_you, colorName)
        setup.mode == CheckersMode.TWO_PLAYERS && toMove -> stringResource(MR.strings.checkers_tab_to_move, colorName)
        else -> colorName
    }
    val count = position.count(color)
    PlayerRow(
        label = label,
        active = toMove,
        thinkingId = thinking?.id,
        thinkingMillis = thinking?.maxMillis ?: 0L,
        count = count,
        countDescription = stringResource(
            MR.strings.checkers_count_description,
            colorName,
            pluralStringResource(MR.plurals.checkers_pieces_left, count, count),
        ),
        chrome = chrome,
        modifier = modifier,
        contentPadding = contentPadding,
    )
}

@Composable
private fun BoardArea(state: CheckersStore.State, position: CheckersPosition, flipped: Boolean, onIntent: (Intent) -> Unit) {
    val colors = rememberCheckersBoardColors()
    val chrome = rememberCheckersChromeColors()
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
                .align(Alignment.TopCenter)
                .size(sizeDp)
                .semantics {
                    contentDescription = description
                    traversalIndex = 2f
                }
                .testTag(CheckersScreenTags.Board),
        ) {
            CheckersBoardEffects(event = state.event, geometry = geometry, labels = labels, chrome = chrome, reducedMotion = reduced) {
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
