package ge.yet.game.backgammon.engine

/**
 * The game's own seeded dice generator (wildbg's `dice_gen.rs` is not ported).
 * It is a pure SplitMix64 step over a single Long, so the whole generator is its
 * [state]: a saved game rolls exactly the same dice after a resume.
 */
internal object BackgammonDiceRng {
    /** One die (1..6) and the next state; unbiased by rejection. */
    fun nextDie(state: Long): Pair<Int, Long> {
        var current = state
        while (true) {
            current += GOLDEN_GAMMA
            val bits = (mix(current) ushr 32) // 32 uniform bits, non-negative
            if (bits < LIMIT) return (bits % 6).toInt() + 1 to current
        }
    }

    /** Two dice and the next state. */
    fun nextRoll(state: Long): Triple<Int, Int, Long> {
        val (first, afterFirst) = nextDie(state)
        val (second, afterSecond) = nextDie(afterFirst)
        return Triple(first, second, afterSecond)
    }

    /** A well-mixed starting state from any seed (the seed itself may be small, like a test's 1). */
    fun seed(seed: Long): Long = mix(seed xor 0x5DEECE66DL)

    private fun mix(value: Long): Long {
        var z = value
        z = (z xor (z ushr 30)) * -4658895280553007687L // 0xBF58476D1CE4E5B9
        z = (z xor (z ushr 27)) * -7723592293110705685L // 0x94D049BB133111EB
        return z xor (z ushr 31)
    }

    private const val GOLDEN_GAMMA = -7046029254386353131L // 0x9E3779B97F4A7C15

    /** The largest multiple of 6 not above 2^32: values at or above it are rejected. */
    private const val LIMIT = (1L shl 32) / 6 * 6
}
