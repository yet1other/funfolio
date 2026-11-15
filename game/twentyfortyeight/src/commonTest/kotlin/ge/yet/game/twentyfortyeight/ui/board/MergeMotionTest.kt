package ge.yet.game.twentyfortyeight.ui.board

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MergeMotionTest {
    @Test
    fun `merge source stretches along travel axis then squashes within bounds`() {
        val horizontal = mergeSourceVisual(progress = 0.4f, horizontalTravel = true)
        val vertical = mergeSourceVisual(progress = 0.4f, horizontalTravel = false)

        assertTrue(horizontal.scaleX > horizontal.scaleY)
        assertTrue(vertical.scaleY > vertical.scaleX)
        listOf(horizontal, vertical).forEach { visual ->
            assertTrue(visual.scaleX in 0.84f..1.10f)
            assertTrue(visual.scaleY in 0.84f..1.10f)
            assertTrue(visual.alpha in 0f..1f)
        }
        repeat(101) { step ->
            val progress = step / 100f
            listOf(
                mergeSourceVisual(progress, horizontalTravel = true),
                mergeSourceVisual(progress, horizontalTravel = false),
                mergeResultVisual(progress),
            ).forEach { visual ->
                assertTrue(visual.positionProgress in 0f..1f)
                assertTrue(visual.alpha in 0f..1f)
                assertTrue(visual.scaleX in 0.82f..1.10f)
                assertTrue(visual.scaleY in 0.82f..1.10f)
            }
        }
    }

    @Test
    fun `merge result appears as the slide lands and waits at the stamp start`() {
        val hidden = mergeResultVisual(0.2f)
        val landed = mergeResultVisual(1f)

        assertEquals(0f, hidden.alpha)
        assertEquals(1f, landed.alpha)
        assertEquals(MERGE_STAMP_START, landed.scaleX)
        assertEquals(MERGE_STAMP_START, landed.scaleY)
    }

    @Test
    fun `merge stamp goes 0_92 to 1_10 and settles at 1`() {
        assertEquals(0.92f, mergeStampScale(0f), absoluteTolerance = 0.001f)
        assertEquals(1.10f, mergeStampScale(0.4f), absoluteTolerance = 0.001f)
        assertEquals(1f, mergeStampScale(1f), absoluteTolerance = 0.001f)
        assertTrue((0..100).map { mergeStampScale(it / 100f) }.all { it in 0.92f..1.10f })
    }

    @Test
    fun `spawn fades in from 0_6 after the slide`() {
        assertEquals(0.6f to 0f, spawnEntrance(0f))
        assertEquals(1f to 1f, spawnEntrance(1f))
    }

    @Test
    fun `blocked nudge travels out and home`() {
        assertEquals(0f, nudgeOffset(0f))
        assertEquals(1f, nudgeOffset(0.4f), absoluteTolerance = 0.001f)
        assertEquals(0f, nudgeOffset(1f))
    }

    @Test
    fun `liquid bridge and halo are bounded and disappear after impact`() {
        val bridge = mergeEffectVisual(progress = 0.38f, enabled = true)
        val impact = mergeEffectVisual(progress = 0.58f, enabled = true)
        val finished = mergeEffectVisual(progress = 1f, enabled = true)

        assertTrue(bridge.bridgeAlpha in 0f..0.44f)
        assertTrue(bridge.bridgeWidthFraction in 0f..0.18f)
        assertTrue(impact.haloAlpha in 0f..0.35f)
        assertTrue(impact.haloRadiusFraction in 0f..0.72f)
        assertEquals(0f, finished.bridgeAlpha)
        assertEquals(0f, finished.haloAlpha)
    }

    @Test
    fun `reduced motion suppresses liquid geometry`() {
        assertEquals(
            MergeEffectVisual.Hidden,
            mergeEffectVisual(progress = 0.5f, enabled = false),
        )
    }
}
