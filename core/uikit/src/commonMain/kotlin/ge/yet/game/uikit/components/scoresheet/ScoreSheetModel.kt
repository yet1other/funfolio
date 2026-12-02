package ge.yet.game.uikit.components.scoresheet

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** One half-move as a score sheet shows it; [first] is the side that opens a move number (White). */
@Immutable
data class ScoreSheetPly(val index: Int, val first: Boolean, val notation: String)

/** A move number with the first and second side's plies; either can be missing (a game started with the second side to move, or the newest move). */
@Immutable
data class ScoreSheetRow(val number: Int, val first: ScoreSheetPly?, val second: ScoreSheetPly?)

fun scoreSheetRows(plies: List<ScoreSheetPly>): List<ScoreSheetRow> {
    val rows = mutableListOf<ScoreSheetRow>()
    for (ply in plies) {
        val last = rows.lastOrNull()
        when {
            !ply.first && last != null && last.second == null -> rows[rows.lastIndex] = last.copy(second = ply)
            ply.first -> rows += ScoreSheetRow(rows.size + 1, first = ply, second = null)
            else -> rows += ScoreSheetRow(rows.size + 1, first = null, second = ply)
        }
    }
    return rows
}

/** Fixed column widths: the number column grows with the type (to 2×), the two sides share the rest. */
@Immutable
data class ScoreSheetColumns(val number: Dp, val cell: Dp) {
    /** One ply per line only when a side's cell would be narrower than 72 dp. */
    val oneColumn: Boolean get() = cell < MinCellWidth
}

fun scoreSheetColumns(width: Dp, fontScale: Float): ScoreSheetColumns {
    val number = (NumberColumn * fontScale).coerceIn(NumberColumn, NumberColumn * 2)
    return ScoreSheetColumns(number = number, cell = (width - ScoreSheetGutter * 2 - number) / 2)
}

internal val ScoreSheetGutter = 20.dp
private val NumberColumn = 36.dp
private val MinCellWidth = 72.dp
