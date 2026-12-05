package ge.yet.game.poker.ai

import ge.yet.game.poker.domain.model.PokerTable
import kotlin.random.Random
import kotlin.time.Duration
import kotlin.time.TimeSource

/**
 * The think-time benchmark. It measures and never asserts a time, so it cannot fail under
 * machine load. The level's full rollout count, no deadline.
 */
internal object PokerBenchmark {
    data class Stats(val name: String, val samples: Int, val meanMillis: Double, val p95Millis: Double, val maxMillis: Double) {
        override fun toString(): String =
            "$name: n=$samples mean=${fmt(meanMillis)} ms p95=${fmt(p95Millis)} ms max=${fmt(maxMillis)} ms"
    }

    /** Decision points from seeded Steady tables of 2 to 6 seats (quick rollouts to find them). */
    fun samplePositions(tables: Int, handsPerTable: Int = 12, seed: Long = 77): List<PokerTable> {
        val positions = ArrayList<PokerTable>()
        repeat(tables) { index ->
            val seats = 2 + index % 5
            PokerSelfPlay.playTable(seed + index, List(seats) { PokerAiLevel.STEADY }, maxHands = handsPerTable, rollouts = 20, onDecision = { positions += it })
        }
        return positions
    }

    fun run(tables: Int, log: (String) -> Unit): List<Stats> {
        val positions = samplePositions(tables)
        log("benchmark: ${positions.size} decisions from $tables seeded tables")
        positions.take(20).forEach { choose(it, PokerAiLevel.SHARP) } // warm-up
        val results = PokerAiLevel.entries.map { level ->
            measure("level ${level.number} ${level.name} (${level.rollouts} rollouts, no deadline)", positions) { choose(it, level) }
        }
        results.forEach { log(it.toString()) }
        return results
    }

    private fun choose(table: PokerTable, level: PokerAiLevel) =
        PokerStrategy.choose(PokerView.of(table), level, Random(1), SearchBudget.Unlimited)

    private fun <T> measure(name: String, inputs: List<T>, block: (T) -> Any?): Stats {
        val times = DoubleArray(inputs.size)
        var sink = 0
        inputs.forEachIndexed { index, input ->
            val mark = TimeSource.Monotonic.markNow()
            sink += block(input).hashCode()
            times[index] = mark.elapsedNow().toMillis()
        }
        if (sink == 42) println() // keeps the results alive
        times.sort()
        val p95 = times[((times.size - 1) * 0.95).toInt()]
        return Stats(name, times.size, times.average(), p95, times.last())
    }

    private fun Duration.toMillis(): Double = inWholeNanoseconds / 1_000_000.0

    fun fmt(value: Double): String {
        val scaled = kotlin.math.round(value * 100).toLong()
        return "${scaled / 100}.${(scaled % 100).toString().padStart(2, '0')}"
    }
}
