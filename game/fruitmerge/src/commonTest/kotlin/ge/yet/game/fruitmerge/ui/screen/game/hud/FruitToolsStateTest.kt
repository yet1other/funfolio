package ge.yet.game.fruitmerge.ui.screen.game.hud

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FruitToolsStateTest {
    private val ready = FruitToolsState(
        freeClears = 1,
        freeShakes = 1,
        paidActionsAvailable = true,
        hasBodies = true,
        isTargeting = false,
        shakeStepsRemaining = 0,
    )

    @Test
    fun both_tools_work_with_free_charges_and_fruit_in_the_crate() {
        assertTrue(ready.clearEnabled)
        assertTrue(ready.shakeEnabled)
    }

    @Test
    fun an_empty_crate_disables_both_tools() {
        val empty = ready.copy(hasBodies = false)

        assertFalse(empty.clearEnabled)
        assertFalse(empty.shakeEnabled)
    }

    @Test
    fun spent_tools_stay_off_while_ads_are_unreachable() {
        val spent = ready.copy(freeClears = 0, freeShakes = 0, paidActionsAvailable = false)

        assertFalse(spent.clearEnabled)
        assertFalse(spent.shakeEnabled)
        assertTrue(spent.copy(paidActionsAvailable = true).clearEnabled)
    }

    @Test
    fun targeting_keeps_the_bomb_as_cancel_and_blocks_the_shake() {
        val targeting = ready.copy(isTargeting = true, hasBodies = false, freeClears = 0, paidActionsAvailable = false)

        assertTrue(targeting.clearEnabled)
        assertFalse(targeting.shakeEnabled)
    }

    @Test
    fun a_running_shake_cannot_be_restarted() {
        val shaking = ready.copy(shakeStepsRemaining = 3)

        assertTrue(shaking.isShaking)
        assertFalse(shaking.shakeEnabled)
    }
}
