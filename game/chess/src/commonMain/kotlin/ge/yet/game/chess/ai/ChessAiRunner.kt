package ge.yet.game.chess.ai

import dev.zacsweers.metro.Inject
import ge.yet.game.chess.domain.rules.ChessMove
import ge.yet.game.chess.domain.rules.ChessRules
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlin.random.Random

/** Runs a search off the main thread; cancelling the caller's coroutine stops it. */
internal fun interface ChessAiRunner {
    suspend fun think(position: ChessRules, level: ChessAiLevel, withNoise: Boolean): ChessMove?
}

/** Runs [ChessSearch] on [Dispatchers.Default], checking the coroutine's job every 2048 nodes. */
internal class DefaultChessAiRunner @Inject constructor() : ChessAiRunner {
    private val random = Random.Default

    override suspend fun think(position: ChessRules, level: ChessAiLevel, withNoise: Boolean): ChessMove? {
        val copy = position.copy()
        return withContext(Dispatchers.Default) {
            val job = currentCoroutineContext()[Job]
            val result = ChessSearch(random).search(copy, level, isActive = { job?.isActive != false }, withNoise = withNoise)
            currentCoroutineContext().ensureActive()
            result.move
        }
    }
}
