package ge.yet.game.poker.engine

import ge.yet.game.poker.domain.model.HandCategory
import ge.yet.game.poker.domain.model.HandEvent
import ge.yet.game.poker.domain.model.HandPhase
import ge.yet.game.poker.domain.model.PokerAction
import ge.yet.game.poker.domain.model.Street
import ge.yet.game.poker.domain.model.TableEnd
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PokerShowdownTest {
    // ---- side pots ----

    @Test
    fun threeAllInsMakeAMainPotAndTwoSidePots() {
        // Button 3; the small blind (0) has 100, the big blind (1) 300, seat 2 600, seat 3 2000.
        val start = deal(
            listOf(100, 300, 600, 2000),
            button = 3,
            holes = mapOf(0 to "As Ad", 1 to "Ks Kd", 2 to "Qs Qd", 3 to "8s 8d"),
            board = "2c 7d 9h Jc 3s",
        )
        var table = start.act(raise(600), raise(2000), call, call)
        assertEquals(HandPhase.STREET_END, table.h.phase)
        // Nobody can bet any more: the board runs out to the showdown.
        table = table.settle()
        val result = table.h.result!!
        assertTrue(result.showdown)
        assertEquals(listOf(400, 600, 600), result.pots.map { it.amount })
        assertEquals(listOf(listOf(0, 1, 2, 3), listOf(1, 2, 3), listOf(2, 3)), result.pots.map { it.eligible })
        assertEquals(listOf(listOf(0), listOf(1), listOf(2)), result.pots.map { it.winners })
        // The 1 400 nobody could match goes back to seat 3.
        assertEquals(listOf(0, 0, 0, 1400), result.returned)
        assertEquals(listOf(400, 600, 600, 0), result.winnings)
        assertEquals(listOf(400, 600, 600, 1400), table.seats.map { it.stack })
        assertEquals(3000, table.seats.sumOf { it.stack })
        assertEquals(listOf(Street.FLOP, Street.TURN, Street.RIVER), table.h.history.filterIsInstance<HandEvent.Dealt>().map { it.street })
    }

    @Test
    fun chipsNobodyMatchedGoBackAndTheShortStackWinsWhatItMatched() {
        // The big blind has 500 and calls an all-in for 2 000: the rest of the raise goes back.
        val table = deal(
            listOf(2000, 2000, 500),
            button = 0,
            holes = mapOf(0 to "Ks Kd", 1 to "7c 2d", 2 to "As Ad"),
            board = "3c 8d 9h Jc 4s",
        ).act(raise(2000), fold, call).settle()
        val result = table.h.result!!
        // Seat 2 (big blind) had 500: main pot 500 + 500 + the small blind 10.
        assertEquals(listOf(1010), result.pots.map { it.amount })
        assertEquals(listOf(2), result.pots.single().winners)
        assertEquals(1500, result.returned[0])
        assertEquals(listOf(1500, 1990, 1010), table.seats.map { it.stack })
    }

    // ---- split pots and the odd chip ----

    @Test
    fun aSplitPotGivesTheOddChipToTheFirstWinnerLeftOfTheButton() {
        // The board is a royal flush: every live hand plays it.
        val table = deal(List(4) { 2000 }, button = 0, board = "Ah Kh Qh Jh Th")
            .act(call, call, fold, check) // under the gun and the button call, the small blind folds
            .checkDown()
        val result = table.h.result!!
        assertEquals(70, result.pots.single().amount)
        assertEquals(listOf(0, 2, 3), result.pots.single().winners)
        // 70 / 3 = 23 each and one odd chip, to seat 2, the first winner left of the button.
        assertEquals(listOf(23, 0, 24, 23), result.winnings)
        assertEquals(8000, table.seats.sumOf { it.stack })
        result.values.values.forEach { assertEquals(HandCategory.ROYAL_FLUSH, it.category) }
    }

    @Test
    fun oddChipsGoClockwiseFromTheButton() {
        assertEquals(listOf(33, 34, 33), PokerPots.split(100, listOf(1, 4, 5), button = 3, seatCount = 6))
        assertEquals(listOf(34, 33, 33), PokerPots.split(100, listOf(1, 4, 5), button = 0, seatCount = 6))
        // Two odd chips: the first two winners from the left of the button.
        assertEquals(listOf(13, 13, 12), PokerPots.split(38, listOf(2, 3, 0), button = 1, seatCount = 4))
        assertEquals(listOf(12, 13), PokerPots.split(25, listOf(0, 2), button = 0, seatCount = 3))
        assertEquals(listOf(50, 50), PokerPots.split(100, listOf(0, 1), button = 0, seatCount = 2))
    }

    @Test
    fun aTiedHandSplitsByItsKickersOnly() {
        // Both play A-K on a board of Q-Q-9-5-2: same hand, the pot splits.
        val table = deal(
            listOf(2000, 2000),
            button = 0,
            holes = mapOf(0 to "As Kd", 1 to "Ac Kh"),
            board = "Qs Qd 9h 5c 2s",
        ).checkDown()
        assertEquals(listOf(0, 1), table.h.result!!.pots.single().winners)
        assertEquals(listOf(2000, 2000), table.seats.map { it.stack })
    }

    // ---- showdown order ----

    private fun toRiver(): ge.yet.game.poker.domain.model.PokerTable {
        var table = deal(List(3) { 2000 }, button = 0).act(call, call, check).advance()
        repeat(2) { table = table.act(check, check, check).advance() }
        assertEquals(Street.RIVER, table.h.street)
        return table
    }

    @Test
    fun theLastRiverAggressorShowsFirst() {
        val table = toRiver().act(check, raise(100), call, call).advance()
        val result = table.h.result!!
        assertTrue(result.showdown)
        assertEquals(listOf(2, 0, 1), result.showOrder)
        assertEquals(setOf(0, 1, 2), result.values.keys)
    }

    @Test
    fun withNoRiverBetTheFirstSeatLeftOfTheButtonShowsFirst() {
        val table = toRiver().act(check, check, check).advance()
        assertEquals(listOf(1, 2, 0), table.h.result!!.showOrder)
    }

    @Test
    fun aReraiseOnTheRiverMakesItsRaiserShowFirst() {
        val table = toRiver().act(check, raise(100), raise(300), fold, call).advance()
        val result = table.h.result!!
        assertEquals(listOf(0, 2), result.showOrder)
        assertFalse(1 in result.values.keys)
    }

    @Test
    fun aHandWonWithoutAShowdownShowsNothing() {
        val table = deal(List(3) { 2000 }, button = 0).act(call, call, check).advance().act(raise(60), fold, fold)
        val result = table.h.result!!
        assertFalse(result.showdown)
        assertTrue(result.showOrder.isEmpty())
        assertTrue(result.values.isEmpty())
        assertEquals(listOf(1), result.winners)
    }

    // ---- elimination ----

    @Test
    fun aSeatWithNoChipsLeavesTheTable() {
        val first = deal(
            listOf(1000, 100, 1000),
            button = 0,
            holes = mapOf(0 to "As Ad", 1 to "7c 2d", 2 to "5h 6h"),
            board = "Kh 9s 4c 3d Jh",
        ).act(raise(1000), call, fold).settle()
        assertEquals(listOf(1120, 0, 980), first.seats.map { it.stack })
        assertNull(PokerRules.outcome(first))
        val second = PokerRules.startHand(first)
        assertTrue(second.seats[1].out)
        assertFalse(second.h.player(1).inHand)
        assertTrue(second.h.player(1).hole.isEmpty())
        // The button skips the empty seat; heads-up the button is the small blind.
        assertEquals(2, second.h.button)
        assertEquals(2, second.h.smallBlind)
        assertEquals(0, second.h.bigBlind)
        assertEquals(2, second.h.toAct)
        // An empty seat never gets the button or the action again.
        val third = PokerRules.startHand(second.act(fold))
        assertEquals(0, third.h.button)
        assertEquals(2, third.h.bigBlind)
    }

    @Test
    fun theTableEndsWhenYouBustOrHoldEveryChip() {
        fun allIn(you: String, them: String) = deal(
            listOf(1000, 1000),
            button = 0,
            holes = mapOf(0 to you, 1 to them),
            board = "Kh 9s 4c 3d Jh",
        ).act(raise(1000), call)
        val running = allIn("As Ad", "7c 2d")
        assertNull(PokerRules.outcome(running))
        assertEquals(TableEnd.WON, PokerRules.outcome(running.settle()))
        assertEquals(TableEnd.BUST, PokerRules.outcome(allIn("7c 2d", "As Ad").settle()))
    }

    // ---- seeds ----

    private fun play(seed: Long, hands: Int): List<ge.yet.game.poker.domain.model.PokerTable> {
        var table = PokerRules.newTable(6, seed)
        return List(hands) {
            table = PokerRules.startHand(table).checkDown()
            table
        }
    }

    @Test
    fun theSameSeedDealsTheSameTable() {
        assertEquals(PokerRules.newTable(6, 42), PokerRules.newTable(6, 42))
        val first = play(42, 12)
        val second = play(42, 12)
        assertEquals(first, second)
        // Every hand has its own deck.
        assertEquals(12, first.map { it.h.deck }.toSet().size)
        assertNotEquals(play(43, 1).single().h.deck, first.first().h.deck)
    }

    @Test
    fun aResumedTableDealsTheSameNextHands() {
        val played = play(7, 6)
        // A copy of the table after the third hand (as a save would restore it) goes on the same way.
        var resumed = played[2].copy()
        for (index in 3 until 6) {
            resumed = PokerRules.startHand(resumed).checkDown()
            assertEquals(played[index], resumed)
        }
    }

    @Test
    fun theFirstButtonIsDrawnFromTheSeed() {
        val buttons = (1L..40L).map { PokerRules.newTable(6, it).button }.toSet()
        assertTrue(buttons.size > 1)
        assertTrue(buttons.all { it in 0 until 6 })
        // The first hand keeps the drawn button.
        val table = PokerRules.newTable(4, 9)
        assertEquals(table.button, PokerRules.startHand(table).h.button)
    }

    @Test
    fun aFoldIsAlwaysLegalEvenWithAFreeCheck() {
        val table = deal(List(3) { 2000 }, button = 0).act(call, call)
        assertTrue(PokerRules.isLegal(table, PokerAction.Fold))
        assertTrue(PokerRules.isLegal(table, PokerAction.Check))
        assertFalse(PokerRules.isLegal(table, PokerAction.Call))
    }
}
