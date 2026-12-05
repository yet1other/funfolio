package ge.yet.game.poker.ai

import ge.yet.game.poker.domain.model.Card
import ge.yet.game.poker.domain.model.HandEvent
import ge.yet.game.poker.domain.model.HandPhase
import ge.yet.game.poker.domain.model.PokerAction
import ge.yet.game.poker.domain.model.PokerTable
import ge.yet.game.poker.domain.model.Street
import ge.yet.game.poker.engine.PokerRules
import ge.yet.game.poker.engine.act
import ge.yet.game.poker.engine.call
import ge.yet.game.poker.engine.check
import ge.yet.game.poker.engine.deal
import ge.yet.game.poker.engine.h
import ge.yet.game.poker.engine.raise
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runTest
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TestTimeSource

class PokerAiTest {
    // ---- what the AI sees ----

    /**
     * The same table with the hidden cards dealt again: the other seats' hole cards and the
     * board still to come change; the acting seat's cards and the board so far stay.
     */
    private fun twin(table: PokerTable, seed: Long): PokerTable {
        val hand = table.h
        val order = PokerRules.dealOrder(table.seats, hand.smallBlind)
        val n = order.size
        val actor = order.indexOf(hand.toAct!!)
        val fixed = setOf(actor, actor + n) + (2 * n until 2 * n + hand.board.size)
        val hidden = hand.deck.filterIndexed { index, _ -> index !in fixed }.shuffled(Random(seed)).iterator()
        val deck = hand.deck.mapIndexed { index, card -> if (index in fixed) card else hidden.next() }
        val players = hand.players.map { player ->
            val index = order.indexOf(player.seat)
            if (index < 0) player else player.copy(hole = listOf(deck[index], deck[index + n]))
        }
        return table.copy(hand = hand.copy(deck = deck, players = players))
    }

    /** Decision points of a seeded 6-seat table: preflop, flop, turn and river. */
    private fun decisionPoints(seed: Long): List<PokerTable> {
        val points = ArrayList<PokerTable>()
        PokerSelfPlay.playTable(seed, List(6) { PokerAiLevel.LOOSE }, maxHands = 6, rollouts = 10, onDecision = { points += it })
        return points
    }

    @Test
    fun theAiSeesOnlyWhatItsSeatCanSee() {
        val points = decisionPoints(5)
        assertTrue(points.map { it.h.street }.toSet().size >= 3, "decisions on several streets")
        for ((index, table) in points.withIndex()) {
            val other = twin(table, seed = index.toLong())
            // The hidden cards really differ...
            assertNotEquals(table.h.deck, other.h.deck)
            // ...but the view (all the AI gets) is the same, so the choice is the same.
            val view = PokerView.of(table)
            assertEquals(view, PokerView.of(other))
            for (level in PokerAiLevel.entries) {
                assertEquals(
                    PokerStrategy.choose(view, level, Random(index), SearchBudget.Unlimited, rollouts = 40),
                    PokerStrategy.choose(PokerView.of(other), level, Random(index), SearchBudget.Unlimited, rollouts = 40),
                )
            }
        }
    }

    @Test
    fun theViewHoldsNoOtherHoleCardsAndNoDeck() {
        val table = decisionPoints(9).first { it.h.street == Street.FLOP }
        val view = PokerView.of(table)
        val others = table.h.players.filter { it.seat != view.seat }.flatMap { it.hole }
        val visible = view.hole + view.board + view.history.filterIsInstance<HandEvent.Dealt>().flatMap { it.cards }
        assertTrue(others.none { it in visible })
        // The cards it cannot see are exactly the deck less its own cards and the board.
        assertEquals(Card.DECK_SIZE - 2 - view.board.size, view.unseen().size)
        assertTrue(others.all { it in view.unseen() })
    }

    // ---- choices ----

    @Test
    fun everyLevelPlaysOnlyLegalActions() {
        for (level in PokerAiLevel.entries) {
            for (seed in 1L..4L) {
                PokerSelfPlay.playTable(
                    seed,
                    List(2 + seed.toInt()) { level },
                    maxHands = 15,
                    rollouts = 30,
                    onAction = { before, action, _ -> assertTrue(PokerRules.isLegal(before, action), "$level $action") },
                )
            }
        }
    }

