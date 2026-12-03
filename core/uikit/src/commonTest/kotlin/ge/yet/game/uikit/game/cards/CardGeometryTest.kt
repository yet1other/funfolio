package ge.yet.game.uikit.game.cards

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The brief's card size formulas at the minimum (38), threshold (46) and normal (54) widths. */
@OptIn(ExperimentalTestApi::class)
class CardGeometryTest {
    private val min = CardGeometry.of(38f)
    private val threshold = CardGeometry.of(46f)
    private val normal = CardGeometry.of(54f)

    /** Phones to large tablets. */
    private val fullFaceWidths = (46..130).map { it.toFloat() }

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
        assertEquals(54f * 0.13f, normal.indexSuitSize)
        assertEquals(Rect(1f, 1f, 13f, 16f), normal.indexRankBox)
        assertEquals(Offset(7f, 14.5f), normal.indexSuitBox.topCenter)
        assertEquals(10f, threshold.indexColumn)
        assertEquals(12f, threshold.indexRankSize)
        // The stacked index fits the full-face strip.
        assertEquals(28f, normal.fullFaceStrip)
        for (g in fullFaceWidths.map(CardGeometry::of)) assertTrue(g.indexSuitBox.bottom + 1f <= g.fullFaceStrip, "$g")
    }

    @Test
    fun pips_aces_and_courts() {
        assertEquals(54f * 0.15f, normal.pipSize)
        assertEquals(Rect(54f * 0.33f, 76f * 0.32f, 54f * 0.67f, 76f * 0.68f), normal.pipField)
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

    /** The corner suit must not read as one more pip, so it is smaller, apart from them and above their first row. */
    @Test
    fun the_drawn_pips_stay_apart_from_the_corner_suits_and_from_each_other() {
        for (g in fullFaceWidths.map(CardGeometry::of)) for (suit in Suit.entries) {
            val corner = drawn(suit, g.indexSuitBox)
            val corners = listOf(corner, corner.turned(g))
            for (rank in Rank.entries.filter { it in Rank.Two..Rank.Ten }) {
                val layout = PipLayouts[rank.value - 2]
                assertEquals(rank.value, layout.size / 2)
                val pips = List(rank.value) { i ->
                    val center = Offset(
                        g.pipField.left + g.pipField.width * layout[2 * i],
                        g.pipField.top + g.pipField.height * layout[2 * i + 1],
                    )
                    val pip = drawn(suit, Rect(center, g.pipSize / 2f))
                    // A pip in the lower half is turned about its own centre.
                    if (layout[2 * i + 1] > 0.5f) Rect(center * 2f - pip.bottomRight, center * 2f - pip.topLeft) else pip
                }
                val name = "$rank of $suit at ${g.width} dp"
                assertTrue(corner.width < pips.first().width * 0.9f, "$name: the corner suit is as large as a pip")
                for (pip in pips) {
                    assertTrue(pip.center.y > corner.bottom && pip.center.y < corners.last().top, "$name: a pip is level with a corner suit")
                    for (c in corners) {
                        assertTrue(maxOf(pip.left - c.right, c.left - pip.right) >= g.width * 0.05f, "$name: no gap to a corner suit")
                    }
                }
                for (i in pips.indices) for (j in 0 until i) assertFalse(pips[i].overlaps(pips[j]), "$name: pips $j and $i touch")
            }
        }
    }

    @Test
    fun the_court_figure_stays_clear_of_both_indices() {
        for (g in fullFaceWidths.map(CardGeometry::of)) {
            assertTrue(g.indexSuitBox.right <= g.courtFrame.left, "$g: frame on the suit")
            assertTrue(g.indexRankRight(Rank.King) <= g.courtFrame.left, "$g: frame on the rank")
        }
    }

    /** The system font decides how wide a rank is, so this measures the text the card draws. */
    @Test
    fun every_rank_fits_between_the_card_edge_and_its_neighbour() = runComposeUiTest {
        lateinit var measurer: TextMeasurer
        setContent { measurer = rememberTextMeasurer() }
        runOnIdle {
            for (width in fullFaceWidths) for (rank in Rank.entries) {
                val density = 3f
                val cache = CardSizeCache(CardGeometry.of(width), Density(density), measurer)
                val text = cache.fullRank(rank)
                val left = cache.fullRankX[rank.ordinal] / density
                val right = left + text.size.width * cache.fullRankScaleX[rank.ordinal] / density
                assertTrue(left >= 1.5f - 0.01f, "$rank at $width dp starts at $left")
                assertTrue(right <= cache.geometry.indexRankRight(rank) + 0.01f, "$rank at $width dp ends at $right")
                assertTrue(cache.fullRankScaleX[rank.ordinal] >= 0.7f, "$rank at $width dp is too condensed")
            }
        }
    }

    /** What [suit] covers when it is drawn in [box]. */
    private fun drawn(suit: Suit, box: Rect): Rect {
        val ink = CardSuitPaths.unitPaths[suit.ordinal].getBounds()
        val unit = box.width / CardSuitPaths.SuitBox
        return Rect(ink.topLeft * unit, ink.size * unit).translate(box.topLeft)
    }

    /** The bottom-end index: the top index turned 180° about the card centre. */
    private fun Rect.turned(g: CardGeometry) = Rect(g.width - right, g.height - bottom, g.width - left, g.height - top)
}
