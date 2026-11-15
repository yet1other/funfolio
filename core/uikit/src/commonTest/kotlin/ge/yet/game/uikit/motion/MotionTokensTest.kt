package ge.yet.game.uikit.motion

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class MotionTokensTest {

    @Test
    fun every_token_has_a_reduced_motion_fallback() {
        assertEquals(10, MotionTokens.all.size)
        assertEquals(MotionTokens.all.size, MotionTokens.all.map { it.name }.toSet().size)
        MotionTokens.all.forEach { token ->
            when (val reduced = token.reduced) {
                is ReducedMotionFallback.Fade ->
                    assertTrue(reduced.durationMillis <= MaxReducedFadeMillis, "${token.name} fade too long")
                ReducedMotionFallback.Instant, ReducedMotionFallback.System -> Unit
            }
        }
    }

    @Test
    fun durations_match_the_board() {
        val expected = mapOf(
            "tap" to 80, "press-in" to 60, "snap" to 160, "drop" to 180, "clear" to 280,
            "merge" to 220, "combo" to 400, "game-over" to 1200, "pane-move" to 240, "sheet" to 320,
        )
        assertEquals(expected, MotionTokens.all.associate { it.name to it.durationMillis })
        assertEquals(900, MotionTokens.Combo.maxDurationMillis)
    }

    @Test
    fun only_the_platform_sheet_defers_to_the_system() {
        assertEquals(
            listOf("sheet"),
            MotionTokens.all.filter { it.reduced == ReducedMotionFallback.System }.map { it.name },
        )
    }

    @Test
    fun a_reduced_fade_cannot_exceed_150ms() {
        assertFailsWith<IllegalArgumentException> { ReducedMotionFallback.Fade(151) }
    }
}
