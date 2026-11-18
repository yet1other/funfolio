package ge.yet.game.backgammon.ai

import ge.yet.game.backgammon.engine.wildbg.eval.TestNetworks
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Not a gate: a small run of [BackgammonBenchmark] that prints its numbers and asserts only
 * that it completes. The R3 figures in acceptance.md come from larger, optimized runs.
 */
class BackgammonBenchmarkTest {
    @Test
    fun benchmarkRunsAndPrintsTimes() {
        val stats = BackgammonBenchmark.run(TestNetworks.composite(), TestNetworks.contactNetwork, games = 1) { println(it) }
        assertTrue(stats.all { it.samples > 0 })
    }
}
