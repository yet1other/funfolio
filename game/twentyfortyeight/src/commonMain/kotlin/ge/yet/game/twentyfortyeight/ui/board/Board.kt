package ge.yet.game.twentyfortyeight.ui.board

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import ge.yet.game.uikit.theme.NotchShape
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import ge.yet.game.twentyfortyeight.domain.model.Board
import ge.yet.game.twentyfortyeight.domain.model.Direction
import ge.yet.game.twentyfortyeight.domain.model.RuntimeBoard
import ge.yet.game.twentyfortyeight.domain.model.TileId
import ge.yet.game.twentyfortyeight.domain.model.TileValue
import ge.yet.game.twentyfortyeight.generated.resources.MR
import ge.yet.game.twentyfortyeight.generated.resources.twentyfortyeight_board_empty_cell
import ge.yet.game.twentyfortyeight.generated.resources.twentyfortyeight_board_row_summary
import ge.yet.game.twentyfortyeight.generated.resources.twentyfortyeight_board_summary
import ge.yet.game.twentyfortyeight.generated.resources.twentyfortyeight_move_down
import ge.yet.game.twentyfortyeight.generated.resources.twentyfortyeight_move_left
import ge.yet.game.twentyfortyeight.generated.resources.twentyfortyeight_move_right
import ge.yet.game.twentyfortyeight.generated.resources.twentyfortyeight_move_up
import ge.yet.game.twentyfortyeight.component.playing.store.VisualTransition
import ge.yet.game.twentyfortyeight.ui.motion.rememberMotionPolicy
import dev.icerock.moko.resources.compose.stringResource
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.graphicsLayer
import ge.yet.game.twentyfortyeight.component.playing.store.TwentyFortyEightStore
import ge.yet.game.twentyfortyeight.domain.model.MoveResult
import ge.yet.game.twentyfortyeight.ui.motion.MotionPolicy

internal data class BoardTileModel(
    val id: TileId,
    val value: TileValue,
    val cellIndex: Int,
)

internal data class BoardModel(
    val tiles: List<BoardTileModel?>,
    val transition: VisualTransition? = null,
) {
    init {
        require(tiles.size == Board.CELL_COUNT) {
            "Board model must contain exactly ${Board.CELL_COUNT} cells: ${tiles.size}"
        }
        tiles.forEachIndexed { index, tile ->
            require(tile == null || tile.cellIndex == index) {
                "Board tile ${tile?.id} must retain its authoritative cell index"
            }
        }
    }

    constructor(
        board: RuntimeBoard,
        transition: VisualTransition? = null,
    ) : this(
        tiles = board.tiles.mapIndexed { index, tile ->
            tile?.let {
                BoardTileModel(
                    id = it.id,
                    value = it.value,
                    cellIndex = index,
                )
            }
        },
        transition = transition,
    )
}

