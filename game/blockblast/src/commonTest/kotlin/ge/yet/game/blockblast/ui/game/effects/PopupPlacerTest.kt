package ge.yet.game.blockblast.ui.game.effects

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
}
