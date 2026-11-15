package ge.yet.game.uikit.theme

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Contrast pairs from the Tokens board, checked against WCAG 2.x. */
class ContrastTest {

    private val trueBlack = Color(0xFF000000)

    private fun assertAtLeast(min: Float, fg: Color, bg: Color, pair: String) {
        val ratio = contrastRatio(fg, bg)
        assertTrue(ratio >= min, "$pair: expected >= $min:1, was $ratio:1")
    }

    @Test
    fun body_text_pairs_meet_aa() {
        assertAtLeast(4.5f, AnthropicNearBlack, Parchment, "ink on Parchment")
        assertAtLeast(4.5f, OliveGray, Parchment, "OliveGray on Parchment")
        assertAtLeast(4.5f, CoralAccent, trueBlack, "Coral on true black")
        assertAtLeast(4.5f, WarmSilver, trueBlack, "WarmSilver on true black")
        assertAtLeast(4.5f, Ivory, trueBlack, "Ivory on true black")
    }

    @Test
    fun pressed_primary_carries_white_label_at_aa() {
        assertAtLeast(4.5f, PureWhite, PrimaryPressed, "white on PrimaryPressed")
    }

    /**
     * White on Terracotta measures about 3.9:1, not the 5.0:1 the board lists.
     * That passes AA for large text and UI marks only (3:1), so a 15 sp label on a
     * Terracotta button is below AA. Kept as sourced until the owner decides.
     */
    @Test
    fun white_on_terracotta_meets_large_text_only() {
        assertAtLeast(3f, PureWhite, TerracottaBrand, "white on Terracotta")
        assertTrue(contrastRatio(PureWhite, TerracottaBrand) < 4.5f)
    }

    @Test
    fun tertiary_text_is_large_or_icon_only() {
        assertAtLeast(3f, StoneGray, Parchment, "StoneGray on Parchment")
        assertAtLeast(3f, TerracottaBrand, trueBlack, "Terracotta on true black")
    }

    @Test
    fun ratio_is_symmetric_and_bounded() {
        assertEquals(21f, contrastRatio(Color.White, Color.Black), 0.01f)
        assertEquals(1f, contrastRatio(Parchment, Parchment), 0.001f)
        assertEquals(contrastRatio(OliveGray, Parchment), contrastRatio(Parchment, OliveGray), 0.001f)
    }
}
