package ge.yet.game.chess.ui.screen.game

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.max
import kotlin.math.min

/**
 * The one layout of the game (owner override 1), portrait half: the canvas
 * stack from the top, never centred vertically. [top] (the opponent row), the
 * board inset [boardInset] at each side, then [bottom] (own row, move strip,
 * actions). The board takes the full width less the inset and is limited only
 * by the height the rest of the stack needs; leftover height stays below the
 * stack. The board never shrinks below [minBoardSide] for large type: the
 * bottom part scrolls instead. On a wide portrait viewport the stack is as wide
 * as the board and centred horizontally.
 */
@Composable
internal fun ChessPortraitLayout(
    top: @Composable () -> Unit,
    board: @Composable () -> Unit,
    bottom: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    boardInset: Dp = 6.dp,
    minBoardSide: Dp = MinBoardSide,
) {
    Layout(contents = listOf(top, board, bottom), modifier = modifier) { (topM, boardM, bottomM), constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val inset = boardInset.roundToPx()
        val topHeight = topM.sumOf { it.maxIntrinsicHeight(width) }
        val wanted = bottomM.sumOf { it.maxIntrinsicHeight(width) }
        val sideMax = max(0, width - inset * 2)
        val minSide = min(sideMax, minBoardSide.roundToPx())
        val side = max(0, min(sideMax, min(height - topHeight, max(minSide, height - topHeight - wanted))))
        val stackWidth = min(width, side + inset * 2)
        val tops = topM.map { it.measure(Constraints(minWidth = stackWidth, maxWidth = stackWidth)) }
        val placedTop = tops.sumOf { it.height }
        val bottomRoom = max(0, height - placedTop - side)
        val bottoms = bottomM.map { it.measure(Constraints(minWidth = stackWidth, maxWidth = stackWidth, maxHeight = bottomRoom)) }
        val boards = boardM.map { it.measure(Constraints.fixed(side, side)) }
        layout(width, height) {
            val x0 = (width - stackWidth) / 2
            var y = 0
            tops.forEach { it.place(x0, y); y += it.height }
            boards.forEach { it.place(x0 + inset, y) }
            y += side
            bottoms.forEach { it.place(x0, y); y += it.height }
        }
    }
}

/**
 * The landscape half: the board on the left at the full height less
 * [verticalPadding], the info [panel] beside it (canvas landscape panel), both
 * centred as a group. The panel is [panelMin]..[panelMax] wide and as tall as
 * the board area.
 */
@Composable
internal fun ChessLandscapeLayout(
    board: @Composable () -> Unit,
    panel: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 16.dp,
    verticalPadding: Dp = 12.dp,
    gap: Dp = 16.dp,
    panelMin: Dp = 220.dp,
    panelMax: Dp = 360.dp,
) {
    Layout(contents = listOf(board, panel), modifier = modifier) { (boardM, panelM), constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val padX = horizontalPadding.roundToPx()
        val padY = verticalPadding.roundToPx()
        val gapPx = gap.roundToPx()
        val inner = max(0, width - padX * 2 - gapPx)
        val side = max(0, min(height - padY * 2, inner - panelMin.roundToPx()))
        val panelWidth = max(0, min(panelMax.roundToPx(), inner - side))
        val panelHeight = max(0, height - padY * 2)
        val boards = boardM.map { it.measure(Constraints.fixed(side, side)) }
        val panels = panelM.map { it.measure(Constraints.fixed(panelWidth, panelHeight)) }
        layout(width, height) {
            val x0 = (width - (side + gapPx + panelWidth)) / 2
            boards.forEach { it.place(x0, (height - side) / 2) }
            panels.forEach { it.place(x0 + side + gapPx, padY) }
        }
    }
}

/** 8 × 36 dp cells plus the 16 dp coordinate margin. */
internal val MinBoardSide: Dp = 304.dp
