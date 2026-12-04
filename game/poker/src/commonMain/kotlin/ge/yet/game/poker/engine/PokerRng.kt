package ge.yet.game.poker.engine

/**
 * The game's own seeded generator: a pure SplitMix64 step over one Long, so the whole
 * generator is its state. The table keeps the state ([ge.yet.game.poker.domain.model.PokerTable.rngState])
 * and draws one seed per hand; the hand's deck is a Fisher–Yates shuffle from that seed. A
 * resumed table deals exactly the same later hands.
 */
internal object PokerRng {
    /** A well-mixed starting state from any seed (a test's seed may be as small as 1). */
    fun seed(seed: Long): Long = mix(seed xor SEED_SALT)

    /** A 64-bit value and the next state. */
    fun nextLong(state: Long): Pair<Long, Long> {
        val next = state + GOLDEN_GAMMA
        return mix(next) to next
    }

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

    /** A value in 0 until [bound] that depends only on ([seed], [index]): used for think times. */
    fun pick(seed: Long, index: Int, bound: Int): Int = nextInt(mix(seed xor (index.toLong() * GOLDEN_GAMMA)), bound).first

    internal fun mix(value: Long): Long {
        var z = value
        z = (z xor (z ushr 30)) * -4658895280553007687L // 0xBF58476D1CE4E5B9
        z = (z xor (z ushr 27)) * -7723592293110705685L // 0x94D049BB133111EB
        return z xor (z ushr 31)
    }

    private const val GOLDEN_GAMMA = -7046029254386353131L // 0x9E3779B97F4A7C15
    private const val SEED_SALT = 0x0B0C_E12AL
}
