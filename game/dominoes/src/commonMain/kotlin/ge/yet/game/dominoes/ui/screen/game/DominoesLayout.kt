package ge.yet.game.dominoes.ui.screen.game

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import ge.yet.game.dominoes.ui.table.RAIL_HEIGHT_DP
import kotlin.math.max

/** The side margin; the board is `B = W − 12`. */
internal const val SIDE_DP = 6f

/** The landscape panel never gets narrower than this (brief), even on a wide open foldable. */
internal const val PANEL_DP = 280f

/** The landscape panel's rows other than the hand: top padding, plates, rail with its gap, note and actions. */
internal const val LANDSCAPE_PANEL_CHROME_DP = 2f + OPPONENT_ROW_DP + 2f + RAIL_HEIGHT_DP + NOTE_ROW_DP + ACTION_ROW_DP

/**
 * The mat's size by the brief's formulas, for the layout test: portrait
 * `(W − 12) × (H − 48 − 28 − 24 − hand − 52)` (hand 92, or 124 with ten tiles or
 * more); landscape `(W − 12 − 280 − 6) × (H − 12)`, the 6 dp being the gap to the
 * panel, taken from the mat.
 */
internal fun matSize(widthDp: Float, heightDp: Float, handHeightDp: Float = HAND_ROW_DP): Size =
    if (widthDp > heightDp) {
        Size(max(0f, widthDp - 2 * SIDE_DP - PANEL_DP - SIDE_DP), max(0f, heightDp - 2 * SIDE_DP))
    } else {
        Size(widthDp - 2 * SIDE_DP, max(0f, heightDp - OPPONENT_ROW_DP - RAIL_HEIGHT_DP - NOTE_ROW_DP - handHeightDp - ACTION_ROW_DP))
    }

/**
 * The one portrait table (owner rule): the opponent row, the tally rail, the
 * mat, the note line, the hand and the actions, stacked from the top, never
 * centred. The mat takes the height the other rows leave, so at large type,
 * when the plates wrap, the mat shrinks and nothing scrolls.
 */
@Composable
internal fun DominoesPortraitLayout(
    plates: @Composable () -> Unit,
    rail: @Composable () -> Unit,
    mat: @Composable () -> Unit,
    note: @Composable () -> Unit,
    hand: @Composable () -> Unit,
    actions: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    Layout(contents = listOf(plates, rail, mat, note, hand, actions), modifier = modifier) { slots, constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val side = SIDE_DP.dp.roundToPx()
        val board = max(0, width - 2 * side)
        fun row(min: Float) = Constraints(minWidth = board, maxWidth = board, minHeight = min.dp.roundToPx())
        val (platesM, railM, matM, noteM, handM, actionsM) = slots
        val top = platesM.map { it.measure(row(OPPONENT_ROW_DP)) }
        val rails = railM.map { it.measure(Constraints.fixed(board, RAIL_HEIGHT_DP.dp.roundToPx())) }
        val notes = noteM.map { it.measure(row(NOTE_ROW_DP)) }
        val hands = handM.map { it.measure(Constraints(minWidth = board, maxWidth = board)) }
        val acts = actionsM.map { it.measure(row(ACTION_ROW_DP)) }
        val fixed = (top + rails + notes + hands + acts).sumOf { it.height }
        val matHeight = max(0, height - fixed)
        val mats = matM.map { it.measure(Constraints.fixed(board, matHeight)) }
        layout(width, height) {
            var y = 0
            for (group in listOf(top, rails, mats, notes, hands, acts)) {
                group.forEach { it.place(side, y) }
                y += group.sumOf { it.height }
            }
        }
    }
}

private operator fun <T> List<T>.component6(): T = this[5]

/**
 * Landscape is the brief's fit rule, not a second layout: the mat fills the
 * height on the left, and the same rows stack from the top in a panel at least
 * [PANEL_DP] wide on the right. On a wide window the mat grows; the panel never shrinks.
 */
@Composable
internal fun DominoesLandscapeLayout(
    mat: @Composable () -> Unit,
    panel: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    Layout(contents = listOf(mat, panel), modifier = modifier) { (matM, panelM), constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val side = SIDE_DP.dp.roundToPx()
        val panelWidth = PANEL_DP.dp.roundToPx().coerceAtMost(max(0, width - 2 * side))
        val matWidth = max(0, width - 3 * side - panelWidth)
        val mats = matM.map { it.measure(Constraints.fixed(matWidth, max(0, height - 2 * side))) }
        val panels = panelM.map { it.measure(Constraints(minWidth = panelWidth, maxWidth = panelWidth, maxHeight = max(0, height))) }
        layout(width, height) {
            mats.forEach { it.place(side, side) }
            panels.forEach { it.place(side + matWidth + side, 0) }
        }
    }
}
