package ge.yet.game.poker.engine

import ge.yet.game.poker.domain.model.Card
import ge.yet.game.poker.domain.model.HandCategory
import ge.yet.game.poker.domain.model.HandValue

/**
 * An original 7-card evaluator (brief "Rules"): every five-card subset of the cards (21 of
 * seven) is ranked by category, then by kickers, and the best one is the hand. Scores are
 * [HandValue.score] integers: higher wins, equal splits.
 */
internal object PokerEvaluator {
    private const val HIGH = 0
    private const val PAIR = 1
    private const val TWO_PAIR = 2
    private const val TRIPS = 3
    private const val STRAIGHT = 4
    private const val FLUSH = 5
    private const val FULL_HOUSE = 6
    private const val QUADS = 7
    private const val STRAIGHT_FLUSH = 8
    private const val ROYAL = 9

    /** The five-card subsets of 5, 6 and 7 cards, as index lists. */
    private val SUBSETS: Array<Array<IntArray>> = Array(8) { n -> if (n < 5) emptyArray() else combinations(n) }

    /**
     * The best score of the cards [codes] (`codes[0 until count]`, 5..7 cards): all five-card
     * subsets are scored and the highest wins. No allocation beyond one scratch array.
     */
    fun score(codes: IntArray, count: Int = codes.size): Int {
        require(count in 5..7) { "count $count" }
        val ranks = IntArray(5)
        var best = 0
        for (subset in SUBSETS[count]) {
            val value = score5(codes[subset[0]], codes[subset[1]], codes[subset[2]], codes[subset[3]], codes[subset[4]], ranks)
            if (value > best) best = value
        }
        return best
    }

    /** The score of exactly five cards. */
    fun score5(cards: List<Card>): Int {
        require(cards.size == 5)
        return score5(cards[0].code, cards[1].code, cards[2].code, cards[3].code, cards[4].code, IntArray(5))
    }

    /**
     * The best hand of [cards] (2..7 cards, no duplicates). From five cards on, [HandValue.cards]
     * is the best five; with fewer (before the flop) only pairs and high cards exist.
     */
    fun best(cards: List<Card>): HandValue {
        require(cards.size in 1..7 && cards.toSet().size == cards.size) { "cards $cards" }
        if (cards.size < 5) return partial(cards)
        val ranks = IntArray(5)
        var best = -1
        var bestSubset: IntArray? = null
        for (subset in SUBSETS[cards.size]) {
            val value = score5(cards[subset[0]].code, cards[subset[1]].code, cards[subset[2]].code, cards[subset[3]].code, cards[subset[4]].code, ranks)
            if (value > best) {
                best = value
                bestSubset = subset
            }
        }
        val five = bestSubset!!.map { cards[it] }
        val category = HandValue.categoryOf(best)
        return HandValue(category, HandValue.ranksOf(best), displayOrder(five, category))
    }

    /** Before five cards are out: pairs, trips, quads and high cards only. */
    private fun partial(cards: List<Card>): HandValue {
        val groups = cards.groupBy { it.rank }.entries.sortedWith(compareByDescending<Map.Entry<Int, List<Card>>> { it.value.size }.thenByDescending { it.key })
        val sizes = groups.map { it.value.size }
        val category = when {
            sizes[0] == 4 -> HandCategory.FOUR_OF_A_KIND
            sizes[0] == 3 -> HandCategory.THREE_OF_A_KIND
            sizes[0] == 2 && sizes.getOrNull(1) == 2 -> HandCategory.TWO_PAIR
            sizes[0] == 2 -> HandCategory.PAIR
            else -> HandCategory.HIGH_CARD
        }
        return HandValue(category, groups.map { it.key }, groups.flatMap { group -> group.value.sortedBy { it.suit } })
    }

    /** The group cards first (largest group, then higher rank), the wheel's ace last. */
    private fun displayOrder(five: List<Card>, category: HandCategory): List<Card> {
        val wheel = (category == HandCategory.STRAIGHT || category == HandCategory.STRAIGHT_FLUSH) &&
            five.any { it.rank == Card.ACE } && five.any { it.rank == 2 }
        if (wheel) return five.sortedByDescending { if (it.rank == Card.ACE) 1 else it.rank }
        val counts = five.groupingBy { it.rank }.eachCount()
        return five.sortedWith(compareByDescending<Card> { counts[it.rank] }.thenByDescending { it.rank }.thenBy { it.suit })
    }

