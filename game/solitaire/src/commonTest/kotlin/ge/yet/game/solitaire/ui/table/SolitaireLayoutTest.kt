package ge.yet.game.solitaire.ui.table

import ge.yet.game.solitaire.ui.screen.game.ACTION_ROW_DP
import ge.yet.game.solitaire.ui.screen.game.PANEL_DP
import ge.yet.game.solitaire.ui.uiGame
import ge.yet.game.uikit.game.cards.CardGeometry
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Acceptance 4 and 8 and the landscape fit rule, with the longest column: 6 face down and King to Ace. */
class SolitaireLayoutTest {
    private val longest = uiGame(listOf("0 | QC", "0 |", "0 |", "0 |", "0 |", "0 |", "6 | KS QH JS TH 9S 8H 7S 6H 5S 4H 3S 2H AS"))

    @Test
    fun the_longest_column_fits_the_smallest_portrait_window() {
        val layout = TableLayout.of(longest, TableGeometry(300f, 568f - ACTION_ROW_DP, landscape = false))
        assertEquals(38f, layout.geometry.cardWidth)
        assertFits(layout)
        assertTrue(layout.cards.filter { it.faceUp }.all { it.strip.height >= 12f }, "face-up strips")
    }

    @Test
    fun the_longest_column_fits_landscape_beside_the_panel() {
        val layout = TableLayout.of(longest, TableGeometry(620f - PANEL_DP, 248f, landscape = true))
        assertEquals(30f, layout.geometry.cardWidth)
        assertFits(layout)
    }

    @Test
    fun a_414_dp_phone_keeps_the_full_face_and_its_strip_for_the_longest_column() {
        val layout = TableLayout.of(longest, TableGeometry(414f, 736f - ACTION_ROW_DP, landscape = false))
        assertFalse(layout.compact)
        assertEquals(CardGeometry.of(layout.geometry.cardWidth).fullFaceStrip, layout.fans[6].up)
        assertFits(layout)
    }

    @Test
    fun a_wide_window_and_a_square_pane_shrink_the_table() {
        for ((width, height, landscape) in listOf(Triple(1194f, 782f, true), Triple(1024f, 700f, true), Triple(700f, 740f, false))) {
            assertFits(TableLayout.of(longest, TableGeometry(if (landscape) width - PANEL_DP else width, height, landscape)))
        }
    }

    private fun assertFits(layout: TableLayout) {
        val geometry = layout.geometry
        val where = "${geometry.width} x ${geometry.height}"
        assertTrue(layout.cards.maxOf { it.rect.bottom } <= geometry.height + 0.5f, "$where: the column ends at ${layout.cards.maxOf { it.rect.bottom }}")
        assertTrue(geometry.left >= TableGeometry.SIDE - 0.5f && geometry.columnX(6) + geometry.cardWidth <= geometry.width, "$where: the columns are inside")
    }
}
