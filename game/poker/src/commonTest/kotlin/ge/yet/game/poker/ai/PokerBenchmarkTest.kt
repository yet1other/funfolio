package ge.yet.game.poker.ai

import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Not a gate: a small run of [PokerBenchmark] that prints its numbers and asserts only that it
 * completes. The figures in acceptance.md come from a larger run.
 */
class PokerBenchmarkTest {
    @Test
    fun benchmarkRunsAndPrintsTimes() {
        val stats = PokerBenchmark.run(tables = 2) { println(it) }
        assertTrue(stats.all { it.samples > 0 })
    }
}
