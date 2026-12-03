package ge.yet.game.solitaire.ui.table

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import ge.yet.game.uikit.game.cards.CardFaceColors
import ge.yet.game.uikit.theme.AnthropicNearBlack
import ge.yet.game.uikit.theme.DarkSurface
import ge.yet.game.uikit.theme.ErrorCrimson
import ge.yet.game.uikit.theme.Ivory
import ge.yet.game.uikit.theme.TerracottaBrand
import ge.yet.game.uikit.theme.contrastRatio
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertTrue

/** Acceptance 3: the table's contrast pairs of the brief, with the shared `contrastRatio`, and every named mix. */
class SolitaireColorsTest {
    private val light = LightSolitaireColors
    private val dark = DarkSolitaireColors

    @Test
    fun every_table_contrast_pair_of_the_brief_holds() {
        val failures = mutableListOf<String>()
        fun pair(name: String, fg: Color, bg: Color, expected: Double) {
            val ratio = contrastRatio(fg, bg)
            // The brief rounds to two decimals; marks and card edges need 3:1.
            if (abs(ratio - expected) > 0.011 || ratio < 3f) failures += "$name: $ratio, brief $expected"
        }
        pair("Card outline and slots OliveGray on WarmSand", light.slot, light.mat, 5.27)
        pair("Ivory card on the dark mat", Ivory, dark.mat, 15.85)
        pair("Slots WarmSilver on the dark mat", dark.slot, dark.mat, 7.51)
        pair("MarkInkLight on WarmSand", light.mark, light.mat, 5.99)
        pair("MarkInkLight on Ivory", light.mark, Ivory, 7.12)
        pair("MarkInkLight on CardLast", light.mark, CardFaceColors.CardLast, 5.63)
        pair("MarkInkDark on the dark mat", dark.mark, dark.mat, 5.27)
        pair("MarkInkDark on Ivory", dark.mark, Ivory, 3.01)
        pair("RefusedLight on Ivory", light.refused, Ivory, 8.44)
        pair("RefusedLight on WarmSand", light.refused, light.mat, 7.11)
        pair("RefusedDark on the dark mat", dark.refused, dark.mat, 4.74)
        pair("Text on Parchment", light.text, light.page, 16.72)
        pair("Secondary text on black", dark.secondaryText, dark.page, 9.44)
        assertTrue(failures.isEmpty(), failures.joinToString("\n"))
    }

    @Test
    fun the_named_mixes_match_their_recipes() {
        assertMix(SolitaireDark150, DarkSurface, AnthropicNearBlack, 0.36f)
        assertMix(MarkInkLight, AnthropicNearBlack, TerracottaBrand, 0.4f)
        assertMix(MarkInkDark, Ivory, TerracottaBrand, 0.15f)
        assertMix(RefusedLight, AnthropicNearBlack, ErrorCrimson, 0.3f)
        assertMix(RefusedDark, Ivory, ErrorCrimson, 0.3f)
    }

    /** [mixed] is [amount] of [ink] into [base], mixed in sRGB and rounded to 8 bits. */
    private fun assertMix(mixed: Color, ink: Color, base: Color, amount: Float) {
        val expected = ink.copy(alpha = amount).compositeOver(base)
        for ((actual, wanted) in listOf(mixed.red to expected.red, mixed.green to expected.green, mixed.blue to expected.blue)) {
            assertTrue(abs((actual * 255).roundToInt() - (wanted * 255).roundToInt()) <= 1, "$mixed, expected $expected")
        }
    }
}
