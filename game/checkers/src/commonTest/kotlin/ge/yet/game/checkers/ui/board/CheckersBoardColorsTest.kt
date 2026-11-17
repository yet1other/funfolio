package ge.yet.game.checkers.ui.board

import ge.yet.game.uikit.theme.contrastRatio
import androidx.compose.ui.graphics.Color
import kotlin.math.max
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Acceptance 6: every disc reaches 3:1 on both cells in both modes, through its fill or its contour. */
class CheckersBoardColorsTest {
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
     * Play is on dark squares only: every mark and disc reaches 3:1 on the dark
     * cell and on the dark cell with the last-move tint, in both themes (a disc
     * lands on the tinted cell; a dot, knot or refused step can target it).
     */
    @Test
    fun marks_and_discs_meet_three_to_one_on_every_cell_they_sit_on() {
        val failures = mutableListOf<String>()
        for (colors in listOf(LightBoardColors, DarkBoardColors)) {
            for (row in contrastRows(colors)) {
                for ((cellName, cell) in listOf("dark" to colors.darkCell, "dark+last" to colors.lastMoveDarkCell)) {
                    val ratio = row.ratio(cell)
                    if (ratio < 3f) failures += "${if (colors.isDark) "dark" else "light"} ${row.name} on $cellName: $ratio"
                }
            }
        }
        assertTrue(failures.isEmpty(), failures.joinToString("\n"))
    }

    @Test
    fun last_move_tint_is_terracotta_mixed_into_the_dark_cell() {
        assertEquals(lastMoveTint(BoardDarkCell, darkSquare = true), LightBoardColors.lastMoveDarkCell)
        assertEquals(lastMoveTint(BoardDarkCellDark, darkSquare = true), DarkBoardColors.lastMoveDarkCell)
        for (colors in listOf(LightBoardColors, DarkBoardColors)) {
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

private class ContrastRow(val name: String, val ratio: (Color) -> Float)

private fun contrastRows(colors: CheckersBoardColors): List<ContrastRow> = listOf(
    ContrastRow("white disc") { max(contrastRatio(colors.whiteFill, it), contrastRatio(colors.whiteOutline, it)) },
    ContrastRow("black disc fill") { contrastRatio(colors.blackFill, it) },
    ContrastRow("legal-step dot") { contrastRatio(colors.dot, it) },
    ContrastRow("selection, must-capture ring, knots, stitch and hint") { contrastRatio(colors.selection, it) },
    ContrastRow("refused step") { contrastRatio(colors.check, it) },
)
