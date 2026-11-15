package ge.yet.game.uikit.motion

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class RewardCurveTest {

    @Test
    fun squash_keeps_the_area() {
        listOf(Squash.horizontal(1.12f), Squash.horizontal(1.08f), Squash.vertical(1.1f), Squash.ofRatio(1.2f))
            .forEach { assertEquals(1f, it.area, 1e-5f, "area of $it") }
        assertEquals(0.893f, Squash.horizontal(1.12f).scaleY, 0.001f)
        assertEquals(0.926f, Squash.horizontal(1.08f).scaleY, 0.001f)
    }

    @Test
    fun squash_lerp_keeps_the_area_on_the_way() {
        val target = Squash.horizontal(1.12f)
        listOf(0f, 0.25f, 0.5f, 1f).forEach {
            assertEquals(1f, Squash.lerp(target, it).area, 1e-5f)
        }
        assertEquals(Squash.None, Squash.lerp(target, 0f))
        assertEquals(target.scaleX, Squash.lerp(target, 1f).scaleX, 1e-5f)
    }

    @Test
    fun squash_rejects_non_positive_scale() {
        assertFailsWith<IllegalArgumentException> { Squash.horizontal(0f) }
    }

    @Test
    fun curve_holds_then_peaks_then_settles_in_order() {
        listOf(400, 600, 900).forEach { total ->
            val peak = RewardCurve.peakMillis(total)
            assertTrue(RewardCurve.HoldMillis < peak && peak < total, "peak $peak for $total")
        }
        assertTrue(RewardCurve.HoldScale < 1f && RewardCurve.OvershootScale > 1f)
        // Too short a curve is stretched rather than producing out-of-order keyframes.
        assertEquals(RewardCurve.HoldMillis + 2, RewardCurve.totalMillisFor(10))
    }
}
