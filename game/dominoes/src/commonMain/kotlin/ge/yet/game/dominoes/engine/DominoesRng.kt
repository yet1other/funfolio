package ge.yet.game.dominoes.engine

/**
 * The game's own seeded generator for the shuffle: a pure SplitMix64 step over one Long, so
 * the whole generator is its state. A saved match deals exactly the same later rounds after a
 * resume.
 */
internal object DominoesRng {
    /** A well-mixed starting state from any seed (a test's seed may be as small as 1). */
    fun seed(seed: Long): Long = mix(seed xor SEED_SALT)

    /** A uniform value in 0 until [bound] (1..2^31) and the next state; unbiased by rejection. */
    fun nextInt(state: Long, bound: Int): Pair<Int, Long> {
        require(bound > 0)
        val limit = (1L shl 32) / bound * bound
        var current = state
        while (true) {
            current += GOLDEN_GAMMA
            val bits = mix(current) ushr 32
            if (bits < limit) return (bits % bound).toInt() to current
        }
    }

    /** [items] shuffled by Fisher–Yates, and the next state. */
    fun <T> shuffle(items: List<T>, state: Long): Pair<List<T>, Long> {
        val result = items.toMutableList()
        var current = state
        for (index in result.lastIndex downTo 1) {
            val (pick, next) = nextInt(current, index + 1)
            current = next
            val swap = result[index]
            result[index] = result[pick]
            result[pick] = swap
        }
        return result to current
    }

    private fun mix(value: Long): Long {
        var z = value
        z = (z xor (z ushr 30)) * -4658895280553007687L // 0xBF58476D1CE4E5B9
        z = (z xor (z ushr 27)) * -7723592293110705685L // 0x94D049BB133111EB
        return z xor (z ushr 31)
    }

    private const val GOLDEN_GAMMA = -7046029254386353131L // 0x9E3779B97F4A7C15
    private const val SEED_SALT = 0x0D0E_0A11_E5L
}
