package ge.yet.game.uikit.game.cards

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import ge.yet.game.uikit.theme.AnthropicNearBlack
import ge.yet.game.uikit.theme.DarkSurface
import ge.yet.game.uikit.theme.FocusBlue
import ge.yet.game.uikit.theme.Ivory
import ge.yet.game.uikit.theme.OliveGray
import ge.yet.game.uikit.theme.TerracottaBrand
import ge.yet.game.uikit.theme.WarmSand
import ge.yet.game.uikit.theme.WarmSilver
import ge.yet.game.uikit.theme.contrastRatio
import ge.yet.game.uikit.theme.pieceColor
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The card rows of the brief's contrast table, with the shared `contrastRatio`, and every named mix. */
class CardFaceColorsTest {
    /** The dark mat (Dark150, a `:game:*` table token): 36% DarkSurface into NearBlack. */
    private val dark150 = Color(0xFF1E1E1C)

    @Test
    fun every_card_contrast_pair_of_the_brief_holds() {
        val c = CardFaceColors
        val failures = mutableListOf<String>()
        fun pair(name: String, fg: Color, bg: Color, expected: Double, minimum: Float) {
            val ratio = contrastRatio(fg, bg)
            if (abs(ratio - expected) > 0.011 || ratio < minimum) failures += "$name: $ratio, brief $expected"
        }
        pair("Card outline OliveGray on the WarmSand mat", c.Outline, WarmSand, 5.27, 3f)
        pair("Ivory card on the dark mat", c.Face, dark150, 15.85, 3f)
        pair("Rank NearBlack on Ivory", c.NearBlack, c.Face, 17.50, 4.5f)
        pair("Rank NearBlack on CardLast", c.NearBlack, c.CardLast, 13.83, 4.5f)
        pair("Crimson on Ivory", c.Crimson, c.Face, 5.72, 4.5f)
        pair("Crimson on CardLast", c.Crimson, c.CardLast, 4.52, 4.5f)
        pair("SuitBlue4 on Ivory", c.SuitBlue4, c.Face, 6.59, 4.5f)
        pair("SuitBlue4 on CardLast", c.SuitBlue4, c.CardLast, 5.21, 4.5f)
        pair("SuitGreen4 on Ivory", c.SuitGreen4, c.Face, 6.59, 4.5f)
        pair("SuitGreen4 on CardLast", c.SuitGreen4, c.CardLast, 5.21, 4.5f)
        pair("CourtOchre on Ivory", c.CourtOchre, c.Face, 4.35, 3f)
        pair("CourtOchre on CardLast", c.CourtOchre, c.CardLast, 3.44, 3f)
        pair("CourtBlue on Ivory", c.CourtBlue, c.Face, 4.49, 3f)
        pair("CourtBlue on CardLast", c.CourtBlue, c.CardLast, 3.55, 3f)
        pair("Back rule Ivory on Terracotta", c.BackRule, c.BackField, 3.70, 3f)
        pair("Slot OliveGray on WarmSand", c.SlotLight, WarmSand, 5.27, 3f)
        pair("Slot WarmSilver on Dark150", c.SlotDark, dark150, 7.51, 3f)
        assertTrue(failures.isEmpty(), failures.joinToString("\n"))
    }

    /** Overlapping cards are Ivory on Ivory in both themes: only the outline parts them. */
    @Test
    fun the_outline_parts_overlapping_cards() {
        for (face in listOf(CardFaceColors.Face, CardFaceColors.CardLast)) {
            assertTrue(contrastRatio(CardFaceColors.Outline, face) >= 3f, "outline on $face")
        }
    }

    @Test
    fun suit_ink_in_two_and_four_colours() {
        val c = CardFaceColors
        assertEquals(listOf(c.NearBlack, c.Crimson, c.Crimson, c.NearBlack), Suit.entries.map { c.suitInk(it, false) })
        assertEquals(listOf(c.NearBlack, c.Crimson, c.SuitBlue4, c.SuitGreen4), Suit.entries.map { c.suitInk(it, true) })
        // Each suit ink, the lowest of the court figure's outlines, holds 4.5:1 on both faces.
        for (four in listOf(false, true)) for (suit in Suit.entries) for (face in listOf(c.Face, c.CardLast)) {
            assertTrue(contrastRatio(c.suitInk(suit, four), face) >= 4.5f, "$suit four=$four on $face")
        }
    }

    @Test
    fun the_tokens_are_the_ones_the_brief_names() {
        val c = CardFaceColors
        assertEquals(Ivory, c.Face)
        assertEquals(Color(0xFFB53333), c.Crimson)
        assertEquals(AnthropicNearBlack, c.NearBlack)
        assertEquals(OliveGray, c.Outline)
        assertEquals(TerracottaBrand, c.BackField)
        assertEquals(Ivory.copy(alpha = 0.22f), c.BackLattice)
        assertEquals(AnthropicNearBlack.copy(alpha = 0.12f), c.DepthEdge)
        assertEquals(WarmSilver, c.slot(dark = true))
        assertEquals(OliveGray, c.slot(dark = false))
        assertEquals(c.CardLast, c.face(lastMoved = true))
        assertEquals(Color(0xFFD8A051), pieceColor(4))
        assertEquals(Color(0xFF6E7C5E), pieceColor(2))
    }

    @Test
    fun the_named_mixes_match_their_recipes() {
        assertMix(CardFaceColors.CardLast, TerracottaBrand, Ivory, CardFaceColors.CardLastAmount)
        assertMix(CardFaceColors.SuitBlue4, AnthropicNearBlack, FocusBlue, 0.45f)
        assertMix(CardFaceColors.SuitGreen4, AnthropicNearBlack, pieceColor(2), 0.30f)
        assertMix(CardFaceColors.CourtOchre, AnthropicNearBlack, pieceColor(4), 0.35f)
        assertMix(CardFaceColors.CourtBlue, AnthropicNearBlack, FocusBlue, 0.25f)
        assertMix(dark150, DarkSurface, AnthropicNearBlack, 0.36f)
    }

    /** [mixed] is [amount] of [ink] into [base], mixed in sRGB and rounded to 8 bits. */
    private fun assertMix(mixed: Color, ink: Color, base: Color, amount: Float) {
        val expected = ink.copy(alpha = amount).compositeOver(base)
        for ((channel, pair) in listOf(
            "red" to (mixed.red to expected.red),
            "green" to (mixed.green to expected.green),
            "blue" to (mixed.blue to expected.blue),
        )) {
            val (actual, wanted) = pair
            assertTrue(abs((actual * 255).roundToInt() - (wanted * 255).roundToInt()) <= 1, "$channel of $mixed, expected $expected")
        }
    }
}
