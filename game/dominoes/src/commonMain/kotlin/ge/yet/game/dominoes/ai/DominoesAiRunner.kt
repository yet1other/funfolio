package ge.yet.game.dominoes.ai

import ge.yet.game.dominoes.domain.model.DominoesMove
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.job
import kotlinx.coroutines.withContext
import kotlin.random.Random
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource

/** The search function behind the runner; tests replace it. */
internal fun interface DominoesSearch {
    fun choose(view: DominoesView, level: DominoesAiLevel, random: Random, budget: SearchBudget): DominoesMove.Play
}

/**
 * Runs a search off the main thread. Cancelling the caller's coroutine stops it (it then throws
 * [kotlinx.coroutines.CancellationException]); at the level's deadline the search returns its
 * best tile so far.
 */
internal interface DominoesAiRunner {
    suspend fun choose(view: DominoesView, level: DominoesAiLevel): DominoesMove.Play
}

internal class DefaultDominoesAiRunner(
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val random: Random = Random.Default,
    private val clock: TimeSource = TimeSource.Monotonic,
    private val search: DominoesSearch = DominoesSearch(DominoesStrategy::choose),
) : DominoesAiRunner {
    override suspend fun choose(view: DominoesView, level: DominoesAiLevel): DominoesMove.Play = withContext(dispatcher) {
        val job = coroutineContext.job
        val deadline = clock.markNow() + level.maxThinkMillis.milliseconds
        val play = search.choose(view, level, random, SearchBudget { !job.isActive || deadline.hasPassedNow() })
        ensureActive()
        play
    }
}
