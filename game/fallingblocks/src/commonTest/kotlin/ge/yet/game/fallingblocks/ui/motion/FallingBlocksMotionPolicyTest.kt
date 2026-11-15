package ge.yet.game.fallingblocks.ui.motion

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FallingBlocksMotionPolicyTest {
    @Test
    fun `normal motion keeps spatial feedback`() {
        val policy = fallingBlocksMotionPolicy(reducedMotion = false)

        assertTrue(policy.spatialMotionEnabled)
        // Pressed Paper Motion board.
        assertEquals(60, policy.moveDurationMillis)
        assertEquals(60, policy.rotateDurationMillis)
        assertEquals(60, policy.lockDurationMillis)
        assertEquals(1_200, policy.gameOverDurationMillis)
        assertEquals(150, policy.hardDropBeamDurationMillis)
        assertEquals(150, policy.hardDropImpactDurationMillis)
        assertEquals(180, policy.lineClearFlashDurationMillis)
        assertEquals(280, policy.lineClearCollapseDurationMillis)
        assertEquals(600, policy.levelDurationMillis)
    }

    @Test
    fun `reduced motion removes translation and keeps short opacity feedback`() {
        val policy = fallingBlocksMotionPolicy(reducedMotion = true)

        assertFalse(policy.spatialMotionEnabled)
        assertEquals(0, policy.moveDurationMillis)
        assertEquals(72, policy.opacityDurationMillis)
        assertEquals(0, policy.hardDropBeamDurationMillis)
        assertEquals(80, policy.hardDropImpactDurationMillis)
        assertEquals(90, policy.lineClearFlashDurationMillis)
        assertEquals(0, policy.lineClearCollapseDurationMillis)
    }
}
