package ge.yet.game.blockblast.domain.engine

import ge.yet.game.blockblast.domain.model.Grid
import ge.yet.game.blockblast.domain.model.Polyomino
import ge.yet.game.blockblast.domain.model.Position
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LineCompletionTest {

    private val domino = Polyomino("h2", listOf(Position(0, 0), Position(1, 0)))
    private val vertical2 = Polyomino("v2", listOf(Position(0, 0), Position(0, 1)))

    private fun grid(vararg filled: Pair<Int, Int>): Grid =
        Grid().withCells(filled.map { (x, y) -> Position(x, y) }, colorId = 1)

    private fun rowExcept(y: Int, vararg gaps: Int): Array<Pair<Int, Int>> =
        (0 until Grid.SIZE).filter { it !in gaps }.map { it to y }.toTypedArray()

    @Test
    fun a_piece_that_fills_the_last_gaps_completes_the_row() {
        val g = grid(*rowExcept(7, 3, 4))
        val lines = linesCompletedBy(domino, anchorX = 3, anchorY = 7, grid = g)
        assertEquals(setOf(7), lines.rows)
        assertTrue(lines.columns.isEmpty())
        assertTrue(lines.contains(0, 7))
        assertFalse(lines.contains(0, 6))
    }

    @Test
    fun a_piece_can_complete_a_row_and_a_column_at_once() {
        val column = (0 until Grid.SIZE).filter { it != 6 && it != 7 }.map { 0 to it }
        val g = grid(*rowExcept(7, 0), *column.toTypedArray())
        val lines = linesCompletedBy(vertical2, anchorX = 0, anchorY = 6, grid = g)
        assertEquals(setOf(7), lines.rows)
        assertEquals(setOf(0), lines.columns)
        assertEquals(2, lines.count)
    }

    @Test
    fun a_piece_that_leaves_a_gap_completes_nothing() {
        val g = grid(*rowExcept(7, 2, 3, 4))
        assertTrue(linesCompletedBy(domino, 3, 7, g).isEmpty)
    }

    @Test
    fun an_invalid_drop_completes_nothing() {
        val g = grid(*rowExcept(7, 3), 4 to 7)
        assertFalse(canPlaceShape(domino, 3, 7, g))
        assertEquals(CompletedLines.None, linesCompletedBy(domino, 3, 7, g))
        assertEquals(CompletedLines.None, linesCompletedBy(domino, 7, 0, Grid()))
    }

    @Test
    fun full_lines_reports_only_complete_lines() {
        assertEquals(setOf(5), fullLines(grid(*rowExcept(5))).rows)
        assertTrue(fullLines(Grid()).isEmpty)
    }
}
