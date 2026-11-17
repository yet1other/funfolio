package ge.yet.game.chess.ui.board

import ge.yet.game.uikit.theme.contrastRatio
import androidx.compose.ui.graphics.Color
import kotlin.math.max
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Acceptance 6: every piece reaches 3:1 on both cells in both modes, through its fill or its contour. */
class ChessBoardColorsTest {
    @Test
    fun pieces_meet_three_to_one_on_both_cells_in_both_modes() {
        for (colors in listOf(LightBoardColors, DarkBoardColors)) {
            for (cell in listOf(colors.lightCell, colors.darkCell)) {
                val white = max(contrastRatio(colors.whiteFill, cell), contrastRatio(colors.whiteOutline, cell))
                val black = max(contrastRatio(colors.blackFill, cell), contrastRatio(colors.blackInner, cell))
                assertTrue(white >= 3f, "white piece $white on $cell (dark=${colors.isDark})")
                assertTrue(black >= 3f, "black piece $black on $cell (dark=${colors.isDark})")
            }
        }
    }

    /**
     * Every mark and piece reaches 3:1 on each cell it can sit on, in both themes,
     * including the last-move tint (a piece lands on it; a dot or capture ring can
     * target it). The selection and check sit only on untinted cells: the side to
     * move never owns the piece on a last-move cell.
     */
    @Test
    fun marks_and_pieces_meet_three_to_one_on_every_cell_they_sit_on() {
        val failures = mutableListOf<String>()
        for (colors in listOf(LightBoardColors, DarkBoardColors)) {
            val plain = listOf("light" to colors.lightCell, "dark" to colors.darkCell)
            val all = plain + listOf("light+last" to colors.lastMoveLightCell, "dark+last" to colors.lastMoveDarkCell)
            for (row in contrastRows(colors)) {
                for ((cellName, cell) in if (row.onLastMove) all else plain) {
                    val ratio = row.ratio(cell)
                    if (ratio < 3f) failures += "${if (colors.isDark) "dark" else "light"} ${row.name} on $cellName: $ratio"
                }
            }
        }
        assertTrue(failures.isEmpty(), failures.joinToString("\n"))
    }

    @Test
    fun last_move_tint_is_terracotta_mixed_into_the_cell() {
        assertEquals(lastMoveTint(BoardLightCell, darkSquare = false), LightBoardColors.lastMoveLightCell)
        assertEquals(lastMoveTint(BoardDarkCellDark, darkSquare = true), DarkBoardColors.lastMoveDarkCell)
        for (colors in listOf(LightBoardColors, DarkBoardColors)) {
            // A visible change of the cell, but not a mark: about 1.3:1 to 1.5:1.
            assertTrue(contrastRatio(colors.lastMoveLightCell, colors.lightCell) > 1.2f)
            assertTrue(contrastRatio(colors.lastMoveDarkCell, colors.darkCell) > 1.2f)
        }
    }

    @Test
    fun cell_tokens_are_the_briefs_named_mixes() {
        // Light mode dark cell: 45% StoneGray + 55% WarmSand = #BCBBB2 (within rounding).
        assertEquals(0xBC / 255f, BoardDarkCell.red, absoluteTolerance = 2 / 255f)
        assertEquals(0xBB / 255f, BoardDarkCell.green, absoluteTolerance = 2 / 255f)
        assertEquals(0xB2 / 255f, BoardDarkCell.blue, absoluteTolerance = 2 / 255f)
        // Dark mode dark cell: Dark150 #1E1E1C.
        assertEquals(0x1E / 255f, BoardDarkCellDark.red, absoluteTolerance = 2 / 255f)
        assertEquals(0x1C / 255f, BoardDarkCellDark.blue, absoluteTolerance = 2 / 255f)
    }

    @Test
    fun the_cells_still_read_as_a_checkerboard() {
        assertTrue(contrastRatio(LightBoardColors.darkCell, LightBoardColors.lightCell) > 1.5f)
        assertTrue(contrastRatio(DarkBoardColors.lightCell, DarkBoardColors.darkCell) > 1.2f)
    }
}

private class ContrastRow(val name: String, val onLastMove: Boolean, val ratio: (Color) -> Float)

private fun contrastRows(colors: ChessBoardColors): List<ContrastRow> = listOf(
    // White is a single contour: the outline carries it on Ivory, the fill on dark cells.
    ContrastRow("white piece", true) { max(contrastRatio(colors.whiteFill, it), contrastRatio(colors.whiteOutline, it)) },
    ContrastRow("black piece fill", true) { contrastRatio(colors.blackFill, it) },
    ContrastRow("legal-move dot", true) { contrastRatio(colors.dot, it) },
    ContrastRow("capture ring", true) { contrastRatio(colors.capture, it) },
    ContrastRow("selection ticks and hint", false) { contrastRatio(colors.selection, it) },
    ContrastRow("check ring", false) { contrastRatio(colors.check, it) },
)
