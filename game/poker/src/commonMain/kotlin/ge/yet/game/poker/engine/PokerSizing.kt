package ge.yet.game.poker.engine

import ge.yet.game.poker.domain.model.ActionOptions
import ge.yet.game.poker.domain.model.PokerSetup
import kotlin.math.roundToInt

/** The raise panel's presets (brief "Raise panel"). */
internal enum class RaisePreset { MIN, HALF_POT, POT, ALL_IN }

/**
 * Raise sizes for the raise panel and the AI. The slider runs from the minimum raise to
 * all-in in steps of the big blind and snaps to the presets. A pot-sized raise puts in the pot
 * after the call: "raise to" = the street's bet + (pot + call).
 */
internal object PokerSizing {
    private const val STEP = PokerSetup.BIG_BLIND

    /** "Raise to" for a raise of [fraction] of the pot after the call, clamped to the legal range. */
    fun potFraction(options: ActionOptions, fraction: Float): Int {
        val raw = options.currentBet + ((options.pot + options.toCall) * fraction).roundToInt()
        return raw.coerceIn(options.minRaiseTo, options.maxRaiseTo)
    }

    fun preset(options: ActionOptions, preset: RaisePreset): Int = when (preset) {
        RaisePreset.MIN -> options.minRaiseTo
        RaisePreset.HALF_POT -> potFraction(options, 0.5f)
        RaisePreset.POT -> potFraction(options, 1f)
        RaisePreset.ALL_IN -> options.maxRaiseTo
    }

    /** Every value the slider can stop at: the minimum, each big blind above it, the presets and all-in. */
    fun steps(options: ActionOptions): List<Int> {
        if (!options.canRaise) return emptyList()
        val values = sortedSetOf(options.minRaiseTo, options.maxRaiseTo)
        var value = options.minRaiseTo + STEP
        while (value < options.maxRaiseTo) {
            values += value
            value += STEP
        }
        RaisePreset.entries.forEach { values += preset(options, it) }
        return values.toList()
    }

    /** The slider stop nearest to [value] (on a tie, the lower one). */
    fun snap(options: ActionOptions, value: Int): Int {
        val steps = steps(options)
        if (steps.isEmpty()) return value
        return steps.minWith(compareBy<Int> { kotlin.math.abs(it - value) }.thenBy { it })
    }

    /** A rounded "raise to" for the AI: to a multiple of 10, inside the legal range. */
    fun round(options: ActionOptions, amount: Int): Int {
        val rounded = ((amount + 5) / 10) * 10
        return rounded.coerceIn(options.minRaiseTo, options.maxRaiseTo)
    }
}
