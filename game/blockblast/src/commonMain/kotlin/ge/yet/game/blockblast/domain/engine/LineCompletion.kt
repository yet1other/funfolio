package ge.yet.game.blockblast.domain.engine

import ge.yet.game.blockblast.domain.model.Grid
import ge.yet.game.blockblast.domain.model.Polyomino

/** Rows and columns that are, or would become, completely filled. */
internal data class CompletedLines(
    val rows: Set<Int> = emptySet(),
    val columns: Set<Int> = emptySet(),
) {
    val isEmpty: Boolean get() = rows.isEmpty() && columns.isEmpty()
    val count: Int get() = rows.size + columns.size

    fun contains(x: Int, y: Int): Boolean = y in rows || x in columns

    companion object {
        val None = CompletedLines()
    }
}

/** True when [shape] fits at ([anchorX], [anchorY]) on [grid]: in bounds and only on empty cells. */
internal fun canPlaceShape(shape: Polyomino, anchorX: Int, anchorY: Int, grid: Grid): Boolean {
    for (cell in shape.cells) {
        val x = anchorX + cell.x
        val y = anchorY + cell.y
        if (!grid.inBounds(x, y) || !grid.isEmpty(x, y)) return false
    }
    return true
}

/** Every completely filled row and column of [grid]. */
internal fun fullLines(grid: Grid): CompletedLines = fullLines(grid) { _, _ -> false }

/**
 * The lines that dropping [shape] at ([anchorX], [anchorY]) would complete.
 * Returns [CompletedLines.None] when the shape does not fit there. This is the
 * rule behind the margin rulers and the clear preview; the reducer applies the
 * same rule when the piece is placed.
 */
internal fun linesCompletedBy(shape: Polyomino, anchorX: Int, anchorY: Int, grid: Grid): CompletedLines {
    if (!canPlaceShape(shape, anchorX, anchorY, grid)) return CompletedLines.None
    val covered = BooleanArray(Grid.SIZE * Grid.SIZE)
    for (cell in shape.cells) covered[grid.index(anchorX + cell.x, anchorY + cell.y)] = true
    return fullLines(grid) { x, y -> covered[grid.index(x, y)] }
}

private fun fullLines(grid: Grid, extraFilled: (x: Int, y: Int) -> Boolean): CompletedLines {
    val filled = { x: Int, y: Int -> !grid.isEmpty(x, y) || extraFilled(x, y) }
    val rows = (0 until Grid.SIZE).filterTo(LinkedHashSet()) { y -> (0 until Grid.SIZE).all { x -> filled(x, y) } }
    val columns = (0 until Grid.SIZE).filterTo(LinkedHashSet()) { x -> (0 until Grid.SIZE).all { y -> filled(x, y) } }
    return if (rows.isEmpty() && columns.isEmpty()) CompletedLines.None else CompletedLines(rows, columns)
}
