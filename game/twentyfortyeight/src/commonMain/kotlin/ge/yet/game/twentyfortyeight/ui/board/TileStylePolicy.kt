package ge.yet.game.twentyfortyeight.ui.board

import androidx.compose.ui.graphics.Color
import ge.yet.game.twentyfortyeight.domain.model.TileValue
import ge.yet.game.uikit.theme.AnthropicNearBlack
import ge.yet.game.uikit.theme.CoralAccent
import ge.yet.game.uikit.theme.DarkWarm
import ge.yet.game.uikit.theme.ErrorCrimson
import ge.yet.game.uikit.theme.FocusBlue
import ge.yet.game.uikit.theme.Ivory
import ge.yet.game.uikit.theme.PureWhite
import ge.yet.game.uikit.theme.RingWarm
import ge.yet.game.uikit.theme.TerracottaBrand
import ge.yet.game.uikit.theme.WarmSand
import kotlin.math.max

internal enum class TileTheme { Light, Dark }

internal data class TileStyle(
    val background: Color,
    val foreground: Color,
    /** The 2048 milestone ring, or null. */
    val outline: Color?,
    val insetMarkCount: Int,
    val textScale: Float,
    /** The pip rail: one pip per power of two, so rank reads without colour. */
    val pipCount: Int,
    /** From 128 up the tile carries the folio notch. */
    val notched: Boolean,
)

/**
 * Pressed Paper ledger tiles. Every step uses the shared palette, or one named
 * mix of it, and keeps its numeral at 4.5:1 or more. The colours are the same
 * in both themes, so the numerals keep their contrast on true black; only the
 * board around them changes.
 */
internal object TileStylePolicy {
    fun style(value: Long, theme: TileTheme): TileStyle {
        TileValue(value)
        val exponent = value.countTrailingZeroBits()
        val step = Ramp[exponent.coerceAtMost(MILESTONE_EXPONENT)] ?: BeyondMilestone
        return TileStyle(
            background = step.background,
            foreground = step.foreground,
            outline = if (exponent == MILESTONE_EXPONENT) CoralAccent else null,
            insetMarkCount = insetMarkCount(exponent),
            textScale = textScale(value.toString().length),
            pipCount = exponent.coerceAtMost(MAX_PIPS),
            notched = exponent >= NOTCH_EXPONENT,
        )
    }

    fun textScale(digits: Int): Float {
        require(digits > 0) { "Tile digit count must be positive: $digits" }
        return when (digits) {
            in 1..3 -> 1f
            4 -> 0.86f
            5 -> 0.74f
            6 -> 0.64f
            else -> max(MIN_TEXT_SCALE, 0.64f - (digits - 6) * 0.08f)
        }
    }

    private fun insetMarkCount(exponent: Int): Int = when (exponent) {
        in 18..21 -> 1
        in 22..25 -> 2
        in 26..Int.MAX_VALUE -> 3
        else -> 0
    }

    private data class Step(val background: Color, val foreground: Color)

    /**
     * Olive mixed 85% with NearBlack 15%, in sRGB. Plain Olive (#6E7C5E) reaches
     * only about 4.4:1 with either ink, so the 128 step is one shade deeper.
     */
    val OliveDeep = Color(0xFF616C53)

    private val Ramp: Map<Int, Step> = mapOf(
        1 to Step(WarmSand, AnthropicNearBlack),        // 2
        2 to Step(RingWarm, AnthropicNearBlack),        // 4
        3 to Step(Color(0xFFD8A051), AnthropicNearBlack), // 8 · Ochre
        4 to Step(CoralAccent, AnthropicNearBlack),     // 16
        5 to Step(TerracottaBrand, AnthropicNearBlack), // 32 · white would be only 3.9:1
        6 to Step(ErrorCrimson, PureWhite),             // 64
        7 to Step(OliveDeep, Ivory),                    // 128
        8 to Step(FocusBlue, AnthropicNearBlack),       // 256
        9 to Step(DarkWarm, Ivory),                     // 512
        10 to Step(AnthropicNearBlack, CoralAccent),    // 1024
        11 to Step(AnthropicNearBlack, Ivory),          // 2048, with the Coral ring
    )
    private val BeyondMilestone = Step(AnthropicNearBlack, Ivory)

    const val MILESTONE_EXPONENT = 11
    const val NOTCH_EXPONENT = 7
    const val MAX_PIPS = 17
    private const val MIN_TEXT_SCALE = 0.50f
}