    @Test
    fun noLevelFoldsAcesBeforeTheFlop() {
        for (level in PokerAiLevel.entries) {
            for (seed in 0 until 30) {
                // Under the gun raises to 60; the button holds the aces.
                val table = deal(List(6) { 2000 }, button = 0, holes = mapOf(0 to "As Ah")).act(raise(60), call, call)
                assertEquals(0, table.h.toAct)
                val action = PokerStrategy.choose(PokerView.of(table), level, Random(seed), SearchBudget.Unlimited)
                assertNotEquals(PokerAction.Fold, action, "$level seed $seed")
            }
        }
    }

    @Test
    fun looseNeverFoldsAPairAfterTheFlop() {
        for (seed in 0 until 30) {
            // Seat 1 checks, seat 2 bets the pot; seat 0 has bottom pair.
            val table = deal(
                listOf(2000, 2000, 2000),
                button = 0,
                holes = mapOf(0 to "3h 7c"),
                board = "Ks Qd 3s 8c 2d",
            ).act(call, call, check).let(PokerRules::advance).act(check, raise(60))
            assertEquals(0, table.h.toAct)
            val action = PokerStrategy.choose(PokerView.of(table), PokerAiLevel.LOOSE, Random(seed), SearchBudget.Unlimited)
            assertNotEquals(PokerAction.Fold, action, "seed $seed")
        }
    }

    @Test
    fun steadyFoldsJunkToARaise() {
        var folds = 0
        for (seed in 0 until 30) {
            val table = deal(List(6) { 2000 }, button = 0, holes = mapOf(0 to "7d 2c")).act(raise(60), call, call)
            if (PokerStrategy.choose(PokerView.of(table), PokerAiLevel.STEADY, Random(seed), SearchBudget.Unlimited) == PokerAction.Fold) folds++
        }
        assertEquals(30, folds)
    }

    @Test
    fun sharpBetsTheNutsOnTheRiver() {
        val table = deal(
            listOf(2000, 2000, 2000),
            button = 0,
            holes = mapOf(1 to "Ah Kh"),
            board = "Qh Jh Th 4c 2d",
        ).act(call, call, check)
        var river = table
        while (river.h.street != Street.RIVER || river.h.phase != HandPhase.BETTING) {
            river = if (river.h.phase == HandPhase.STREET_END) PokerRules.advance(river) else river.act(check)
        }
        assertEquals(1, river.h.toAct)
        val action = PokerStrategy.choose(PokerView.of(river), PokerAiLevel.SHARP, Random(1), SearchBudget.Unlimited)
        assertTrue(action is PokerAction.RaiseTo, "$action")
    }

    // ---- equity ----

    @Test
    fun equityMatchesKnownOdds() {
        // Aces against one random hand win about 85%.
        val table = deal(listOf(2000, 2000), button = 0, holes = mapOf(0 to "As Ah"))
        val aces = PokerEquity.estimate(PokerView.of(table), 4_000, Random(3), SearchBudget.Unlimited)
        assertEquals(4_000, aces.rollouts)
        assertTrue(aces.equity in 0.81..0.89, "${aces.equity}")
        // The nuts on the river win every rollout.
        val river = deal(listOf(2000, 2000), button = 0, holes = mapOf(1 to "Ah Kh"), board = "Qh Jh Th 4c 2d")
            .act(call, check).let(PokerRules::advance).act(check, check).let(PokerRules::advance).act(check, check).let(PokerRules::advance)
        assertEquals(1, river.h.toAct)
        assertEquals(1.0, PokerEquity.estimate(PokerView.of(river), 200, Random(1), SearchBudget.Unlimited).equity)
    }

    @Test
    fun rangesNarrowWithTheActionsSeen() {
        // Under the gun (3) raises, seat 4 calls the raise, seat 5 re-raises, the button folds.
        val table = deal(List(6) { 2000 }, button = 0).act(raise(60), call, raise(200), PokerAction.Fold)
        val view = PokerView.of(table)
        assertEquals(1, view.seat)
        val ranges = PokerEquity.narrowedRanges(view)
        assertEquals(setOf(2, 3, 4, 5), ranges.keys)
        assertEquals(-2.0, ranges.getValue(2).minScore) // the big blind has not acted
        assertEquals(8.0, ranges.getValue(3).minScore) // one raise
        assertEquals(6.0, ranges.getValue(4).minScore) // called a raise
        assertEquals(8.0, ranges.getValue(5).minScore)
        assertTrue(ranges.values.all { it.missKeep == 1.0 })
    }

    @Test
    fun anExhaustedBudgetStillGivesALegalAction() {
        val table = decisionPoints(3).first { it.h.street != Street.PREFLOP && !PokerRules.options(it.h)!!.canCheck }
        val view = PokerView.of(table)
        assertEquals(0, PokerEquity.estimate(view, 400, Random(1), SearchBudget { true }).rollouts)
        for (level in PokerAiLevel.entries) {
            assertTrue(PokerRules.isLegal(table, PokerStrategy.choose(view, level, Random(1), SearchBudget { true })))
        }
    }

