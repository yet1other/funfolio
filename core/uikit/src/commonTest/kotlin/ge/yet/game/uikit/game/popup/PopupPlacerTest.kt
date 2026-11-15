package ge.yet.game.uikit.game.popup

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PopupPlacerTest {
    private val bounds = Rect(0f, 0f, 400f, 400f)
    private val size = Size(120f, 40f)
    private val gap = 6f

    @Test
    fun `popups from the same spot do not overlap`() {
        val placer = PopupPlacer()
        val anchor = Offset(200f, 200f)
        val combo = placer.place("combo", size, anchor, PopupBias.Above, bounds, gap)
        val praise = placer.place("praise", size, anchor, PopupBias.Center, bounds, gap)
        val score = placer.place("score", Size(60f, 30f), anchor, PopupBias.Center, bounds, gap)

        assertFalse(combo.overlaps(praise))
        assertFalse(combo.overlaps(score))
        assertFalse(praise.overlaps(score))
    }

    @Test
    fun `free popup stays centred on its anchor`() {
        val placer = PopupPlacer()
        val rect = placer.place("a", size, Offset(100f, 300f), PopupBias.Center, bounds, gap)
        assertEquals(Offset(100f, 300f), rect.center)
    }

    @Test
    fun `popups near the edge are clamped inside the grid`() {
        val placer = PopupPlacer()
        val rect = placer.place("a", size, Offset(5f, 5f), PopupBias.Above, bounds, gap)
        assertTrue(rect.left >= bounds.left && rect.top >= bounds.top)
        assertTrue(rect.right <= bounds.right && rect.bottom <= bounds.bottom)
    }

    @Test
    fun `placement is stable until released`() {
        val placer = PopupPlacer()
        val first = placer.place("a", size, Offset(200f, 200f), PopupBias.Center, bounds, gap)
        placer.place("b", size, Offset(200f, 200f), PopupBias.Center, bounds, gap)
        assertEquals(first, placer.place("a", size, Offset(200f, 200f), PopupBias.Center, bounds, gap))

        placer.release("a")
        val again = placer.place("c", size, Offset(200f, 200f), PopupBias.Center, bounds, gap)
        assertEquals(first, again)
    }

    @Test
    fun `bounds keep popups 8 dp inside the grid`() {
        val inner = popupBounds(bounds, inset = 8f)
        assertEquals(Rect(8f, 8f, 392f, 392f), inner)
        val rect = PopupPlacer().place("a", size, Offset(0f, 0f), PopupBias.Center, inner, gap)
        assertTrue(rect.left >= 8f && rect.top >= 8f)
    }

    @Test
    fun `on a fold popups stay inside the pane that holds the grid`() {
        // The grid spans a vertical hinge at x = 200; the board's pane is the left one.
        val pane = Rect(0f, 0f, 190f, 400f)
        val inner = popupBounds(bounds, inset = 8f, pane = pane)
        assertEquals(Rect(8f, 8f, 190f, 392f), inner)
        val rect = PopupPlacer().place("a", size, Offset(200f, 200f), PopupBias.Center, inner, gap)
        assertTrue(rect.right <= pane.right, "popup crossed the hinge: $rect")
    }

    @Test
    fun `an inset larger than the grid collapses to its centre`() {
        val inner = popupBounds(Rect(0f, 0f, 10f, 10f), inset = 8f)
        assertEquals(Offset(5f, 5f), inner.center)
        assertTrue(inner.width >= 0f && inner.height >= 0f)
    }

    @Test
    fun `tiers grow and only XL punches the board`() {
        val tiers = PopupTier.entries
        assertEquals(tiers.sortedBy { it.fontSize.value }, tiers)
        assertEquals(tiers.sortedBy { it.durationMillis }, tiers)
        assertTrue(tiers.all { it.particles <= 24 })
        assertEquals(listOf(PopupTier.XL), tiers.filter { it.punch.value > 0f })
        assertFalse(PopupTier.S.serif)
    }
}
