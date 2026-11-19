package ge.yet.game.dominoes.ui.table

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import ge.yet.game.uikit.theme.AnthropicNearBlack
import ge.yet.game.uikit.theme.DarkSurface
import ge.yet.game.uikit.theme.DarkWarm
import ge.yet.game.uikit.theme.ErrorCrimson
import ge.yet.game.uikit.theme.Ivory
import ge.yet.game.uikit.theme.OliveGray
import ge.yet.game.uikit.theme.Parchment
import ge.yet.game.uikit.theme.StoneGray
import ge.yet.game.uikit.theme.TerracottaBrand
import ge.yet.game.uikit.theme.WarmSand
import ge.yet.game.uikit.theme.WarmSilver
import ge.yet.game.uikit.theme.contrastRatio
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Acceptance 2: every contrast pair of the brief's table, with the shared `contrastRatio`, and every named mix. */
class DominoesColorsTest {
    private val light = LightDominoesColors
    private val dark = DarkDominoesColors

    @Test
    fun every_contrast_pair_of_the_brief_holds() {
        val failures = mutableListOf<String>()
        fun pair(name: String, fg: Color, bg: Color, expected: Double) {
            val ratio = contrastRatio(fg, bg)
            // The brief rounds to two decimals; the ratio must be that value and pass 3:1 for marks.
            if (abs(ratio - expected) > 0.011 || ratio < 3f) failures += "$name: $ratio, brief $expected"
        }
        pair("Tile outline DarkWarm on the WarmSand mat", light.faceOutline!!, light.mat, 8.71)
        pair("Ivory tile on the dark mat", dark.face, dark.mat, 15.85)
        pair("Pips on Ivory", light.pip, light.face, 17.50)
        pair("Pips on the light last tint", light.pip, light.lastTint, 13.50)
        pair("Pips on the dark last tint", dark.pip, dark.lastTint, 12.22)
        pair("Divider DarkWarm on Ivory", DarkWarm, light.face, 10.34)
        pair("Face-down OliveGray on WarmSand", light.faceDown, light.mat, 5.27)
        pair("Face-down StoneGray on Dark150", dark.faceDown, dark.mat, 4.57)
        pair("Slash Ivory on OliveGray", light.faceDownMark, light.faceDown, 6.26)
        pair("Slash NearBlack on StoneGray", dark.faceDownMark, dark.faceDown, 5.04)
        pair("MarkInkLight on WarmSand", light.mark, light.mat, 5.99)
        pair("MarkInkDark on Dark150", dark.mark, dark.mat, 5.27)
        pair("RefusedLight on WarmSand", light.refused, light.mat, 7.11)
        pair("RefusedDark on Dark150", dark.refused, dark.mat, 4.74)
        pair("Rail OliveGray on Parchment", light.railInk, light.page, 5.98)
        pair("Rail WarmSilver on black", dark.railInk, dark.page, 9.44)
        pair("Plate text NearBlack on Ivory", light.plateText, light.plate, 17.50)
        pair("Plate text Ivory on DarkSurface", dark.plateText, dark.plate, 12.55)
        pair("Secondary OliveGray on Ivory", light.secondaryText, light.plate, 6.26)
        pair("Secondary WarmSilver on DarkSurface", dark.secondaryText, dark.plate, 5.95)
        assertTrue(failures.isEmpty(), failures.joinToString("\n"))
    }

    @Test
    fun the_tokens_are_the_ones_the_brief_names() {
        assertEquals(Parchment, light.page)
        assertEquals(Color.Black, dark.page)
        assertEquals(WarmSand, light.mat)
        assertEquals(OliveGray, light.faceDown)
        assertEquals(StoneGray, dark.faceDown)
        assertEquals(WarmSilver, dark.railInk)
        assertEquals(DarkSurface, dark.plate)
        assertEquals(null, dark.faceOutline)
        assertEquals(DarkWarm.copy(alpha = 0.7f), light.divider)
    }

    @Test
    fun the_named_mixes_match_their_recipes() {
        assertMix(DominoesDark150, DarkSurface, AnthropicNearBlack, 0.36f)
        assertMix(TileLast, TerracottaBrand, Ivory, TileLastAmountLight)
        assertMix(TileLastDark, TerracottaBrand, Ivory, TileLastAmountDark)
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
