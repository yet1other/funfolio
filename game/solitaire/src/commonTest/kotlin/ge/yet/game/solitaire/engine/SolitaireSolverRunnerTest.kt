package ge.yet.game.solitaire.engine

import ge.yet.game.solitaire.domain.model.DrawMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TestTimeSource

/** Deadline and cancellation behaviour, with a fake clock and fake searches: no raw durations. */
class SolitaireSolverRunnerTest {
    private val state = SolitaireRules.newGame(7, DrawMode.DRAW_1)

    @Test
    fun deadlineStopsTheSearchAndGivesUnknown() = runTest {
        val clock = TestTimeSource()
        var polls = 0
        val runner = DefaultSolitaireSolverRunner(
            dispatcher = StandardTestDispatcher(testScheduler),
            clock = clock,
            search = { _, budget ->
                while (!budget.stop()) {
                    polls += 1
                    clock += 10.milliseconds
                }
                SolverResult.Unknown
            },
        )
        val result = runner.solve(state, SolitaireHintBudget.DEADLINE_MILLIS, SolitaireHintBudget.NODE_LIMIT)
        assertEquals(SolverResult.Unknown, result)
        assertEquals(40, polls)
    }

    @Test
    fun resultBeforeTheDeadlineIsKept() = runTest {
        val won = SolverResult.Won(emptyList())
        val runner = DefaultSolitaireSolverRunner(
            dispatcher = StandardTestDispatcher(testScheduler),
            clock = TestTimeSource(),
            search = { _, budget ->
                assertEquals(SolitaireHintBudget.NODE_LIMIT, budget.nodeLimit)
                won
            },
        )
        assertEquals(won, runner.solve(state, SolitaireHintBudget.DEADLINE_MILLIS, SolitaireHintBudget.NODE_LIMIT))
    }

    @Test
    fun cancellingTheCallerStopsTheSearch() = runTest {
        val started = CompletableDeferred<Unit>()
        val stopped = CompletableDeferred<Unit>()
        val runner = DefaultSolitaireSolverRunner(
            dispatcher = Dispatchers.Default,
            clock = TestTimeSource(), // never reaches the deadline
            search = { _, budget ->
                started.complete(Unit)
                while (!budget.stop()) Unit
                stopped.complete(Unit)
                SolverResult.Unknown
            },
        )
        val call = async(Dispatchers.Default) { runner.solve(state, 400, Long.MAX_VALUE) }
        started.await()
        call.cancel()
        withTimeout(60_000) { stopped.await() }
        assertFailsWith<CancellationException> { call.await() }
        assertTrue(call.isCancelled)
    }

    @Test
    fun realSolverStopsOnCancellation() = runTest {
        val runner = DefaultSolitaireSolverRunner(dispatcher = Dispatchers.Default, clock = TestTimeSource())
        val hard = SolitaireRules.start(KsFixtures.deckString(KsFixtures.IMPOSSIBLE_DECK, DrawMode.DRAW_3))
        val call = async(Dispatchers.Default) { runner.solve(hard, 400, Long.MAX_VALUE) }
        call.cancel()
        assertFailsWith<CancellationException> { call.await() }
    }
}
