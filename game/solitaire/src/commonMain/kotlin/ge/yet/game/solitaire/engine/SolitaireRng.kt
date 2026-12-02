package ge.yet.game.solitaire.engine

/**
 * The game's own seeded generator for the shuffle: SplitMix64 over one Long. The same seed
 * gives the same deal on Android and iOS (pure Long arithmetic).
 */
internal object SolitaireRng {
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

    /** [items] shuffled by Fisher–Yates from the start state [seed]. */
    fun <T> shuffle(items: List<T>, seed: Long): List<T> {
        val result = items.toMutableList()
        var current = seed
        for (index in result.lastIndex downTo 1) {
            val (pick, next) = nextInt(current, index + 1)
            current = next
            val swap = result[index]
            result[index] = result[pick]
            result[pick] = swap
        }
        return result
    }

    /** One step of a seed stream (the deal-bank generator's candidates). */
    fun next(state: Long): Pair<Long, Long> {
        val current = state + GOLDEN_GAMMA
        return mix(current) to current
    }

    private fun mix(value: Long): Long {
        var z = value
        z = (z xor (z ushr 30)) * -4658895280553007687L // 0xBF58476D1CE4E5B9
        z = (z xor (z ushr 27)) * -7723592293110705685L // 0x94D049BB133111EB
        return z xor (z ushr 31)
    }

    private const val GOLDEN_GAMMA = -7046029254386353131L // 0x9E3779B97F4A7C15
}