@Composable
internal fun TwentyFortyEightBoard(
    model: BoardModel,
    onDirection: (Direction) -> Unit,
    modifier: Modifier = Modifier,
    onTileTextLayout: ((Long, TextLayoutResult) -> Unit)? = null,
    onTransitionCompleted: (Long) -> Unit = {},
    focusRequester: FocusRequester? = null,
    blockedMove: TwentyFortyEightStore.BlockedMove? = null,
) {
    val motion = rememberMotionPolicy()
    // After each move, the merged tiles stamp and the new tile fades in on the
    // settled board, so neither holds up the next swipe.
    var entrances by remember { mutableStateOf(emptyMap<TileId, TileEntrance>()) }
    val transition = model.transition
    LaunchedEffect(transition) {
        when (transition) {
            is VisualTransition.Move -> entrances = moveEntrances(transition.result)
            is VisualTransition.Undo -> entrances = emptyMap()
            null -> Unit
        }
    }
    // A swipe that moved nothing nudges the whole board 4 dp and back.
    val nudge = remember { Animatable(0f) }
    LaunchedEffect(blockedMove?.ordinal) {
        if (blockedMove != null && motion.usesSpatialMotion) {
            nudge.snapTo(0f)
            nudge.animateTo(1f, tween(MotionPolicy.Normal.blockedNudgeMs, easing = LinearEasing))
            nudge.snapTo(0f)
        }
    }
    val nudgeDirection = blockedMove?.direction
    val emptyCell = stringResource(MR.strings.twentyfortyeight_board_empty_cell)
    val summaryCells = model.tiles.map { tile -> tile?.value?.value?.toString() ?: emptyCell }
    val firstRow = stringResource(
        MR.strings.twentyfortyeight_board_row_summary,
        1,
        summaryCells[0],
        summaryCells[1],
        summaryCells[2],
        summaryCells[3],
    )
    val secondRow = stringResource(
        MR.strings.twentyfortyeight_board_row_summary,
        2,
        summaryCells[4],
        summaryCells[5],
        summaryCells[6],
        summaryCells[7],
    )
    val thirdRow = stringResource(
        MR.strings.twentyfortyeight_board_row_summary,
        3,
        summaryCells[8],
        summaryCells[9],
        summaryCells[10],
        summaryCells[11],
    )
    val fourthRow = stringResource(
        MR.strings.twentyfortyeight_board_row_summary,
        4,
        summaryCells[12],
        summaryCells[13],
        summaryCells[14],
        summaryCells[15],
    )
    val summary = stringResource(
        MR.strings.twentyfortyeight_board_summary,
        firstRow,
        secondRow,
        thirdRow,
        fourthRow,
    )
    val actionLabels = mapOf(
        Direction.Up to stringResource(MR.strings.twentyfortyeight_move_up),
        Direction.Down to stringResource(MR.strings.twentyfortyeight_move_down),
        Direction.Left to stringResource(MR.strings.twentyfortyeight_move_left),
        Direction.Right to stringResource(MR.strings.twentyfortyeight_move_right),
    )
    val occupiedTiles = if (model.transition == null) model.tiles.filterNotNull() else emptyList()
    // Empty cells: WarmSand on Ivory in light, #1E1E1C on #1A1A18 in dark.
    val wellColor = MaterialTheme.colorScheme.surfaceVariant

    val focusModifier = if (focusRequester == null) {
        Modifier
    } else {
        Modifier.focusRequester(focusRequester)
    }
    Layout(
        content = {
            repeat(Board.CELL_COUNT) {
                BoardWell(color = wellColor)
            }
            occupiedTiles.forEach { tile ->
                key(tile.id) {
                    TwentyFortyEightTile(
                        value = tile.value.value,
                        entrance = if (motion.usesSpatialMotion) entrances[tile.id] else null,
                        onTextLayout = onTileTextLayout?.let { observer ->
                            { result -> observer(tile.value.value, result) }
                        },
                    )
                }
            }
            model.transition?.let { transition ->
                VisualTransitionView(
                    transition = transition,
                    policy = rememberMotionPolicy(),
                    onCompleted = onTransitionCompleted,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        },
        modifier = modifier
            .aspectRatio(1f)
            .graphicsLayer {
                val offset = nudgeOffset(nudge.value) * MotionPolicy.Normal.blockedNudgeDp.dp.toPx()
                when (nudgeDirection) {
                    Direction.Left -> translationX = -offset
                    Direction.Right -> translationX = offset
                    Direction.Up -> translationY = -offset
                    Direction.Down -> translationY = offset
                    null -> Unit
                }
            }
            .clip(BoardCardShape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, BoardCardShape)
            .then(focusModifier)
            .focusable()
            .semantics(mergeDescendants = true) {
                traversalIndex = 2f
                contentDescription = summary
                customActions = Direction.entries.map { direction ->
                    CustomAccessibilityAction(label = actionLabels.getValue(direction)) {
                        onDirection(direction)
                        true
                    }
                }
            },
    ) { measurables, constraints ->
        val proposedSide = when {
            constraints.hasBoundedWidth && constraints.hasBoundedHeight ->
                minOf(constraints.maxWidth, constraints.maxHeight)
            constraints.hasBoundedWidth -> constraints.maxWidth
            constraints.hasBoundedHeight -> constraints.maxHeight
            else -> maxOf(constraints.minWidth, constraints.minHeight)
        }
        val side = minOf(
            proposedSide.coerceIn(constraints.minWidth, constraints.maxWidth),
            proposedSide.coerceIn(constraints.minHeight, constraints.maxHeight),
        )
        val outerPadding = 8.dp.roundToPx()
        val spacing = 8.dp.roundToPx()
        val cellSize = ((side - outerPadding * 2 - spacing * (Board.SIZE - 1)) / Board.SIZE)
            .coerceAtLeast(0)
        val childConstraints = Constraints.fixed(cellSize, cellSize)
        val transitionIndex = if (model.transition != null) measurables.lastIndex else -1
        val placeables = measurables.mapIndexed { index, measurable ->
            measurable.measure(
                if (index == transitionIndex) Constraints.fixed(side, side) else childConstraints,
            )
        }

        layout(side, side) {
            placeables.take(Board.CELL_COUNT).forEachIndexed { index, placeable ->
                placeable.place(
                    x = cellOffset(index % Board.SIZE, outerPadding, spacing, cellSize),
                    y = cellOffset(index / Board.SIZE, outerPadding, spacing, cellSize),
                )
            }
            occupiedTiles.forEachIndexed { tileIndex, tile ->
                placeables[Board.CELL_COUNT + tileIndex].place(
                    x = cellOffset(tile.cellIndex % Board.SIZE, outerPadding, spacing, cellSize),
                    y = cellOffset(tile.cellIndex / Board.SIZE, outerPadding, spacing, cellSize),
                )
            }
            if (model.transition != null) {
                placeables.last().place(0, 0)
            }
        }
    }
}

@Composable
private fun BoardWell(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(TileCornerRadius))
            .background(color),
    )
}

/** How a settled tile arrives after a move. */
internal enum class TileEntrance { Stamp, Spawn }

/** The tiles that stamp (merge results) and fade in (the spawn) after [move]. */
internal fun moveEntrances(move: MoveResult.Changed): Map<TileId, TileEntrance> = buildMap {
    move.merges.forEach { put(it.resultId, TileEntrance.Stamp) }
    put(move.spawn.id, TileEntrance.Spawn)
}

/** Nudge travel at [t] (0..1): out to the full 4 dp by 40%, then home. */
internal fun nudgeOffset(t: Float): Float {
    val frame = t.coerceIn(0f, 1f)
    if (frame <= 0f || frame >= 1f) return 0f
    return if (frame <= 0.4f) frame / 0.4f else 1f - (frame - 0.4f) / 0.6f
}

/** The ruled card with the folio notch, as on every Pressed Paper board. */
private val BoardCardShape = NotchShape(cornerRadius = 18.dp, notch = 12.dp)

internal fun cellOffset(index: Int, padding: Int, spacing: Int, cellSize: Int): Int =
    padding + index * (cellSize + spacing)
