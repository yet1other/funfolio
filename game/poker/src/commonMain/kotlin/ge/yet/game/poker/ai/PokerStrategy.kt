package ge.yet.game.poker.ai

import ge.yet.game.poker.domain.model.ActionKind
import ge.yet.game.poker.domain.model.ActionOptions
import ge.yet.game.poker.domain.model.Card
import ge.yet.game.poker.domain.model.HandCategory
import ge.yet.game.poker.domain.model.HandEvent
import ge.yet.game.poker.domain.model.PokerAction
import ge.yet.game.poker.domain.model.PokerRecord
import ge.yet.game.poker.domain.model.Street
import ge.yet.game.poker.engine.PokerRules
import kotlin.random.Random

/**
 * The three original AI levels (brief "AI"). Each reads only the [PokerView]; the hand
 * strength, the position, the pot odds and a Monte Carlo equity estimate drive the choice, and a
 * seeded [Random] draws the bluffs. Every returned action is legal.
 */
internal object PokerStrategy {
    /** Loose bluffs this often. */
    const val LOOSE_BLUFF = 0.04

    /** Steady bluffs this often when nothing is bet. */
    const val STEADY_BLUFF = 0.08

    /** Steady continuation-bets the flop this often after raising before it. */
    const val STEADY_CBET = 0.55

    /** Sharp bluffs this often with a blocker; [SHARP_BLUFF_HIGH] against a player who folds a lot. */
    const val SHARP_BLUFF = 0.10
    const val SHARP_BLUFF_HIGH = 0.12

    fun choose(view: PokerView, level: PokerAiLevel, random: Random, budget: SearchBudget, rollouts: Int = level.rollouts): PokerAction {
        val action = when (level) {
            PokerAiLevel.LOOSE -> loose(view, random, budget, rollouts)
            PokerAiLevel.STEADY -> steady(view, random, budget, rollouts)
            PokerAiLevel.SHARP -> sharp(view, random, budget, rollouts)
        }
        return legalize(view.options, action)
    }

    /** A safe action when the search fails: check, else call a small bet, else fold. */
    fun fallback(view: PokerView): PokerAction {
        val options = view.options
        return when {
            options.canCheck -> PokerAction.Check
            options.toCall <= PokerRules.BIG_BLIND * 2 -> PokerAction.Call
            else -> PokerAction.Fold
        }
    }

    // ---- Level 1: Loose ----

    private fun loose(view: PokerView, random: Random, budget: SearchBudget, rollouts: Int): PokerAction {
        val o = view.options
        val bluff = random.nextDouble() < LOOSE_BLUFF
        if (view.street == Street.PREFLOP) {
            val score = StartingHands.score(view.hole[0], view.hole[1])
            return when {
                (score >= 10 && random.nextDouble() < 0.6) || bluff -> raise(o, o.currentBet * 3)
                o.canCheck -> PokerAction.Check
                score >= 2 || o.toCall <= PokerRules.BIG_BLIND * 2 -> PokerAction.Call
                score >= 0 && o.toCall * 5 <= view.seats[view.seat].stack -> PokerAction.Call
                else -> PokerAction.Fold
            }
        }
        val equity = PokerEquity.estimate(view, rollouts, random, budget).equity
        val pair = madeCategory(view) >= HandCategory.PAIR
        return when {
            o.canCheck && (equity > 0.65 || bluff) -> raise(o, PokerRules.potFraction(o, if (equity > 0.8) 0.75f else 0.5f))
            o.canCheck -> PokerAction.Check
            equity > 0.8 || bluff -> raise(o, PokerRules.potFraction(o, 0.75f))
            // It never folds a pair, and calls too often.
            pair || equity >= potOdds(o) * 0.7 -> PokerAction.Call
            o.toCall * 4 <= o.pot && equity > 0.2 -> PokerAction.Call
            else -> PokerAction.Fold
        }
    }

    // ---- Level 2: Steady ----

