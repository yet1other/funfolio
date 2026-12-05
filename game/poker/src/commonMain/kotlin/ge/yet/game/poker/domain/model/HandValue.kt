package ge.yet.game.poker.domain.model

/** The hand categories from lowest to highest. A royal flush is the ace-high straight flush. */
internal enum class HandCategory {
    HIGH_CARD,
    PAIR,
    TWO_PAIR,
    THREE_OF_A_KIND,
    STRAIGHT,
    FLUSH,
    FULL_HOUSE,
    FOUR_OF_A_KIND,
    STRAIGHT_FLUSH,
    ROYAL_FLUSH,
}

/**
 * A ranked poker hand. [ranks] are the tie-break ranks in order of importance, for example a
 * pair of sevens with A-K-9 is `[7, 14, 13, 9]`, a full house nines over fours `[9, 4]`, a
 * straight `[high]` (5 for the wheel A-2-3-4-5). [cards] are the cards that make the hand
 * (the best five of up to seven; fewer before the flop). [score] orders hands: higher wins,
 * equal splits.
 */
internal data class HandValue(
    val category: HandCategory,
    val ranks: List<Int>,
    val cards: List<Card>,
) : Comparable<HandValue> {
    val score: Int = pack(category, ranks)

    override fun compareTo(other: HandValue): Int = score.compareTo(other.score)

    companion object {
        /** `category << 20`, then up to five ranks of four bits each, most important first. */
        fun pack(category: HandCategory, ranks: List<Int>): Int {
            require(ranks.size <= 5)
            var value = category.ordinal
            for (index in 0 until 5) value = (value shl 4) or (ranks.getOrNull(index) ?: 0)
            return value
        }

        fun categoryOf(score: Int): HandCategory = HandCategory.entries[score ushr 20]

        fun ranksOf(score: Int): List<Int> =
            (4 downTo 0).map { (score ushr (it * 4)) and 0xF }.filter { it != 0 }
    }
}
