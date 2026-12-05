package ge.yet.game.poker.engine

import ge.yet.game.poker.domain.model.ActionKind
import ge.yet.game.poker.domain.model.HandEvent
import ge.yet.game.poker.domain.model.HandPhase
import ge.yet.game.poker.domain.model.Street
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PokerBettingTest {
    private val six = List(6) { 2000 }

    // ---- blinds ----

    @Test
    fun theBlindsArePostedLeftOfTheButton() {
        val table = deal(six, button = 0)
        val hand = table.h
        assertEquals(1, hand.smallBlind)
        assertEquals(2, hand.bigBlind)
        assertEquals(10, hand.player(1).streetBet)
        assertEquals(20, hand.player(2).streetBet)
        assertEquals(1990, hand.player(1).stack)
        assertEquals(1980, hand.player(2).stack)
        assertEquals(30, hand.pot)
        assertEquals(20, hand.currentBet)
        assertEquals(
            listOf(HandEvent.Blind(1, 10, big = false, allIn = false), HandEvent.Blind(2, 20, big = true, allIn = false)),
            hand.history,
        )
        // Under the gun acts first.
        assertEquals(3, hand.toAct)
        // Two cards each, none shared.
        val holes = hand.players.flatMap { it.hole }
        assertEquals(12, holes.size)
        assertEquals(12, holes.toSet().size)
    }

    @Test
    fun theBlindsFollowTheButtonRoundTheTable() {
        val table = deal(six, button = 4)
        assertEquals(5, table.h.smallBlind)
        assertEquals(0, table.h.bigBlind)
        assertEquals(1, table.h.toAct)
        // The next hand moves the button one seat.
        val next = PokerRules.startHand(table.act(fold, fold, fold, fold, fold))
        assertEquals(5, next.h.button)
        assertEquals(0, next.h.smallBlind)
        assertEquals(1, next.h.bigBlind)
    }

    @Test
    fun headsUpTheButtonPostsTheSmallBlindAndActsFirstBeforeTheFlop() {
        val table = deal(listOf(2000, 2000), button = 0)
        assertEquals(0, table.h.smallBlind)
        assertEquals(1, table.h.bigBlind)
        assertEquals(0, table.h.toAct)
        // After the flop the big blind acts first.
        val flop = table.act(call, check).settle()
        assertEquals(Street.FLOP, flop.h.street)
        assertEquals(1, flop.h.toAct)
    }

    @Test
    fun headsUpTheSmallBlindMovesWithTheButton() {
        val first = deal(listOf(2000, 2000), button = 1)
        assertEquals(1, first.h.smallBlind)
        val second = PokerRules.startHand(first.act(fold))
        assertEquals(0, second.h.button)
        assertEquals(0, second.h.smallBlind)
        assertEquals(1, second.h.bigBlind)
    }

    @Test
    fun aShortBlindPostsWhatItHasAndIsAllIn() {
        val table = deal(listOf(2000, 5, 15), button = 0)
        val hand = table.h
        assertEquals(listOf(HandEvent.Blind(1, 5, big = false, allIn = true), HandEvent.Blind(2, 15, big = true, allIn = true)), hand.history)
        // The bet to call is still the full big blind.
        assertEquals(20, hand.currentBet)
        val options = PokerRules.options(hand)!!
        assertEquals(0, options.seat)
        assertEquals(20, options.toCall)
        // Nobody could answer a raise.
        assertFalse(options.canRaise)
        // The call over the short big blind comes back, and the board runs out.
        val done = table.act(call).settle()
        assertTrue(done.h.isComplete)
        assertEquals(listOf(5), done.h.result!!.returned.filter { it > 0 })
        assertEquals(listOf(15, 20), done.h.result!!.pots.map { it.amount })
        assertEquals(2020, done.seats.sumOf { it.stack })
    }

    @Test
    fun theBigBlindHasTheOptionWhenThePotIsLimped() {
        val table = deal(listOf(2000, 2000, 2000), button = 0).act(call, call)
        val options = PokerRules.options(table.h)!!
        assertEquals(2, options.seat)
        assertTrue(options.canCheck)
        assertTrue(options.canRaise)
        assertEquals(40, options.minRaiseTo)
        val flop = table.act(check)
        assertEquals(HandPhase.STREET_END, flop.h.phase)
    }

    // ---- action order ----

    @Test
    fun theActionRunsClockwiseOnEveryStreet() {
        var table = deal(six, button = 0)
        // Preflop from under the gun round to the big blind.
        val preflop = mutableListOf<Int>()
        repeat(6) {
            preflop += table.h.toAct!!
            table = table.act(if (PokerRules.options(table.h)!!.canCheck) check else call)
        }
        assertEquals(listOf(3, 4, 5, 0, 1, 2), preflop)
        assertEquals(HandPhase.STREET_END, table.h.phase)
        for (street in listOf(Street.FLOP, Street.TURN, Street.RIVER)) {
            table = table.advance()
            assertEquals(street, table.h.street)
            assertEquals(street.boardSize, table.h.board.size)
            val order = mutableListOf<Int>()
            repeat(6) {
                order += table.h.toAct!!
                table = table.act(check)
            }
            // After the flop the first seat left of the button starts.
            assertEquals(listOf(1, 2, 3, 4, 5, 0), order, "$street")
        }
        assertTrue(table.advance().h.isComplete)
    }

    @Test
    fun foldedAndAllInSeatsAreSkipped() {
        // Seat 4 is short and goes all-in; seat 3 folds.
        var table = deal(listOf(2000, 2000, 2000, 2000, 300, 2000), button = 0)
        table = table.act(fold, raise(300), call, call, call, call)
        table = table.settle()
        assertEquals(Street.FLOP, table.h.street)
        val order = mutableListOf<Int>()
        while (table.h.phase == HandPhase.BETTING) {
            order += table.h.toAct!!
            table = table.act(check)
        }
        assertEquals(listOf(1, 2, 5, 0), order)
    }

    @Test
    fun aBetAfterChecksBringsTheActionBackRound() {
        var table = deal(listOf(2000, 2000, 2000), button = 0).act(call, call, check).advance()
        table = table.act(check, raise(40)) // seat 1 checks, seat 2 bets
        assertEquals(0, table.h.toAct)
        table = table.act(call)
        // The checker must answer the bet.
        assertEquals(1, table.h.toAct)
        table = table.act(call)
        assertEquals(HandPhase.STREET_END, table.h.phase)
        assertEquals(listOf(60, 120), table.h.ledger.map { it.amount })
    }

    // ---- raises ----

    @Test
    fun theMinimumRaiseIsTheLastFullRaise() {
        var table = deal(six, button = 0)
        var options = PokerRules.options(table.h)!!
        // Preflop the minimum raise is to two big blinds.
        assertEquals(40, options.minRaiseTo)
        assertEquals(2000, options.maxRaiseTo)
        assertFalse(options.isBet)
        assertFalse(PokerRules.isLegal(table, raise(39)))
        assertFailsWith<IllegalArgumentException> { table.act(raise(30)) }
        // A raise to 60 is a raise of 40; the next must raise by at least 40 more.
        table = table.act(raise(60))
        options = PokerRules.options(table.h)!!
        assertEquals(100, options.minRaiseTo)
        assertFalse(PokerRules.isLegal(table, raise(90)))
        table = table.act(raise(250)) // a raise of 190
        assertEquals(440, PokerRules.options(table.h)!!.minRaiseTo)
        val event = table.h.history.last() as HandEvent.Action
        assertEquals(ActionKind.RAISE, event.kind)
        assertEquals(250, event.betTo)
    }

    @Test
    fun afterTheFlopTheMinimumBetIsTheBigBlind() {
        var table = deal(listOf(2000, 2000, 2000), button = 0).act(call, call, check).advance()
        var options = PokerRules.options(table.h)!!
        assertTrue(options.isBet)
        assertTrue(options.canCheck)
        assertEquals(20, options.minRaiseTo)
        table = table.act(raise(50))
        assertEquals(ActionKind.BET, (table.h.history.last() as HandEvent.Action).kind)
        options = PokerRules.options(table.h)!!
        assertEquals(100, options.minRaiseTo)
        assertEquals(50, options.toCall)
    }

    @Test
    fun anAllInRaiseCountsAsFullWhenItIsLargeEnough() {
        // Under the gun (3) has 70: all-in to 70 is a raise of 50, more than the big blind.
        val table = deal(listOf(2000, 2000, 2000, 70), button = 0).act(raise(70))
        assertEquals(50, table.h.lastRaiseSize)
        assertEquals(120, PokerRules.options(table.h)!!.minRaiseTo)
    }

    @Test
    fun anAllInForLessThanTheMinimumRaiseIsAllowed() {
        // Under the gun raises to 100 (by 80); the button has only 150.
        var table = deal(listOf(150, 2000, 2000, 2000), button = 0).act(raise(100))
        val options = PokerRules.options(table.h)!!
        assertEquals(0, options.seat)
        assertEquals(150, options.maxRaiseTo)
        assertEquals(150, options.minRaiseTo) // capped at all-in
        assertTrue(PokerRules.isLegal(table, raise(150)))
        table = table.act(raise(150))
        // A short all-in does not change the size of the last raise.
        assertEquals(80, table.h.lastRaiseSize)
        assertEquals(150, table.h.currentBet)
        assertEquals(230, PokerRules.options(table.h)!!.minRaiseTo)
    }

    @Test
    fun aShortAllInDoesNotReopenTheAction() {
        // Button 0 has 150, under the gun (3) raises to 100, the button goes all-in for 150.
        var table = deal(listOf(150, 2000, 2000, 2000), button = 0).act(raise(100), raise(150))
        // The blinds have not acted: they may raise.
        assertEquals(1, table.h.toAct)
        assertTrue(PokerRules.options(table.h)!!.canRaise)
        table = table.act(fold)
        assertTrue(PokerRules.options(table.h)!!.canRaise)
        table = table.act(call)
        // Under the gun faces only 50 more, less than a full raise of 80: call or fold only.
        val options = PokerRules.options(table.h)!!
        assertEquals(3, options.seat)
        assertEquals(50, options.toCall)
        assertFalse(options.canRaise)
        assertFalse(PokerRules.isLegal(table, raise(400)))
        table = table.act(call)
        assertEquals(HandPhase.STREET_END, table.h.phase)
    }

    @Test
    fun shortAllInsThatAddUpToAFullRaiseReopenTheAction() {
        // Under the gun raises to 100 (by 80); the button is all-in for 150 (+50), the small blind
        // all-in for 200 (+50). Under the gun now faces 100 more, a full raise: it may raise again.
        var table = deal(listOf(150, 200, 2000, 2000), button = 0).act(raise(100), raise(150), raise(200))
        assertEquals(80, table.h.lastRaiseSize)
        table = table.act(call) // the big blind calls 200
        val options = PokerRules.options(table.h)!!
        assertEquals(3, options.seat)
        assertTrue(options.canRaise)
        assertEquals(280, options.minRaiseTo)
    }

    @Test
    fun nobodyMayRaiseWhenNobodyCanAnswer() {
        var table = deal(listOf(2000, 300, 2000), button = 0).act(fold, raise(300))
        // The big blind is the only seat with chips behind against an all-in.
        val options = PokerRules.options(table.h)!!
        assertEquals(2, options.seat)
        assertFalse(options.canRaise)
        table = table.act(call)
        assertEquals(HandPhase.STREET_END, table.h.phase)
        // The board runs out with nobody to act.
        table = table.advance()
        assertEquals(HandPhase.STREET_END, table.h.phase)
        assertNull(table.h.toAct)
        assertTrue(table.settle().h.isComplete)
    }

    @Test
    fun anUncalledBetComesBack() {
        var table = deal(listOf(2000, 2000, 2000), button = 0).act(raise(500), fold, fold)
        val result = table.h.result!!
        assertTrue(table.h.isComplete)
        assertFalse(result.showdown)
        assertEquals(listOf(480, 0, 0), result.returned)
        // The button wins the blinds and its own 20.
        assertEquals(listOf(50, 0, 0), result.winnings)
        assertEquals(listOf(2030, 1990, 1980), table.seats.map { it.stack })
        assertTrue(table.h.history.any { it == HandEvent.Returned(0, Street.PREFLOP, 480) })
    }

    @Test
    fun foldStatsCountOnlyActionsFacingABet() {
        var table = deal(listOf(2000, 2000, 2000), button = 0).act(fold, call, check)
        assertEquals(1, table.foldStats[0].faced)
        assertEquals(1, table.foldStats[0].folded)
        assertEquals(1, table.foldStats[1].faced)
        assertEquals(0, table.foldStats[1].folded)
        // The big blind's check faced nothing.
        assertEquals(0, table.foldStats[2].faced)
    }

    @Test
    fun raiseSizesFollowThePot() {
        val table = deal(six, button = 0)
        val options = PokerRules.options(table.h)!!
        // Pot 30 + call 20 = 50: a pot raise is to 20 + 50 = 70, half pot to 45.
        assertEquals(70, PokerRules.raisePreset(options, RaisePreset.POT))
        assertEquals(45, PokerRules.raisePreset(options, RaisePreset.HALF_POT))
        assertEquals(40, PokerRules.raisePreset(options, RaisePreset.MIN))
        assertEquals(2000, PokerRules.raisePreset(options, RaisePreset.ALL_IN))
        val steps = PokerRules.raiseSteps(options)
        assertEquals(40, steps.first())
        assertEquals(2000, steps.last())
        assertTrue(45 in steps && 70 in steps && 60 in steps)
        assertEquals(60, PokerRules.snapRaise(options, 58))
        assertEquals(50, PokerRules.roundRaise(options, 47))
        assertEquals(40, PokerRules.roundRaise(options, 12))
    }
}
