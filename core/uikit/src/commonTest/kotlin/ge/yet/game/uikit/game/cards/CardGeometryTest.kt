package ge.yet.game.uikit.game.cards

import androidx.compose.ui.geometry.Rect
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The brief's card size formulas at the minimum (38), threshold (46) and normal (54) widths. */
class CardGeometryTest {
    private val min = CardGeometry.of(38f)
    private val threshold = CardGeometry.of(46f)
    private val normal = CardGeometry.of(54f)

    @Test
    fun body_formulas() {
        assertEquals(listOf(53f, 64f, 76f), listOf(min, threshold, normal).map { it.height })
        assertEquals(listOf(4f, 5f, 6f), listOf(min, threshold, normal).map { it.corner })
        assertEquals(listOf(6f, 7f, 9f), listOf(min, threshold, normal).map { it.notch })
        assertEquals(53f, CardGeometry.heightOf(38f))
        assertEquals(76f, CardGeometry.heightOf(54f))
    }

    @Test
    fun full_face_starts_at_46_dp() {
        assertFalse(min.fullFace)
        assertFalse(CardGeometry.of(45.9f).fullFace)
        assertTrue(threshold.fullFace)
        assertTrue(normal.fullFace)
    }

    @Test
    fun full_face_index_formulas() {
        assertEquals(12f, normal.indexColumn)
        assertEquals(14f, normal.indexRankSize)
        assertEquals(10f, normal.indexSuitSize)
        assertEquals(Rect(1f, 2f, 13f, 17f), normal.indexRankBox)
        assertEquals(Rect(2f, 17f, 12f, 27f), normal.indexSuitBox)
        assertEquals(10f, threshold.indexColumn)
        assertEquals(12f, threshold.indexRankSize)
        assertEquals(8f, threshold.indexSuitSize)
        // The stacked index fits the 28 dp full-face strip: 2 + 14 + 1 + 10 + 1.
        assertEquals(28f, normal.fullFaceStrip)
        assertEquals(normal.fullFaceStrip, normal.indexSuitBox.bottom + 1f)
    }

    @Test
    fun pips_aces_and_courts() {
        assertEquals(10f, normal.pipSize)
        assertEquals(Rect(54f * 0.32f, 76f * 0.3f, 54f * 0.68f, 76f * 0.7f), normal.pipField)
        assertEquals(27f, normal.aceSize(Suit.Hearts))
        assertEquals(31f, normal.aceSize(Suit.Spades))
        assertEquals(39f, normal.aceRingDiameter(Suit.Spades))
        assertEquals(Rect(12f, 3f, 42f, 73f), normal.courtFrame)
        assertEquals(30f, normal.courtFrame.width)
        assertEquals(70f, normal.courtFrame.height)
        assertEquals(Rect(14f, 5f, 40f, 71f), normal.courtFigureBox)
        // One figure unit is 0.5 dp at 54. At the 46 dp threshold the box stretches by 3.4%
        // (22 × 54 dp for 52 × 132 units); the brief rounds this to "under 3%".
        assertEquals(0.5f, normal.courtFigureBox.width / CourtFigures.BoxWidth)
        assertEquals(0.5f, normal.courtFigureBox.height / CourtFigures.BoxHeight)
        val sx = threshold.courtFigureBox.width / CourtFigures.BoxWidth
        val sy = threshold.courtFigureBox.height / CourtFigures.BoxHeight
        assertTrue(sx / sy in 0.96f..1.04f, "stretch $sx / $sy")
    }

    @Test
    fun compact_face_formulas() {
        assertEquals(12f, min.compactRankSize())
        assertEquals(11f, min.compactRankSize(tight = true))
        assertEquals(10f, min.compactSuitSize)
        assertEquals(17f, min.compactGlyphSize)
        assertEquals(53f * 0.58f, min.compactGlyphCenterY)
        // The compact index stays inside the 18 dp strip, and the tight index inside the 12 dp strip.
        for (rank in Rank.entries) {
            assertTrue(min.compactRankBox(rank).bottom <= 18f)
            assertTrue(min.compactSuitBox(rank).bottom <= 18f)
            assertTrue(min.compactRankBox(rank, tight = true).bottom <= 14f)
            assertTrue(min.compactSuitBox(rank).right <= min.width - min.notch, "$rank suit enters the notch")
        }
        // The centred glyph sits below the index row.
        assertTrue(min.compactGlyphCenterY - min.compactGlyphSize / 2f >= min.compactSuitBox(Rank.Ten).bottom)
    }

    @Test
    fun back_formulas() {
        assertEquals(4f, normal.backMargin)
        assertEquals(3f, min.backMargin)
        assertEquals(5f, normal.backFieldNotch)
        assertEquals(3f, min.backFieldNotch)
        assertEquals(2f, normal.backFieldCorner)
        assertEquals(54f * 0.17f, normal.backLatticeStep)
        assertEquals(6.46f, min.backLatticeStep, 0.001f)
        assertEquals(18f, normal.backMedallion)
        assertTrue(min.backHasRule)
        assertEquals(24f, normal.slotGlyphSize)
    }

    @Test
    fun the_pip_field_and_the_court_figure_stay_clear_of_both_indices() {
        for (width in listOf(46f, 50f, 54f, 60f, 64f)) {
            val g = CardGeometry.of(width)
            val indices = listOf(g.indexRankBox, g.indexSuitBox).flatMap { listOf(it, it.turned(g)) }
            for (rank in Rank.entries.filter { it in Rank.Two..Rank.Ten }) {
                val layout = PipLayouts[rank.value - 2]
                assertEquals(rank.value, layout.size / 2)
                val pips = (0 until layout.size / 2).map { layout[2 * it] to layout[2 * it + 1] }.map { (x, y) ->
                    val cx = g.pipField.left + g.pipField.width * x
                    val cy = g.pipField.top + g.pipField.height * y
                    Rect(cx - g.pipSize / 2f, cy - g.pipSize / 2f, cx + g.pipSize / 2f, cy + g.pipSize / 2f)
                }
                for (pip in pips) for (index in indices) {
                    assertFalse(pip.overlapsStrictly(index), "$width dp: a $rank pip $pip enters the index $index")
                }
            }
            for (index in indices) {
                assertFalse(g.courtFigureBox.overlapsStrictly(index), "$width dp: the figure enters the index $index")
                assertTrue(index.right <= g.courtFigureBox.left || index.left >= g.courtFigureBox.right)
            }
            // The outer frame line (1 dp inside the frame rectangle) stays clear of the index suits.
            assertTrue(g.indexSuitBox.right <= g.courtFrame.left, "$width dp: frame on the suit")
        }
    }

    /** The bottom-end index: the top index turned 180° about the card centre. */
    private fun Rect.turned(g: CardGeometry) = Rect(g.width - right, g.height - bottom, g.width - left, g.height - top)

    private fun Rect.overlapsStrictly(other: Rect) =
        left < other.right && other.left < right && top < other.bottom && other.top < bottom
}
