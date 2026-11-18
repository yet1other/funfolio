package ge.yet.game.backgammon.data

import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import ge.yet.game.backgammon.engine.MlpEvaluator
import ge.yet.game.backgammon.engine.wildbg.eval.CompositeEvaluator
import ge.yet.game.miniapp.metro.MiniAppSessionScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Reads the two converted network files (moko file resources); provided per platform. */
internal interface BackgammonWeightFiles {
    fun contact(): ByteArray
    fun race(): ByteArray
}

/**
 * The level 4–5 evaluator, loaded once per session off the main thread on first use.
 * A load failure is remembered as null: the AI then falls back to level 3.
 */
@Inject
@SingleIn(MiniAppSessionScope::class)
internal class BackgammonNetworks(private val files: BackgammonWeightFiles) {
    private val mutex = Mutex()
    private var loaded = false
    private var evaluator: CompositeEvaluator? = null

    suspend fun evaluator(): CompositeEvaluator? = mutex.withLock {
        if (!loaded) {
            evaluator = try {
                withContext(Dispatchers.Default) { MlpEvaluator.composite(files.contact(), files.race()) }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                null
            }
            loaded = true
        }
        evaluator
    }
}
