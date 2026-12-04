package ge.yet.game.poker.ai

import ge.yet.game.poker.domain.model.PokerAction
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.job
import kotlinx.coroutines.withContext
import kotlin.random.Random
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource

/** The search function behind the runner; tests replace it. */
internal fun interface PokerSearch {
    fun choose(view: PokerView, level: PokerAiLevel, random: Random, budget: SearchBudget): PokerAction
}

/**
 * Runs an AI decision off the main thread. Cancelling the caller's coroutine stops it (it then
 * throws [kotlinx.coroutines.CancellationException]); at the level's deadline
 * ([PokerAiLevel.thinkMaxMillis]) the equity estimate stops and the decision uses the rollouts
 * done so far. [seed] makes the decision repeatable (the bluffs and the rollouts).
 */
internal interface PokerAiRunner {
    suspend fun choose(view: PokerView, level: PokerAiLevel, seed: Long): PokerAction
}

internal class DefaultPokerAiRunner(
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val clock: TimeSource = TimeSource.Monotonic,
    private val search: PokerSearch = PokerSearch { view, level, random, budget -> PokerStrategy.choose(view, level, random, budget) },
) : PokerAiRunner {
    override suspend fun choose(view: PokerView, level: PokerAiLevel, seed: Long): PokerAction = withContext(dispatcher) {
        val job = coroutineContext.job
        val deadline = clock.markNow() + level.thinkMaxMillis.milliseconds
        val action = search.choose(view, level, Random(seed), SearchBudget { !job.isActive || deadline.hasPassedNow() })
        ensureActive()
        action
    }
}
