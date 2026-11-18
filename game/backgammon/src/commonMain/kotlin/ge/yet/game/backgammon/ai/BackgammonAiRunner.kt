package ge.yet.game.backgammon.ai

import ge.yet.game.backgammon.domain.model.BackgammonGame
import ge.yet.game.backgammon.domain.model.BackgammonPlay
import ge.yet.game.backgammon.domain.model.CheckerMove
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.job
import kotlinx.coroutines.withContext
import kotlin.random.Random
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource

/**
 * Runs a search off the main thread. Cancelling the caller's coroutine stops it;
 * at the level's deadline the search returns its best play so far.
 */
internal interface BackgammonAiRunner {
    /** The AI's whole-turn play for the side to move of the rolled [game]. */
    suspend fun choose(game: BackgammonGame, level: BackgammonAiLevel): BackgammonPlay

    /** The Club evaluation's best next single move from where the turn stands, or null. */
    suspend fun hint(game: BackgammonGame): CheckerMove?
}

internal class DefaultBackgammonAiRunner(
    private val network: suspend () -> NetworkPlayer?,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val random: Random = Random.Default,
    private val clock: TimeSource = TimeSource.Monotonic,
) : BackgammonAiRunner {
    override suspend fun choose(game: BackgammonGame, level: BackgammonAiLevel): BackgammonPlay {
        val player = if (level.usesNetwork) network() else null
        return runSearch(level.maxThinkMillis) { budget -> BackgammonSearch(random, player).choose(game, level, budget) }
    }

    override suspend fun hint(game: BackgammonGame): CheckerMove? {
        if (game.dice == null || game.isOver) return null
        val level = BackgammonAiLevel.Hint
        return runSearch(level.maxThinkMillis) { budget ->
            BackgammonSearch(random).choose(game, level, budget).moves.firstOrNull()
        }
    }

    private suspend fun <T> runSearch(maxMillis: Long, block: (SearchBudget) -> T): T = withContext(dispatcher) {
        val job = coroutineContext.job
        val deadline = clock.markNow() + maxMillis.milliseconds
        val result = block(SearchBudget { !job.isActive || deadline.hasPassedNow() })
        ensureActive()
        result
    }
}
