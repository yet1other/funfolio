package ge.yet.game.checkers.ui.screen.game

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.max
import kotlin.math.min

/**
 * The one layout of the game (owner override 1): the board is the largest
 * square that fits once the info strip is reserved. The strip goes on the
 * viewport's long side: [top] above and [bottom] below the board when the
 * viewport is taller than wide, both stacked in a column beside the board when
 * it is wider than tall. Same components, same order; nothing else adapts.
 * The board is centred in the space left. It never shrinks below
 * [minBoardSide] (8 × 36 dp cells plus the 22 dp coordinate margin) for large type:
 * the strip below scrolls instead.
 */
@Composable
internal fun CheckersFitLayout(
    top: @Composable () -> Unit,
    board: @Composable () -> Unit,
    bottom: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    gap: Dp = 8.dp,
    sideColumnMin: Dp = 220.dp,
    sideColumnMax: Dp = 360.dp,
    minBoardSide: Dp = 310.dp,
) {
    Layout(
        contents = listOf(top, board, bottom),
        modifier = modifier,
    ) { (topMeasurables, boardMeasurables, bottomMeasurables), constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val gapPx = gap.roundToPx()
        val portrait = height >= width
        if (portrait) {
            val loose = Constraints(maxWidth = width, maxHeight = height)
            val tops = topMeasurables.map { it.measure(loose) }
            val topHeight = tops.sumOf { it.height }
            val wanted = bottomMeasurables.sumOf { it.maxIntrinsicHeight(width) }
            // The board never drops below its minimum because of large type:
            // the bottom strip scrolls instead.
            val minBoard = min(width, minBoardSide.roundToPx())
            val side = max(0, min(width, max(minBoard, height - topHeight - wanted - gapPx * 2)))
            val bottomRoom = max(0, height - topHeight - side - gapPx * 2)
            val bottoms = bottomMeasurables.map { it.measure(Constraints(maxWidth = width, maxHeight = bottomRoom)) }
            val stripHeight = topHeight + bottoms.sumOf { it.height } + gapPx * 2
            val boards = boardMeasurables.map { it.measure(Constraints.fixed(side, side)) }
            layout(width, height) {
                val content = stripHeight + side
                var y = max(0, (height - content) / 2)
                tops.forEach { it.place((width - it.width) / 2, y); y += it.height }
                y += gapPx
                boards.forEach { it.place((width - side) / 2, y) }
                y += side + gapPx
                bottoms.forEach { it.place((width - it.width) / 2, y); y += it.height }
            }
        } else {
            val columnWidth = (width - height - gapPx).coerceIn(sideColumnMin.roundToPx(), sideColumnMax.roundToPx())
                .coerceAtMost(width / 2)
            val column = Constraints(maxWidth = columnWidth, maxHeight = height)
            val tops = topMeasurables.map { it.measure(column) }
            val bottoms = bottomMeasurables.map { it.measure(column) }
            val side = max(0, min(height, width - columnWidth - gapPx))
            val boards = boardMeasurables.map { it.measure(Constraints.fixed(side, side)) }
            layout(width, height) {
                val content = side + gapPx + columnWidth
                val x0 = max(0, (width - content) / 2)
                boards.forEach { it.place(x0, (height - side) / 2) }
                val stack: List<Placeable> = tops + bottoms
                val stackHeight = stack.sumOf { it.height } + gapPx
                var y = max(0, (height - stackHeight) / 2)
                val x = x0 + side + gapPx
                tops.forEach { it.place(x, y); y += it.height }
                y += gapPx
                bottoms.forEach { it.place(x, y); y += it.height }
            }
        }
    }
}
