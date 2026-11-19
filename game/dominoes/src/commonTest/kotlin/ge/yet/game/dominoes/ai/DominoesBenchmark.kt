package ge.yet.game.dominoes.ai

import ge.yet.game.dominoes.domain.model.DominoesRound
import ge.yet.game.dominoes.engine.DominoesRules
import kotlin.random.Random
import kotlin.time.Duration
import kotlin.time.TimeSource

/**
 * The think-time benchmark. It measures and never asserts a time, so it cannot fail under
 * machine load. Run it from an optimized build for shipping numbers (see
 * docs/miniapp/proposals/game.dominoes/acceptance.md).
 */
internal object DominoesBenchmark {
    data class Stats(val name: String, val samples: Int, val meanMillis: Double, val p95Millis: Double, val maxMillis: Double) {
        override fun toString(): String =
            "$name: n=$samples mean=${fmt(meanMillis)} ms p95=${fmt(p95Millis)} ms max=${fmt(maxMillis)} ms"
    }

    /** Turn positions with a real choice (two or more legal plays) from seeded Club matches with 2, 3 and 4 players. */
    fun samplePositions(matches: Int, seed: Long = 77): List<DominoesRound> {
        val positions = ArrayList<DominoesRound>()
        repeat(matches) { index ->
            val players = 2 + index % 3
            DominoesSelfPlay.playMatch(seed + index, List(players) { DominoesAiLevel.CLUB }, onTurn = { match ->
                if (DominoesRules.legalPlays(match.round).size >= 2) positions += match.round
            })
        }
        return positions
    }

    fun run(matches: Int, log: (String) -> Unit): List<Stats> {
        val positions = samplePositions(matches)
        log("benchmark: ${positions.size} positions with a choice from $matches seeded Club matches")
        // Warm-up (JIT on ART/JVM; caches everywhere).
        positions.take(10).forEach { choose(it, DominoesAiLevel.EXPERT) }
        val results = mutableListOf<Stats>()
        for (level in DominoesAiLevel.entries.filter { it != DominoesAiLevel.EXPERT }) {
            results += measure("level ${level.number} ${level.name}", positions) { choose(it, level) }
        }
        val expertSample = positions.filterIndexed { index, _ -> index % 2 == 0 }
        results += measure("level 5 EXPERT (200 deals, no deadline)", expertSample) { choose(it, DominoesAiLevel.EXPERT) }
        results.forEach { log(it.toString()) }
        return results
    }

    /** Seeded duels: the share of two-player matches [strong] wins against [weak], seats alternating. */
    fun duel(strong: DominoesAiLevel, weak: DominoesAiLevel, matches: Int, seed: Long = 500): Double {
        var won = 0
        repeat(matches) { index ->
            val strongSeat = index % 2
            val levels = if (strongSeat == 0) listOf(strong, weak) else listOf(weak, strong)
            val match = DominoesSelfPlay.playMatch(seed + index, levels)
            if (match.result!!.winner == strongSeat) won++
        }
        return won.toDouble() / matches
    }

    private fun choose(round: DominoesRound, level: DominoesAiLevel) =
        DominoesStrategy.choose(DominoesView.of(round), level, Random(1), SearchBudget.Unlimited)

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