    /**
     * The score of five cards by code; [r] is scratch space. The ranks are sorted high to low
     * with a five-element sorting network, then the patterns of equal neighbours decide.
     */
    private fun score5(a: Int, b: Int, c: Int, d: Int, e: Int, r: IntArray): Int {
        r[0] = Card.rankOf(a); r[1] = Card.rankOf(b); r[2] = Card.rankOf(c); r[3] = Card.rankOf(d); r[4] = Card.rankOf(e)
        sortDescending(r)
        val r0 = r[0]; val r1 = r[1]; val r2 = r[2]; val r3 = r[3]; val r4 = r[4]
        val s = Card.suitOf(a)
        val flush = Card.suitOf(b) == s && Card.suitOf(c) == s && Card.suitOf(d) == s && Card.suitOf(e) == s
        val distinct = r0 > r1 && r1 > r2 && r2 > r3 && r3 > r4
        val straightHigh = when {
            !distinct -> 0
            r0 - r4 == 4 -> r0
            r0 == Card.ACE && r1 == 5 -> 5 // A-5-4-3-2, the wheel
            else -> 0
        }
        if (straightHigh != 0 && flush) return pack(if (straightHigh == Card.ACE) ROYAL else STRAIGHT_FLUSH, straightHigh)
        // Four of a kind.
        if (r0 == r3) return pack(QUADS, r0, r4)
        if (r1 == r4) return pack(QUADS, r1, r0)
        // Full house.
        if (r0 == r2 && r3 == r4) return pack(FULL_HOUSE, r0, r3)
        if (r0 == r1 && r2 == r4) return pack(FULL_HOUSE, r2, r0)
        if (flush) return pack(FLUSH, r0, r1, r2, r3, r4)
        if (straightHigh != 0) return pack(STRAIGHT, straightHigh)
        // Three of a kind.
        if (r0 == r2) return pack(TRIPS, r0, r3, r4)
        if (r1 == r3) return pack(TRIPS, r1, r0, r4)
        if (r2 == r4) return pack(TRIPS, r2, r0, r1)
        // Two pair.
        if (r0 == r1 && r2 == r3) return pack(TWO_PAIR, r0, r2, r4)
        if (r0 == r1 && r3 == r4) return pack(TWO_PAIR, r0, r3, r2)
        if (r1 == r2 && r3 == r4) return pack(TWO_PAIR, r1, r3, r0)
        // One pair.
        if (r0 == r1) return pack(PAIR, r0, r2, r3, r4)
        if (r1 == r2) return pack(PAIR, r1, r0, r3, r4)
        if (r2 == r3) return pack(PAIR, r2, r0, r1, r4)
        if (r3 == r4) return pack(PAIR, r3, r0, r1, r2)
        return pack(HIGH, r0, r1, r2, r3, r4)
    }

    private fun sortDescending(r: IntArray) {
        swapIfLess(r, 0, 1); swapIfLess(r, 3, 4); swapIfLess(r, 2, 4)
        swapIfLess(r, 2, 3); swapIfLess(r, 0, 3); swapIfLess(r, 0, 2)
        swapIfLess(r, 1, 4); swapIfLess(r, 1, 3); swapIfLess(r, 1, 2)
    }

    private fun swapIfLess(r: IntArray, i: Int, j: Int) {
        if (r[i] < r[j]) {
            val t = r[i]
            r[i] = r[j]
            r[j] = t
        }
    }

    private fun pack(category: Int, a: Int, b: Int = 0, c: Int = 0, d: Int = 0, e: Int = 0): Int =
        (category shl 20) or (a shl 16) or (b shl 12) or (c shl 8) or (d shl 4) or e

    private fun combinations(n: Int): Array<IntArray> {
        val result = ArrayList<IntArray>()
        for (a in 0 until n) for (b in a + 1 until n) for (c in b + 1 until n) for (d in c + 1 until n) for (e in d + 1 until n) {
            result += intArrayOf(a, b, c, d, e)
        }
        return result.toTypedArray()
    }
}
