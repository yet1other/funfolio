package ge.yet.game.poker.ui.board

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import ge.yet.game.uikit.theme.AnthropicNearBlack
import ge.yet.game.uikit.theme.DarkSurface
import ge.yet.game.uikit.theme.ErrorCrimson
import ge.yet.game.uikit.theme.Ivory
import ge.yet.game.uikit.theme.OliveGray
import ge.yet.game.uikit.theme.Parchment
import ge.yet.game.uikit.theme.TerracottaBrand
import ge.yet.game.uikit.theme.WarmSand
import ge.yet.game.uikit.theme.WarmSilver
import ge.yet.game.uikit.theme.contrastRatio
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Every contrast pair of the brief's table, with the shared `contrastRatio`, and every named mix's recipe. */
class PokerColorsTest {
    private val light = LightPokerColors
    private val dark = DarkPokerColors

    @Test
    fun every_contrast_pair_of_the_brief_holds() {
        val failures = mutableListOf<String>()
        fun pair(name: String, fg: Color, bg: Color, expected: Double) {
            val ratio = contrastRatio(fg, bg)
            // The brief rounds to two decimals; the ratio must be that value and pass 3:1 for marks.
            if (abs(ratio - expected) > 0.011 || ratio < 3f) failures += "$name: $ratio, brief $expected"
        }
        pair("Plate outline OliveGray on the WarmSand mat", light.plateOutline!!, light.mat, 5.27)
        pair("Plate text NearBlack on Ivory", light.text, light.plate, 17.50)
        pair("Plate text Ivory on DarkSurface", dark.text, dark.plate, 12.55)
        pair("Secondary OliveGray on Ivory", light.secondaryText, light.plate, 6.26)
        pair("Secondary WarmSilver on DarkSurface", dark.secondaryText, dark.plate, 5.95)
        pair("Pill text NearBlack on WarmSand", light.text, light.pill, 14.73)
        pair("Pill text NearBlack on the light tint", light.text, light.pillTint, 11.64)
        pair("Pill text Ivory on Dark400", dark.text, dark.pill, 10.82)
        pair("Pill text Ivory on the dark tint", dark.text, dark.pillTint, 7.92)
        pair("Card outline OliveGray on WarmSand", OliveGray, light.mat, 5.27)
        pair("Ivory card on Dark150", Ivory, dark.mat, 15.85)
        pair("Card back Terracotta on WarmSand", TerracottaBrand, light.mat, 3.12)
        pair("Card back Terracotta on Dark150", TerracottaBrand, dark.mat, 4.28)
        pair("MarkInkLight on WarmSand", light.mark, light.mat, 5.99)
        pair("MarkInkLight on Ivory", light.mark, light.plate, 7.12)
        pair("MarkInkDark on Dark150", dark.mark, dark.mat, 5.27)
        pair("MarkInkDark on DarkSurface", dark.mark, dark.plate, 4.17)
        pair("Dealer NearBlack on Ivory", light.dealerInk, light.dealerDisc, 17.50)
        pair("Dealer Ivory disc on DarkSurface", dark.dealerDisc, dark.plate, 12.55)
        pair("Slider thumb Terracotta on WarmSand", light.thumb, light.mat, 3.12)
        pair("Slider thumb MarkInkDark on Dark150", dark.thumb, dark.panel, 5.27)
        pair("RefusedLight on WarmSand", light.refused, light.mat, 7.11)
        pair("RefusedDark on Dark150", dark.refused, dark.mat, 4.74)
        pair("Row text NearBlack on Parchment", light.text, light.page, 16.72)
        pair("Row text WarmSilver on black", dark.secondaryText, dark.page, 9.44)
        assertTrue(failures.isEmpty(), failures.joinToString("\n"))
    }

    @Test
    fun the_tokens_are_the_ones_the_brief_names() {
        assertEquals(Parchment, light.page)
        assertEquals(Color.Black, dark.page)
        assertEquals(WarmSand, light.mat)
        assertEquals(PokerDark150, dark.mat)
        assertEquals(Ivory, light.plate)
        assertEquals(DarkSurface, dark.plate)
        assertEquals(OliveGray, light.plateOutline)
        assertEquals(null, dark.plateOutline)
        assertEquals(WarmSand, light.pill)
        assertEquals(PokerDark400, dark.pill)
        assertEquals(WarmSilver, dark.secondaryText)
        assertEquals(MarkInkLight, light.mark)
        assertEquals(MarkInkDark, dark.mark)
        assertEquals(RefusedLight, light.refused)
        assertEquals(RefusedDark, dark.refused)
        assertEquals(PillTintLight, light.pillTint)
        assertEquals(PillTintDark, dark.pillTint)
        assertEquals(AnthropicNearBlack, light.text)
    }

    @Test
    fun the_named_mixes_match_their_recipes() {
        assertMix(PokerDark150, DarkSurface, AnthropicNearBlack, 0.36f)
        assertMix(PillTintLight, TerracottaBrand, WarmSand, PillTintAmountLight)
        assertMix(PillTintDark, TerracottaBrand, PokerDark400, PillTintAmountDark)
        assertMix(MarkInkLight, AnthropicNearBlack, TerracottaBrand, 0.4f)
        assertMix(MarkInkDark, Ivory, TerracottaBrand, 0.15f)
        assertMix(RefusedLight, AnthropicNearBlack, ErrorCrimson, 0.3f)
        assertMix(RefusedDark, Ivory, ErrorCrimson, 0.3f)
    }

    /** [mixed] is [amount] of [ink] into [base], mixed in sRGB and rounded to 8 bits. */
    private fun assertMix(mixed: Color, ink: Color, base: Color, amount: Float) {
        val expected = ink.copy(alpha = amount).compositeOver(base)
        for ((channel, pair) in listOf("red" to (mixed.red to expected.red), "green" to (mixed.green to expected.green), "blue" to (mixed.blue to expected.blue))) {
            val (actual, wanted) = pair
            assertTrue(abs((actual * 255).roundToInt() - (wanted * 255).roundToInt()) <= 1, "$channel of $mixed, expected $expected")
        }
    }
}
