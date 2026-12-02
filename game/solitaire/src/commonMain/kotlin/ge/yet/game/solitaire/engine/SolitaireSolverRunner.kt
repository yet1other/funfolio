package ge.yet.game.solitaire.engine

import ge.yet.game.solitaire.domain.model.SolitaireState
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.job
import kotlinx.coroutines.withContext
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource

/** The search behind the runner; tests replace it. */
internal fun interface SolitaireSearch {
    fun solve(state: SolitaireState, budget: SolverBudget): SolverResult
}

/**
 * Runs the solver off the main thread. Cancelling the caller's coroutine (Back, hide, a new
 * move, teardown) stops the search within [SolverBudget.CHECK_EVERY] visits and throws
 * [kotlinx.coroutines.CancellationException]; at the deadline the search stops and the result
 * is [SolverResult.Unknown] unless it already finished.
 */
internal interface SolitaireSolverRunner {
    suspend fun solve(state: SolitaireState, deadlineMillis: Long, nodeLimit: Long): SolverResult
}

internal class DefaultSolitaireSolverRunner(
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val clock: TimeSource = TimeSource.Monotonic,
    private val search: SolitaireSearch = SolitaireSearch { state, budget -> SolitaireSolver.solve(state, budget) },
) : SolitaireSolverRunner {
    override suspend fun solve(state: SolitaireState, deadlineMillis: Long, nodeLimit: Long): SolverResult =
        withContext(dispatcher) {
            val job = coroutineContext.job
            val deadline = clock.markNow() + deadlineMillis.milliseconds
            val result = search.solve(state, SolverBudget(nodeLimit) { !job.isActive || deadline.hasPassedNow() })
            ensureActive()
            result
        }
}

/** Hint's limits (brief: 400 ms; the node limit caps memory on a slow device). */
internal object SolitaireHintBudget {
    const val DEADLINE_MILLIS = 400L
    const val NODE_LIMIT = 2_000_000L
}
