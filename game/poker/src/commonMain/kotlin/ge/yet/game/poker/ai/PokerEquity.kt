package ge.yet.game.poker.ai

import ge.yet.game.poker.domain.model.ActionKind
import ge.yet.game.poker.domain.model.Card
import ge.yet.game.poker.domain.model.HandEvent
import ge.yet.game.poker.domain.model.Street
import ge.yet.game.poker.engine.PokerRules
import kotlin.math.ceil
import kotlin.random.Random

/**
 * The range a seat is assumed to hold: hole cards with a starting-hand score of at least
 * [minScore]; after a bet or raise after the flop, a hand that misses the board (no pair or
 * better) is kept only with [missKeep] probability.
 */
internal data class AssumedRange(val minScore: Double = -2.0, val missKeep: Double = 1.0) {
    companion object {
        val Any = AssumedRange()
    }
}

/** Starting-hand strength: a Chen-style score from -1 (7-2 offsuit) to 20 (a pair of aces). */
internal object StartingHands {
    fun score(a: Card, b: Card): Double = score(a.rank, b.rank, a.suit == b.suit)

    fun score(rankA: Int, rankB: Int, suited: Boolean): Double {
        val high = maxOf(rankA, rankB)
        val low = minOf(rankA, rankB)
        var points = when (high) {
            Card.ACE -> 10.0
            Card.KING -> 8.0
            Card.QUEEN -> 7.0
            Card.JACK -> 6.0
            else -> high / 2.0
        }
        if (high == low) return maxOf(5.0, points * 2)
        if (suited) points += 2
        val gap = high - low - 1
        points -= when (gap) {
            0 -> 0.0
            1 -> 1.0
            2 -> 2.0
            3 -> 4.0
            else -> 5.0
        }
        if (gap <= 1 && high < Card.QUEEN) points += 1
        return ceil(points)
    }
}

/**
 * Monte Carlo equity: the share of the pot this seat wins on average when the hidden cards (the
 * opponents' hole cards and the rest of the board) are dealt at random from the cards it cannot
 * see, each opponent's cards drawn from its [AssumedRange]. Anytime: the budget may stop it after
 * any rollout.
 */
internal object PokerEquity {
    data class Estimate(val equity: Double, val rollouts: Int)

    private const val RANGE_TRIES = 12

    fun estimate(
        view: PokerView,
        rollouts: Int,
        random: Random,
        budget: SearchBudget,
        ranges: Map<Int, AssumedRange> = emptyMap(),
    ): Estimate {
        val opponents = view.opponents.map { it.seat }
        if (opponents.isEmpty()) return Estimate(1.0, 0)
        val pool = view.unseen().map { it.code }.toIntArray()
        val boardCodes = view.board.map { it.code }
        val missing = 5 - boardCodes.size
        val hero = IntArray(7)
        hero[0] = view.hole[0].code
        hero[1] = view.hole[1].code
        val villain = IntArray(7)
        val villainHoles = IntArray(opponents.size * 2)
        val board = IntArray(5)
        for (index in boardCodes.indices) board[index] = boardCodes[index]
        val postflop = view.street != Street.PREFLOP
        var total = 0.0
        var done = 0
        while (done < rollouts && !budget.exhausted()) {
            var size = pool.size
            // Each opponent's hole cards, from its range by rejection (bounded tries).
            for ((index, seat) in opponents.withIndex()) {
                val range = ranges[seat] ?: AssumedRange.Any
                var tries = 0
                while (true) {
                    val first = draw(pool, size, random); size--
                    val second = draw(pool, size, random); size--
                    tries++
                    val accepted = tries >= RANGE_TRIES || accepts(range, first, second, boardCodes, postflop, random)
                    if (accepted) {
                        villainHoles[index * 2] = first
                        villainHoles[index * 2 + 1] = second
                        break
                    }
                    size += 2 // put both back
                }
            }
            for (index in 0 until missing) {
                board[boardCodes.size + index] = draw(pool, size, random)
                size--
            }
            for (index in 0 until 5) hero[2 + index] = board[index]
            val heroScore = PokerRules.score(hero, 7)
            var best = true
            var ties = 0
            for (index in opponents.indices) {
                villain[0] = villainHoles[index * 2]
                villain[1] = villainHoles[index * 2 + 1]
                for (card in 0 until 5) villain[2 + card] = board[card]
                val score = PokerRules.score(villain, 7)
                if (score > heroScore) {
                    best = false
                    break
                }
                if (score == heroScore) ties++
            }
            if (best) total += 1.0 / (ties + 1)
            done++
        }
        return Estimate(if (done == 0) 0.0 else total / done, done)
    }

    /**
     * The range each live opponent shows by its actions this hand (Sharp): a preflop raise
     * narrows it to strong starting hands, a call of a raise to playable ones, a limp a little;
     * a bet or raise after the flop makes a hand that misses the board less likely.
     */
    fun narrowedRanges(view: PokerView): Map<Int, AssumedRange> = view.opponents.associate { opponent ->
        val actions = view.history.filterIsInstance<HandEvent.Action>().filter { it.seat == opponent.seat }
        val preflop = actions.filter { it.street == Street.PREFLOP }
        val raises = preflop.count { it.kind == ActionKind.RAISE || it.kind == ActionKind.BET }
        val minScore = when {
            raises >= 2 -> 10.0
            raises == 1 -> 8.0
            preflop.any { it.kind == ActionKind.CALL && it.betTo > PokerRules.BIG_BLIND } -> 6.0
            preflop.any { it.kind == ActionKind.CALL } -> 3.0
            else -> -2.0
        }
        val aggressiveLater = actions.any { it.street != Street.PREFLOP && (it.kind == ActionKind.BET || it.kind == ActionKind.RAISE) }
        opponent.seat to AssumedRange(minScore, missKeep = if (aggressiveLater) 0.4 else 1.0)
    }

    private fun accepts(range: AssumedRange, first: Int, second: Int, board: List<Int>, postflop: Boolean, random: Random): Boolean {
        if (range.minScore > -2.0) {
            val score = StartingHands.score(Card.rankOf(first), Card.rankOf(second), Card.suitOf(first) == Card.suitOf(second))
            if (score < range.minScore) return false
        }
        if (postflop && range.missKeep < 1.0 && !hitsBoard(first, second, board)) return random.nextDouble() < range.missKeep
        return true
    }

    /** A pocket pair, or a hole card that pairs the board. */
    private fun hitsBoard(first: Int, second: Int, board: List<Int>): Boolean {
        val a = Card.rankOf(first)
        val b = Card.rankOf(second)
        return a == b || board.any { Card.rankOf(it) == a || Card.rankOf(it) == b }
    }

    /** Moves a random card of `pool[0 until size]` to `pool[size - 1]` and returns it. */
    private fun draw(pool: IntArray, size: Int, random: Random): Int {
        val pick = random.nextInt(size)
        val card = pool[pick]
        pool[pick] = pool[size - 1]
        pool[size - 1] = card
        return card
    }
}
