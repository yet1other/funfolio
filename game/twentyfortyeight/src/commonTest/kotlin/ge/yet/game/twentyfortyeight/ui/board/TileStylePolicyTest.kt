package ge.yet.game.twentyfortyeight.ui.board

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class TileStylePolicyTest {
    @Test
    fun `the ramp uses only the shared palette in both themes`() {
        val expected = mapOf(
            1 to (0xFFE8E6DCu to WARM_INK), // WarmSand
            2 to (0xFFD1CFC5u to WARM_INK), // RingWarm
            3 to (0xFFD8A051u to WARM_INK), // Ochre
            4 to (0xFFD97757u to WARM_INK), // Coral
            5 to (0xFFC96442u to WARM_INK), // Terracotta
            6 to (0xFFB53333u to WHITE),    // Crimson
            7 to (0xFF616C53u to IVORY),    // Olive 85% + NearBlack 15%
            8 to (0xFF3898ECu to WARM_INK), // FocusBlue
            9 to (0xFF3D3D3Au to IVORY),    // DarkWarm
            10 to (0xFF141413u to CORAL),   // NearBlack / Coral
            11 to (0xFF141413u to IVORY),   // NearBlack / Ivory
        )
        TileTheme.entries.forEach { theme ->
            expected.forEach { (exponent, colors) ->
                val style = TileStylePolicy.style(1L shl exponent, theme)
                assertArgb(colors.first, style.background, "$theme background 2^$exponent")
                assertArgb(colors.second, style.foreground, "$theme numeral 2^$exponent")
            }
        }
    }

    @Test
    fun `every legal tile value meets WCAG AA contrast in both themes`() {
        TileTheme.entries.forEach { theme ->
            (1..62).forEach { exponent ->
                val value = 1L shl exponent
                val style = TileStylePolicy.style(value, theme)
                val ratio = contrastRatio(style.foreground, style.background)
                assertTrue(
                    ratio >= MIN_TEXT_CONTRAST,
                    "theme=$theme value=$value contrast=$ratio",
                )
            }
        }
    }

    @Test
    fun `olive deep is the named mix of olive and near black`() {
        val olive = Color(0xFF6E7C5E)
        val ink = Color(0xFF141413)
        fun mix(a: Float, b: Float) = a * 0.85f + b * 0.15f
        val expected = Color(mix(olive.red, ink.red), mix(olive.green, ink.green), mix(olive.blue, ink.blue))
        val actual = TileStylePolicy.OliveDeep
        assertTrue(kotlin.math.abs(expected.red - actual.red) <= 1.5f / 255f)
        assertTrue(kotlin.math.abs(expected.green - actual.green) <= 1.5f / 255f)
        assertTrue(kotlin.math.abs(expected.blue - actual.blue) <= 1.5f / 255f)
    }

    @Test
    fun `the pip rail counts the power of two and the notch starts at 128`() {
        assertEquals(1, TileStylePolicy.style(2L, TileTheme.Light).pipCount)
        assertEquals(9, TileStylePolicy.style(512L, TileTheme.Light).pipCount)
        assertEquals(TileStylePolicy.MAX_PIPS, TileStylePolicy.style(1L shl 40, TileTheme.Light).pipCount)
        assertFalse(TileStylePolicy.style(64L, TileTheme.Light).notched)
        assertTrue(TileStylePolicy.style(128L, TileTheme.Light).notched)
        assertTrue(TileStylePolicy.style(2048L, TileTheme.Dark).notched)
    }

    @Test
    fun `only the 2048 milestone carries the coral ring`() {
        assertArgb(CORAL, assertNotNull(TileStylePolicy.style(2048L, TileTheme.Light).outline), "ring")
        assertEquals(null, TileStylePolicy.style(1024L, TileTheme.Light).outline)
        assertEquals(null, TileStylePolicy.style(4096L, TileTheme.Dark).outline)
    }

    @Test
    fun `text scale fits one through eight digits with an accessible floor`() {
        val expected = listOf(1f, 1f, 1f, 0.86f, 0.74f, 0.64f, 0.56f, 0.50f)

        assertEquals(expected, (1..8).map(TileStylePolicy::textScale))
        assertEquals(0.50f, TileStylePolicy.textScale(20))
        assertFailsWith<IllegalArgumentException> { TileStylePolicy.textScale(0) }
    }

    @Test
    fun `values above the milestone keep one colour and add bounded inset marks`() {
        val exponent17 = TileStylePolicy.style(1L shl 17, TileTheme.Light)
        val exponent18 = TileStylePolicy.style(1L shl 18, TileTheme.Light)
        val exponent22 = TileStylePolicy.style(1L shl 22, TileTheme.Light)
        val exponent26 = TileStylePolicy.style(1L shl 26, TileTheme.Light)

        assertEquals(exponent17.background.toArgb(), exponent18.background.toArgb())
        assertEquals(1, exponent18.insetMarkCount)
        assertEquals(2, exponent22.insetMarkCount)
        assertEquals(3, exponent26.insetMarkCount)
    }

    @Test
    fun `style rejects values outside the engine tile domain`() {
        listOf(0L, 3L, -2L).forEach { invalid ->
            assertFailsWith<IllegalArgumentException> {
                TileStylePolicy.style(invalid, TileTheme.Light)
            }
        }
    }

    private fun assertArgb(expected: UInt, actual: Color, message: String) {
        assertEquals(expected.toInt(), actual.toArgb(), message)
    }

    /** Independent WCAG sRGB relative-luminance implementation used only by this test. */
    private fun contrastRatio(first: Color, second: Color): Double {
        val firstLuminance = relativeLuminance(first.toArgb())
        val secondLuminance = relativeLuminance(second.toArgb())
        val lighter = max(firstLuminance, secondLuminance)
        val darker = min(firstLuminance, secondLuminance)
        return (lighter + 0.05) / (darker + 0.05)
    }

    private fun relativeLuminance(argb: Int): Double =
        0.2126 * linearChannel(argb ushr 16 and 0xFF) +
            0.7152 * linearChannel(argb ushr 8 and 0xFF) +
            0.0722 * linearChannel(argb and 0xFF)

    private fun linearChannel(channel: Int): Double {
        val srgb = channel / 255.0
        return if (srgb <= 0.04045) srgb / 12.92 else ((srgb + 0.055) / 1.055).pow(2.4)
    }

    private companion object {
        const val MIN_TEXT_CONTRAST = 4.5
        const val WARM_INK = 0xFF141413u
        const val IVORY = 0xFFFAF9F5u
        const val WHITE = 0xFFFFFFFFu
        const val CORAL = 0xFFD97757u
    }
}
