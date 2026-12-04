package ge.yet.game.poker.engine

import ge.yet.game.poker.domain.model.HandEvent
import ge.yet.game.poker.domain.model.PokerAction
import ge.yet.game.poker.domain.model.Street
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * 1 000 seeded hands with random stacks where every seat shoves, calls or folds, checked
 * against a brute-force reference: every chip is a layer of its own, won by the best hand
 * (by [ReferenceEvaluator]) among the live seats that put that chip in.
 */
class PokerRandomAllInTest {
    @Test
    fun randomAllInHandsPayOutLikeTheBruteForceReference() {
        var ties = 0
        var sidePots = 0
        repeat(1_000) { index ->
            val random = Random(1_000L + index)
            val seats = 2 + random.nextInt(5)
            val stacks = List(seats) {
                when (random.nextInt(4)) {
                    0 -> 1 + random.nextInt(40) // shorter than or close to the blinds
                    else -> 1 + random.nextInt(3000)
                }
            }
            var table = PokerRules.startHand(table(stacks, button = random.nextInt(seats), seed = index.toLong()))
            while (!table.h.isComplete) {
                table = table.settle()
                if (table.h.isComplete) break
                val options = PokerRules.options(table.h)!!
                val action = when {
                    options.canRaise && random.nextFloat() < 0.6f -> PokerAction.RaiseTo(options.maxRaiseTo)
                    !options.canCheck && random.nextFloat() < 0.2f -> PokerAction.Fold
                    options.canCheck -> PokerAction.Check
                    else -> PokerAction.Call
                }
                assertTrue(PokerRules.isLegal(options, action))
                table = PokerRules.apply(table, action)
            }
            val hand = table.h
            val result = hand.result!!
            val context = "hand $index, stacks $stacks"

            // Chips are conserved.
            assertEquals(stacks.sum(), table.seats.sumOf { it.stack }, context)

            // What each seat put in, from the history alone.
            val put = IntArray(seats)
            hand.history.forEach { event ->
                when (event) {
                    is HandEvent.Blind -> put[event.seat] += event.amount
                    is HandEvent.Action -> put[event.seat] += event.amount
                    is HandEvent.Returned -> put[event.seat] -= event.amount
                    is HandEvent.Dealt -> Unit
                }
            }
            assertEquals(hand.players.map { it.committed }, put.toList(), context)
            put.forEachIndexed { seat, amount -> assertTrue(amount <= stacks[seat], context) }

            val live = hand.players.filter { it.live }.map { it.seat }
            if (live.size > 1) {
                assertTrue(result.showdown, context)
                assertEquals(Street.RIVER, hand.street, context)
                assertEquals(5, hand.board.size, context)
            }
            val strength = live.associateWith { if (live.size > 1) ReferenceEvaluator.best(hand.players[it].hole + hand.board) else 0 }

            // Brute force: each chip layer to the best live hand that reached it, in 60ths.
            val exact = LongArray(seats)
            var lastWinners = emptyList<Int>()
            var orphan = 0L
            for (level in 1..(put.maxOrNull() ?: 0)) {
                val contributors = put.count { it >= level }
                val eligible = live.filter { put[it] >= level }
                if (eligible.isEmpty()) {
                    orphan += contributors
                    continue
                }
                val best = eligible.maxOf { strength.getValue(it) }
                val winners = eligible.filter { strength.getValue(it) == best }
                winners.forEach { exact[it] += contributors * 60L / winners.size }
                lastWinners = winners
            }
            lastWinners.forEach { exact[it] += orphan * 60L / lastWinners.size }

            val anyTie = result.pots.any { it.winners.size > 1 }
            if (anyTie) ties++
            if (result.pots.size > 1) sidePots++
            for (seat in 0 until seats) {
                val engine = result.winnings[seat] * 60L
                if (anyTie) {
                    // Odd chips: at most one chip per pot away from the exact share.
                    assertTrue(kotlin.math.abs(engine - exact[seat]) < 60L * result.pots.size, "$context seat $seat: ${result.winnings} vs ${exact.map { it / 60.0 }}")
                } else {
                    assertEquals(exact[seat], engine, "$context seat $seat")
                }
                assertEquals(stacks[seat] - put[seat] + result.winnings[seat], table.seats[seat].stack, context)
            }

            // Each split pot: shares differ by at most one chip, the larger ones first from the button's left.
            result.pots.filter { it.winners.size > 1 }.forEach { pot ->
                assertEquals(pot.amount, pot.shares.sum(), context)
                val byPosition = pot.winners.indices.sortedBy { (pot.winners[it] - hand.button - 1).mod(seats) }.map { pot.shares[it] }
                assertEquals(byPosition.sortedDescending(), byPosition, context)
                assertTrue(byPosition.first() - byPosition.last() <= 1, context)
            }
        }
        // The random hands cover side pots and split pots.
        assertTrue(sidePots > 100, "side pots: $sidePots")
        assertTrue(ties > 5, "ties: $ties")
    }
}