    // ---- the runner: deadline and cancellation, never raw speed ----

    private val someTable by lazy { decisionPoints(11).first() }

    @Test
    fun theRunnerStopsAtTheDeadlineAndReturnsTheBestActionSoFar() = runTest {
        val clock = TestTimeSource()
        var steps = 0
        val slow = PokerSearch { view, _, _, budget ->
            // Each step costs 50 ms of test time; only the budget stops it.
            while (!budget.exhausted()) {
                steps++
                clock += 50.milliseconds
            }
            PokerStrategy.fallback(view)
        }
        val runner = DefaultPokerAiRunner(dispatcher = Dispatchers.Default, clock = clock, search = slow)
        val action = runner.choose(PokerView.of(someTable), PokerAiLevel.SHARP, seed = 1)
        assertTrue(PokerRules.isLegal(someTable, action))
        // 1 600 ms at 50 ms a step: the deadline, not the work, ended the search.
        assertEquals(32, steps)
    }

    @Test
    fun eachLevelHasItsOwnDeadline() = runTest {
        val expected = mapOf(PokerAiLevel.LOOSE to 900, PokerAiLevel.STEADY to 1_200, PokerAiLevel.SHARP to 1_600)
        for (level in PokerAiLevel.entries) {
            val clock = TestTimeSource()
            var spent = 0
            val search = PokerSearch { view, _, _, budget ->
                while (!budget.exhausted()) {
                    spent += 10
                    clock += 10.milliseconds
                }
                PokerStrategy.fallback(view)
            }
            DefaultPokerAiRunner(dispatcher = Dispatchers.Default, clock = clock, search = search).choose(PokerView.of(someTable), level, seed = 1)
            assertEquals(expected.getValue(level), spent, "$level")
        }
    }

    @Test
    fun theDeadlineCutsTheRealEquityEstimateShort() = runTest {
        val clock = TestTimeSource()
        var rollouts = 0
        val search = PokerSearch { view, level, random, budget ->
            val counted = SearchBudget {
                clock += 10.milliseconds
                budget.exhausted()
            }
            rollouts = PokerEquity.estimate(view, 10_000, random, counted).rollouts
            PokerStrategy.choose(view, level, random, budget)
        }
        DefaultPokerAiRunner(dispatcher = Dispatchers.Default, clock = clock, search = search).choose(PokerView.of(someTable), PokerAiLevel.LOOSE, seed = 1)
        // 900 ms at 10 ms a rollout.
        assertEquals(89, rollouts)
    }

    @Test
    fun theRunnerStopsWhenItsCoroutineIsCancelled() = runTest {
        val started = CompletableDeferred<Unit>()
        var sawExhausted = false
        val endless = PokerSearch { view, _, _, budget ->
            started.complete(Unit)
            while (!budget.exhausted()) {
                // The clock never moves: only cancellation can stop this.
            }
            sawExhausted = true
            PokerStrategy.fallback(view)
        }
        val runner = DefaultPokerAiRunner(dispatcher = Dispatchers.Default, clock = TestTimeSource(), search = endless)
        val job = async(Dispatchers.Default) { runner.choose(PokerView.of(someTable), PokerAiLevel.SHARP, seed = 1) }
        started.await()
        job.cancel()
        job.join()
        assertTrue(job.isCancelled)
        assertTrue(sawExhausted)
    }

    @Test
    fun theRealRunnerIsRepeatableAndLegalAtEveryLevel() = runTest {
        val runner = DefaultPokerAiRunner()
        for (table in decisionPoints(21).take(6)) {
            for (level in PokerAiLevel.entries) {
                val first = runner.choose(PokerView.of(table), level, seed = 99)
                assertTrue(PokerRules.isLegal(table, first), "$level $first")
                assertEquals(first, runner.choose(PokerView.of(table), level, seed = 99))
            }
        }
    }

    @Test
    fun startingHandScoresOrderTheClassicHands() {
        fun s(text: String) = ge.yet.game.poker.engine.cards(text).let { StartingHands.score(it[0], it[1]) }
        assertEquals(20.0, s("As Ah"))
        assertEquals(-1.0, s("7d 2c"))
        assertTrue(s("Ks Kh") > s("As Kd"))
        assertTrue(s("As Ks") > s("As Kd"))
        assertTrue(s("Js Ts") > s("Jd 8c"))
    }
}
