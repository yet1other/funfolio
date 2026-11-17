package ge.yet.game.checkers.ai

import dev.zacsweers.metro.Inject
import ge.yet.game.checkers.domain.rules.CheckersMove
import ge.yet.game.checkers.domain.rules.CheckersRules
import ge.yet.game.checkers.engine.draughts.Engine
import ge.yet.game.checkers.engine.draughts.Rules
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

/** Runs the ported engine off the main thread; cancelling the caller's coroutine stops it. */
internal fun interface CheckersAiRunner {
    suspend fun think(position: CheckersRules, level: CheckersAiLevel, hint: Boolean): CheckersMove?
}

/**
 * The checkers AI is the ported [Engine] (alpha-beta, iterative deepening, time
 * limit, cancellation); no second AI is written. A coroutine waits beside the
 * search and calls [Engine.cancel] when the caller is cancelled (Undo, Back,
 * hide, teardown), so the blocking search returns at once.
 */
@Inject
internal class DefaultCheckersAiRunner : CheckersAiRunner {
    private val random = Random.Default

    override suspend fun think(position: CheckersRules, level: CheckersAiLevel, hint: Boolean): CheckersMove? {
        val snapshot = position.position
        val engine = Engine(Rules.RUSSIAN, random).setTimeLimitMillis(level.maxThinkMillis)
        val raw = coroutineScope {
            val watcher = launch {
                try {
                    awaitCancellation()
                } finally {
                    engine.cancel()
                }
            }
            try {
                withContext(Dispatchers.Default) {
                    if (hint) engine.bestMove(snapshot, level.engineLevel.depth()) else engine.bestMove(snapshot, level.engineLevel)
                }
            } finally {
                watcher.cancel()
            }
        } ?: return null
        return position.legalMoves().firstOrNull { it.path == raw.path().toList() }
    }
}
