package ge.yet.game.dominoes.ai

import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Not a gate: a small run of [DominoesBenchmark] that prints its numbers and asserts only that
 * it completes. The figures in acceptance.md come from larger, optimized runs.
 */
class DominoesBenchmarkTest {
    @Test
    fun benchmarkRunsAndPrintsTimes() {
        val stats = DominoesBenchmark.run(matches = 1) { println(it) }
        assertTrue(stats.all { it.samples > 0 })
    }
}