    private fun steady(view: PokerView, random: Random, budget: SearchBudget, rollouts: Int): PokerAction {
        val o = view.options
        if (view.street == Street.PREFLOP) {
            val score = StartingHands.score(view.hole[0], view.hole[1])
            val position = position(view)
            val raised = o.currentBet > PokerRules.BIG_BLIND
            if (!raised) {
                val open = when (position) {
                    Position.EARLY -> 9.0
                    Position.MIDDLE -> 8.0
                    Position.LATE -> 6.0
                    Position.BLINDS -> 7.0
                }
                return when {
                    score >= open -> raise(o, PokerRules.BIG_BLIND * 3 + limpers(view) * PokerRules.BIG_BLIND)
                    o.canCheck -> PokerAction.Check
                    position == Position.BLINDS && score >= open - 2 && o.toCall <= PokerRules.SMALL_BLIND -> PokerAction.Call
                    else -> PokerAction.Fold
                }
            }
            if (score >= 12) return raise(o, o.currentBet * 3)
            if (score < 6) return if (o.canCheck) PokerAction.Check else PokerAction.Fold
            val equity = PokerEquity.estimate(view, rollouts, random, budget).equity
            return if (equity > potOdds(o) + 0.05) PokerAction.Call else if (o.canCheck) PokerAction.Check else PokerAction.Fold
        }
        val equity = PokerEquity.estimate(view, rollouts, random, budget).equity
        if (o.canCheck) {
            val cbet = view.street == Street.FLOP && preflopAggressor(view) == view.seat && random.nextDouble() < STEADY_CBET
            return when {
                equity > 0.6 -> raise(o, PokerRules.potFraction(o, 0.6f))
                cbet -> raise(o, PokerRules.potFraction(o, 0.5f))
                random.nextDouble() < STEADY_BLUFF -> raise(o, PokerRules.potFraction(o, 0.5f))
                else -> PokerAction.Check
            }
        }
        return when {
            equity > 0.75 -> raise(o, PokerRules.potFraction(o, 0.7f))
            equity > potOdds(o) -> PokerAction.Call
            else -> PokerAction.Fold
        }
    }

    // ---- Level 3: Sharp ----

    private fun sharp(view: PokerView, random: Random, budget: SearchBudget, rollouts: Int): PokerAction {
        val o = view.options
        val ranges = PokerEquity.narrowedRanges(view)
        val reads = reads(view)
        val blocker = hasBlocker(view)
        val bluffRate = if (reads == Read.FOLDS_A_LOT) SHARP_BLUFF_HIGH else SHARP_BLUFF
        val bluff = blocker && random.nextDouble() < bluffRate
        if (view.street == Street.PREFLOP) {
            val score = StartingHands.score(view.hole[0], view.hole[1])
            val position = position(view)
            val raised = o.currentBet > PokerRules.BIG_BLIND
            if (!raised) {
                val open = when (position) {
                    Position.EARLY -> 8.0
                    Position.MIDDLE -> 7.0
                    Position.LATE -> 5.0
                    Position.BLINDS -> 6.0
                }
                return when {
                    score >= open || (position == Position.LATE && bluff) ->
                        raise(o, PokerRules.BIG_BLIND * 3 + limpers(view) * PokerRules.BIG_BLIND)
                    o.canCheck -> PokerAction.Check
                    position == Position.BLINDS && score >= open - 2 && o.toCall <= PokerRules.SMALL_BLIND -> PokerAction.Call
                    else -> PokerAction.Fold
                }
            }
            if (score >= 11 || (bluff && position == Position.LATE && score >= 6)) return raise(o, o.currentBet * 3)
            if (score < 4) return if (o.canCheck) PokerAction.Check else PokerAction.Fold
            val equity = PokerEquity.estimate(view, rollouts, random, budget, ranges).equity
            return if (equity > potOdds(o) + 0.03) PokerAction.Call else if (o.canCheck) PokerAction.Check else PokerAction.Fold
        }
        val equity = PokerEquity.estimate(view, rollouts, random, budget, ranges).equity
        val size = if (wetBoard(view.board)) 0.75f else 0.45f
        val valueLine = if (reads == Read.CALLS_A_LOT) 0.55 else 0.62
        if (o.canCheck) {
            return when {
                equity > valueLine -> raise(o, PokerRules.potFraction(o, size))
                bluff && (view.street != Street.RIVER || equity < 0.3) -> raise(o, PokerRules.potFraction(o, size))
                else -> PokerAction.Check
            }
        }
        return when {
            equity > 0.8 -> raise(o, PokerRules.potFraction(o, size + 0.25f))
            bluff && view.street == Street.FLOP && reads == Read.FOLDS_A_LOT -> raise(o, PokerRules.potFraction(o, size))
            equity > potOdds(o) + 0.02 -> PokerAction.Call
            else -> PokerAction.Fold
        }
    }

    // ---- shared reads ----

