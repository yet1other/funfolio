package ge.yet.game.backgammon.ui.screen.game

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import ge.yet.game.backgammon.ui.board.TableMetrics
import kotlin.math.max

/**
 * The one portrait table (owner rule): rows stacked from the top, never
 * centred vertically, with leftover height below. [top] is the opponent row
 * (34 dp, taller only when its text wraps), [board] the table with both tray
 * rows (its 12 dp hit overhang reaches into the neighbouring rows), [bottom]
 * the player and action rows. The board keeps the size the brief's formula
 * gives for the viewport; at large type the bottom rows scroll instead.
 */
@Composable
internal fun BackgammonPortraitLayout(
    metrics: TableMetrics,
    top: @Composable () -> Unit,
    board: @Composable () -> Unit,
    bottom: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    Layout(contents = listOf(top, board, bottom), modifier = modifier) { (topM, boardM, bottomM), constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val overhang = TableMetrics.OVERHANG_DP.dp.roundToPx()
        val boardWidth = metrics.boardWidthDp.dp.roundToPx()
        val boardHeight = metrics.boardHeightDp.dp.roundToPx()
        val tops = topM.map { it.measure(Constraints(minWidth = width, maxWidth = width, minHeight = OPPONENT_ROW_DP.dp.roundToPx())) }
        val topHeight = tops.sumOf { it.height }
        val boards = boardM.map { it.measure(Constraints.fixed(boardWidth, boardHeight)) }
        val bottomY = topHeight - overhang + boardHeight - overhang
        val bottoms = bottomM.map { it.measure(Constraints(minWidth = width, maxWidth = width, maxHeight = max(0, height - bottomY))) }
        layout(width, height) {
            // The board first, so the rows above it take touches on their own controls.
            boards.forEach { it.place((width - boardWidth) / 2, topHeight - overhang) }
            tops.forEach { it.place(0, 0) }
            bottoms.forEach { it.place(0, bottomY) }
        }
    }
}

/**
 * Landscape is the brief's fit rule, not a second layout: the standard
 * horizontal board `H − 12` tall and `round(height × 1.25)` wide on the left,
 * the same rows stacked from the top in a panel that fills the rest.
 */
@Composable
internal fun BackgammonLandscapeLayout(
    metrics: TableMetrics,
    board: @Composable () -> Unit,
    panel: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    Layout(contents = listOf(board, panel), modifier = modifier) { (boardM, panelM), constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val boardWidth = metrics.boardWidthDp.dp.roundToPx().coerceAtMost(width)
        val gap = PANEL_GAP_DP.dp.roundToPx()
        val side = TableMetrics.SIDE_DP.dp.roundToPx()
        val boards = boardM.map { it.measure(Constraints.fixed(boardWidth, height)) }
        val panelWidth = max(0, width - boardWidth - gap - side)
        val panels = panelM.map { it.measure(Constraints(minWidth = panelWidth, maxWidth = panelWidth, maxHeight = max(0, height - side))) }
        layout(width, height) {
            boards.forEach { it.place(0, 0) }
            panels.forEach { it.place(boardWidth + gap, side) }
        }
    }
}

internal const val OPPONENT_ROW_DP = 34f
internal const val PLAYER_ROW_DP = 52f
internal const val ACTION_ROW_DP = 52f
private const val PANEL_GAP_DP = 6f
