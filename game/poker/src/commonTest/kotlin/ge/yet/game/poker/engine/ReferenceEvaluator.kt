package ge.yet.game.poker.engine

import ge.yet.game.poker.domain.model.Card
import ge.yet.game.poker.domain.model.HandCategory
import ge.yet.game.poker.domain.model.HandValue

/**
 * A slow, obvious evaluator to check [PokerEvaluator] against: count the ranks and suits of
 * each five-card subset, name the category, list the tie-break ranks, keep the best.
 */
internal object ReferenceEvaluator {
    fun best(cards: List<Card>): Int {
        require(cards.size in 5..7)
        var best = -1
        val n = cards.size
        for (a in 0 until n) for (b in a + 1 until n) for (c in b + 1 until n) for (d in c + 1 until n) for (e in d + 1 until n) {
            best = maxOf(best, five(listOf(cards[a], cards[b], cards[c], cards[d], cards[e])))
        }
        return best
    }

    fun five(cards: List<Card>): Int {
        val ranks = cards.map { it.rank }.sortedDescending()
        val flush = cards.map { it.suit }.toSet().size == 1
        val distinct = ranks.toSet().size == 5
        val straightHigh = when {
            distinct && ranks.first() - ranks.last() == 4 -> ranks.first()
            ranks == listOf(14, 5, 4, 3, 2) -> 5
            else -> 0
        }
        // Distinct ranks by group size, then by rank.
        val groups = ranks.groupingBy { it }.eachCount().entries
            .sortedWith(compareByDescending<Map.Entry<Int, Int>> { it.value }.thenByDescending { it.key })
        val sizes = groups.map { it.value }
        val byGroup = groups.map { it.key }
        val (category, tiebreak) = when {
            straightHigh == 14 && flush -> HandCategory.ROYAL_FLUSH to listOf(14)
            straightHigh != 0 && flush -> HandCategory.STRAIGHT_FLUSH to listOf(straightHigh)
            sizes == listOf(4, 1) -> HandCategory.FOUR_OF_A_KIND to byGroup
            sizes == listOf(3, 2) -> HandCategory.FULL_HOUSE to byGroup
            flush -> HandCategory.FLUSH to ranks
            straightHigh != 0 -> HandCategory.STRAIGHT to listOf(straightHigh)
            sizes == listOf(3, 1, 1) -> HandCategory.THREE_OF_A_KIND to byGroup
            sizes == listOf(2, 2, 1) -> HandCategory.TWO_PAIR to byGroup
            sizes == listOf(2, 1, 1, 1) -> HandCategory.PAIR to byGroup
            else -> HandCategory.HIGH_CARD to ranks
        }
        return HandValue.pack(category, tiebreak)
    }
}