    internal enum class Position { EARLY, MIDDLE, LATE, BLINDS }

    /** Where the seat acts before the flop: the blinds, early, middle or late (the button and the seat before it). */
    internal fun position(view: PokerView): Position {
        val inHand = view.seats.filter { it.inHand }.map { it.seat }
        val size = view.seats.size
        val sb = if (inHand.size == 2) view.button else inHand.minBy { (it - view.button - 1).mod(size) }
        val order = inHand.sortedBy { (it - sb).mod(size) } // SB, BB, then the others, the button last
        val index = order.indexOf(view.seat)
        val others = order.size - 2
        return when {
            inHand.size == 2 -> if (view.seat == view.button) Position.LATE else Position.BLINDS
            index < 2 -> Position.BLINDS
            index >= order.size - 2 -> Position.LATE
            index - 2 < (others + 2) / 3 -> Position.EARLY
            else -> Position.MIDDLE
        }
    }

    private enum class Read { NONE, FOLDS_A_LOT, CALLS_A_LOT }

    /** Your fold rate, once there are enough samples, while you are in the hand. */
    private fun reads(view: PokerView): Read {
        if (view.seats[PokerRecord.HUMAN].let { !it.live } || view.seat == PokerRecord.HUMAN) return Read.NONE
        val stats = view.foldStats[PokerRecord.HUMAN]
        if (stats.faced < 8) return Read.NONE
        return when {
            stats.rate >= 0.55f -> Read.FOLDS_A_LOT
            stats.rate <= 0.30f -> Read.CALLS_A_LOT
            else -> Read.NONE
        }
    }

    /** An ace, or a ten or better in the board's main suit when two or more of it are out. */
    internal fun hasBlocker(view: PokerView): Boolean {
        if (view.hole.any { it.rank == Card.ACE }) return true
        val suit = view.board.groupingBy { it.suit }.eachCount().maxByOrNull { it.value }?.takeIf { it.value >= 2 }?.key ?: return false
        return view.hole.any { it.suit == suit && it.rank >= 10 }
    }

    /** Two or more of a suit, or three ranks within a five-rank window. */
    internal fun wetBoard(board: List<Card>): Boolean {
        if (board.groupingBy { it.suit }.eachCount().values.any { it >= 2 }) return true
        val ranks = board.map { it.rank }.distinct().sorted()
        return ranks.indices.any { start -> ranks.count { it in ranks[start]..ranks[start] + 4 } >= 3 }
    }

    private fun madeCategory(view: PokerView): HandCategory = PokerRules.bestHand(view.hole + view.board).category

    private fun potOdds(options: ActionOptions): Double =
        if (options.toCall == 0) 0.0 else options.toCall.toDouble() / (options.pot + options.toCall)

    private fun limpers(view: PokerView): Int = view.history.count { it is HandEvent.Action && it.street == Street.PREFLOP && it.kind == ActionKind.CALL }

    private fun preflopAggressor(view: PokerView): Int? = view.history.lastOrNull {
        it is HandEvent.Action && it.street == Street.PREFLOP && (it.kind == ActionKind.RAISE || it.kind == ActionKind.BET)
    }?.let { (it as HandEvent.Action).seat }

    /** A raise to [amount], rounded; most of the stack goes all in. */
    private fun raise(options: ActionOptions, amount: Int): PokerAction {
        if (!options.canRaise) return if (options.canCheck) PokerAction.Check else PokerAction.Call
        var to = PokerRules.roundRaise(options, amount)
        if (to >= options.minRaiseTo + (options.maxRaiseTo - options.minRaiseTo) * 0.85) to = options.maxRaiseTo
        return PokerAction.RaiseTo(to)
    }

    /** Makes any choice legal: a check that is not allowed becomes a call, and so on. */
    private fun legalize(options: ActionOptions, action: PokerAction): PokerAction = when (action) {
        PokerAction.Fold -> if (options.canCheck) PokerAction.Check else PokerAction.Fold
        PokerAction.Check -> if (options.canCheck) PokerAction.Check else PokerAction.Call
        PokerAction.Call -> if (options.canCheck) PokerAction.Check else PokerAction.Call
        is PokerAction.RaiseTo -> when {
            !options.canRaise -> if (options.canCheck) PokerAction.Check else PokerAction.Call
            else -> PokerAction.RaiseTo(action.amount.coerceIn(options.minRaiseTo, options.maxRaiseTo))
        }
    }
}
