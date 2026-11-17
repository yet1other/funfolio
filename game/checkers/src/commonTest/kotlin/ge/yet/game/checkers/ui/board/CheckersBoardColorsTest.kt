package ge.yet.game.checkers.ui.board

import ge.yet.game.uikit.theme.contrastRatio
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
