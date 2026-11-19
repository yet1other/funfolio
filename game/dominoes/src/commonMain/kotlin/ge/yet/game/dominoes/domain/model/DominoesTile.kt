package ge.yet.game.dominoes.domain.model

/**
 * One tile of the double-six set: `low|high` with 0 ≤ [low] ≤ [high] ≤ 6. A suit is a pip
 * value 0..6; a tile belongs to the suits of both its halves.
 */
internal data class Tile(val low: Int, val high: Int) {
    init {
        require(low in 0..MAX_PIPS && high in low..MAX_PIPS) { "tile $low|$high" }
    }

    val pips: Int get() = low + high
    val isDouble: Boolean get() = low == high

    fun has(suit: Int): Boolean = low == suit || high == suit

    /** The half that is not [suit]; requires [has]. */
    fun other(suit: Int): Int {
        require(has(suit)) { "$this has no $suit" }
        return if (low == suit) high else low
    }

    /** A stable two-digit code, `low * 10 + high` (for example 36 for 3|6); persistence uses it. */
    val code: Int get() = low * 10 + high

    override fun toString(): String = "[$low|$high]"

    companion object {
        const val MAX_PIPS: Int = 6
        const val SET_SIZE: Int = 28

        /** The tile with halves [a] and [b] in either order. */
        fun of(a: Int, b: Int): Tile = if (a <= b) Tile(a, b) else Tile(b, a)

        fun fromCode(code: Int): Tile = Tile(code / 10, code % 10)

        /** The 28 tiles in a fixed order: 0|0, 0|1 … 0|6, 1|1 … 6|6. */
        val DoubleSix: List<Tile> = (0..MAX_PIPS).flatMap { low -> (low..MAX_PIPS).map { high -> Tile(low, high) } }
    }
}

internal fun List<Tile>.pipCount(): Int = sumOf { it.pips }
