package ge.yet.game.backgammon.ui.board

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import ge.yet.game.uikit.theme.AnthropicNearBlack
import ge.yet.game.uikit.theme.DarkSurface
import ge.yet.game.uikit.theme.ErrorCrimson
import ge.yet.game.uikit.theme.Ivory
import ge.yet.game.uikit.theme.OliveGray
import ge.yet.game.uikit.theme.Parchment
import ge.yet.game.uikit.theme.RingWarm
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

/** Acceptance 2: every contrast pair of the brief's table, with the shared `contrastRatio`. */
class BackgammonColorsTest {
    private val light = LightBackgammonColors
    private val dark = DarkBackgammonColors
    private val black = Color.Black

    @Test
    fun every_contrast_pair_of_the_brief_holds() {
        val failures = mutableListOf<String>()
        fun pair(name: String, fg: Color, bg: Color, expected: Double) {
            val ratio = contrastRatio(fg, bg)
            // The brief rounds to two decimals; the ratio must reach that value.
            if (abs(ratio - expected) > 0.011 || ratio < 3f) failures += "$name: $ratio, brief $expected"
        }
        fun row(name: String, fg: Color, bgs: List<Color>, expected: List<Double>) =
            bgs.zip(expected).forEachIndexed { i, (bg, e) -> pair("$name #$i", fg, bg, e) }

        val lightPlain = listOf(light.field, light.pointA, light.pointB)
        val lightTint = listOf(light.fieldTint, light.pointATint, light.pointBTint)
        val darkPlain = listOf(dark.field, dark.pointA, dark.pointB)
        val darkTint = listOf(dark.fieldTint, dark.pointATint, dark.pointBTint)

        row("NearBlack outline or fill", AnthropicNearBlack, lightPlain, listOf(17.50, 14.73, 9.56))
        row("NearBlack on tint", AnthropicNearBlack, lightTint, listOf(13.50, 11.64, 8.14))
        row("Ivory checker, dark", dark.whiteFill, darkPlain, listOf(15.85, 12.55, 10.82))
        row("Ivory checker, dark tint", dark.whiteFill, darkTint, listOf(10.76, 8.82, 7.92))
        row("BgBlackDark", dark.blackFill, darkPlain, listOf(6.22, 4.93, 4.25))
        row("BgBlackDark on tint", dark.blackFill, darkTint, listOf(4.22, 3.46, 3.11))
        row("MarkInkLight", light.mark, lightPlain, listOf(7.12, 5.99, 3.89))
        row("MarkInkLight on tint", light.mark, lightTint, listOf(5.49, 4.74, 3.31))
        row("BgMarkDark", dark.mark, darkPlain, listOf(7.53, 5.96, 5.14))
        row("BgMarkDark on tint", dark.mark, darkTint, listOf(5.11, 4.19, 3.76))
        pair("Ring mark Ivory 55% on NearBlack", light.blackMark, light.blackFill, 5.91)
        pair("Ring mark NearBlack on BgBlackDark", dark.blackMark, dark.blackFill, 6.87)
        pair("Count NearBlack on Ivory", light.whiteCountInk, light.whiteFill, 17.50)
        pair("Count Ivory on NearBlack", light.blackCountInk, light.blackFill, 17.50)
        pair("Count NearBlack on BgBlackDark", dark.blackCountInk, dark.blackFill, 6.87)
        pair("Pips on Ivory", light.pip, light.die, 17.50)
        pair("Pips on a used die", light.pip, light.dieUsed, 11.80)
        pair("RefusedLight on B", light.refused, light.pointB, 4.61)
        pair("RefusedLight on Field", light.refused, light.field, 8.44)
        pair("RefusedDark on dark B", dark.refused, dark.pointB, 3.24)
        pair("RefusedDark on dark Field", dark.refused, dark.field, 4.74)
        pair("Row text NearBlack on Parchment", AnthropicNearBlack, Parchment, 16.72)
        pair("Row text OliveGray on Parchment", OliveGray, Parchment, 5.98)
        pair("Row text Ivory on black", Ivory, black, 19.93)
        pair("Row text WarmSilver on black", WarmSilver, black, 9.44)
        assertTrue(failures.isEmpty(), failures.joinToString("\n"))
    }

    @Test
    fun the_dot_mark_needs_sixty_percent() {
        assertTrue(contrastRatio(light.whiteMark, light.whiteFill) >= 4.5f)
        assertTrue(contrastRatio(AnthropicNearBlack.copy(alpha = 0.45f), Ivory) < 3f)
    }

    @Test
    fun the_named_mixes_match_their_recipes() {
        assertMix(BgDark150, DarkSurface, AnthropicNearBlack, 0.36f)
        assertMix(BgPointBLight, StoneGray, WarmSand, 0.45f)
        assertMix(BgBlackDark, WarmSilver, StoneGray, 0.6f)
        assertMix(MarkInkLight, AnthropicNearBlack, TerracottaBrand, 0.4f)
        assertMix(BgMarkDark, Ivory, TerracottaBrand, 0.4f)
        assertMix(TabActiveDark, Ivory, TerracottaBrand, 0.15f)
        assertMix(RefusedLight, AnthropicNearBlack, ErrorCrimson, 0.3f)
        assertMix(RefusedDark, Ivory, ErrorCrimson, 0.3f)
        assertMix(FieldTintLight, TerracottaBrand, Ivory, LastMoveTintLight)
        assertMix(PointATintLight, TerracottaBrand, WarmSand, LastMoveTintLight)
        assertMix(PointBTintLight, TerracottaBrand, BgPointBLight, LastMoveTintLight)
        assertMix(FieldTintDark, TerracottaBrand, BgDark150, LastMoveTintDark)
        assertMix(PointATintDark, TerracottaBrand, DarkSurface, LastMoveTintDark)
        assertMix(PointBTintDark, TerracottaBrand, BgDark400, LastMoveTintDark)
        assertEquals(RingWarm, light.dieUsed)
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
