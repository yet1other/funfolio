package ge.yet.game.uikit.game.cards

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The twelve original court figures and the three head glyphs: data, box, double-ended drawing and size budget. */
@OptIn(ExperimentalTestApi::class)
class CourtFiguresTest {
    private val courts = Rank.entries.filter { it.isCourt }.flatMap { r -> Suit.entries.map { CardFace(r, it) } }

    @Test
    fun there_are_twelve_distinct_figures_and_three_distinct_head_glyphs() {
        assertEquals(12, CourtFigures.figures.size)
        assertEquals(12, courts.map { CourtFigures.index(it.rank, it.suit) }.toSet().size)
        val drawings = CourtFigures.figures.map { figure -> figure.joinToString("|") { "${it.fill}${it.stroke}${it.width}${it.data}" } }
        assertEquals(12, drawings.toSet().size)
        assertEquals(3, listOf(Rank.Jack, Rank.Queen, Rank.King).map { CourtFigures.headGlyph(it) }.toSet().size)
    }

    @Test
    fun every_path_parses() = runComposeUiTest {
        val all = CourtFigures.figures.flatten().map { it.data } +
            listOf(Rank.Jack, Rank.Queen, Rank.King).map { CourtFigures.headGlyph(it) } +
            Suit.entries.map { CardSuitPaths.data(it) }
        for (data in all) {
            assertTrue(PathParser().parsePathString(data).toNodes().isNotEmpty(), data)
            val bounds = parseSvgPath(data).getBounds()
            assertTrue(bounds.width > 0f || bounds.height > 0f, "empty: $data")
        }
        assertEquals(CourtFigures.figures.map { it.size }, CourtFigures.unitPaths.map { it.size })
    }

    @Test
    fun each_figure_is_inside_its_box() = runComposeUiTest {
        val clip = CourtFigures.halfClip().getBounds()
        assertEquals(Rect(0f, 0f, CourtFigures.BoxWidth, CourtFigures.CutLeftY), clip)
        CourtFigures.figures.forEachIndexed { f, figure ->
            figure.forEachIndexed { l, layer ->
                val b = CourtFigures.unitPaths[f][l].getBounds()
                // Robes bleed up to 3 units past the sides and below the cut; the half-figure clip trims them.
                assertTrue(b.left >= -Bleed && b.right <= CourtFigures.BoxWidth + Bleed, "figure $f layer $l: $b")
                assertTrue(b.top >= 0f && b.bottom <= CourtFigures.BoxHeight, "figure $f layer $l: $b")
                assertTrue(b.overlaps(clip), "figure $f layer $l is outside the drawn half: $b")
                assertTrue(layer.width in 0f..9f, "figure $f layer $l width ${layer.width}")
            }
        }
        for (rank in listOf(Rank.Jack, Rank.Queen, Rank.King)) {
            val b = parseSvgPath(CourtFigures.headGlyph(rank)).getBounds()
            assertTrue(b.left >= 0f && b.top >= 0f && b.right <= 20f && b.bottom <= 20f, "$rank head glyph $b")
        }
    }

    @Test
    fun the_division_line_passes_through_the_centre() {
        val midY = (CourtFigures.CutLeftY + CourtFigures.CutRightY) / 2f
        assertEquals(CourtFigures.BoxHeight / 2f, midY)
    }

    @Test
    fun each_figure_is_double_ended() = runComposeUiTest {
        // Draw each court at 54 dp and 4 px/dp, and compare the figure box with itself turned 180°.
        val density = Density(4f)
        val geometry = CardGeometry.of(54f)
        val box = geometry.courtFigureBox
        val left = (box.left * 4).toInt()
        val top = (box.top * 4).toInt()
        val w = (box.width * 4).toInt()
        val h = (box.height * 4).toInt()
        val painter = PlayingCardPainter(TextMeasurer(androidx.compose.ui.text.font.createFontFamilyResolver(), density, LayoutDirection.Ltr))
        for (face in courts) {
            for (four in listOf(false, true)) {
                val bitmap = ImageBitmap(54 * 4, 76 * 4)
                CanvasDrawScope().draw(density, LayoutDirection.Ltr, Canvas(bitmap), Size(54f * 4, 76f * 4)) {
                    drawRect(Color.White)
                    drawPlayingCard(painter, face, 54.dp, CardStyle(fourColour = four, dark = true))
                }
                val pixels = IntArray(w * h)
                bitmap.readPixels(pixels, startX = left, startY = top, width = w, height = h)
                var different = 0
                for (y in 0 until h) for (x in 0 until w) {
                    if (!close(pixels[y * w + x], pixels[(h - 1 - y) * w + (w - 1 - x)])) different++
                }
                assertTrue(different <= w * h / 100, "$face four=$four: $different of ${w * h} pixels differ from the turned half")
            }
        }
    }

    @Test
    fun the_path_data_is_under_the_size_budget() {
        val sizes = CourtFigures.figures.map { figure -> figure.sumOf { it.data.length } }
        sizes.forEachIndexed { i, size -> assertTrue(size < 6_000, "figure $i: $size bytes") }
        assertTrue(sizes.sum() < 72_000, "all figures: ${sizes.sum()} bytes")
        for (rank in listOf(Rank.Jack, Rank.Queen, Rank.King)) {
            assertTrue(CourtFigures.headGlyph(rank).length < 300, "$rank head glyph")
        }
    }

    private fun close(a: Int, b: Int): Boolean =
        (0..2).all { abs(((a shr (it * 8)) and 0xFF) - ((b shr (it * 8)) and 0xFF)) <= 32 }

    private companion object {
        const val Bleed = 3f
    }
}
