package ge.yet.game.backgammon.ai

import ge.yet.game.backgammon.domain.model.BackgammonGame
import ge.yet.game.backgammon.engine.BackgammonNetwork
import ge.yet.game.backgammon.engine.BackgammonRules
import ge.yet.game.backgammon.engine.MlpEvaluator
import ge.yet.game.backgammon.engine.MlpNetwork
import ge.yet.game.backgammon.engine.wildbg.eval.ContactInputsGen
import ge.yet.game.backgammon.engine.wildbg.eval.CompositeEvaluator
import kotlin.random.Random
import kotlin.time.Duration
import kotlin.time.TimeSource

/**
 * The R3 think-time benchmark (engine-decision.md). It measures; it never asserts a time,
 * so it cannot fail under machine load. Run it from an optimized build to get shipping
 * numbers: see docs/miniapp/proposals/game.backgammon/acceptance.md for how it was run on
 * the iOS simulator (release test binary) and the Android emulator (ART).
 */
internal object BackgammonBenchmark {
    data class Stats(val name: String, val samples: Int, val meanMillis: Double, val p95Millis: Double, val maxMillis: Double) {
        override fun toString(): String =
            "$name: n=$samples mean=${fmt(meanMillis)} ms p95=${fmt(p95Millis)} ms max=${fmt(maxMillis)} ms"
    }

    /** Turn-start positions (rolled) from seeded Club self-play: a realistic mix of contact, race and doubles. */
    fun samplePositions(games: Int, seed: Long = 77): List<BackgammonGame> {
        val positions = ArrayList<BackgammonGame>()
        val club = BackgammonSelfPlay.player(BackgammonAiLevel.CLUB, BackgammonSearch(Random(seed)))
        repeat(games) { index ->
            BackgammonSelfPlay.playGame(seed + index, club, club, validate = false, onTurn = { positions += it })
        }
        return positions
    }

    fun run(evaluator: CompositeEvaluator, contactNetwork: MlpNetwork, games: Int, log: (String) -> Unit): List<Stats> {
        val positions = samplePositions(games)
        log("benchmark: ${positions.size} turn-start positions from $games seeded Club games")
        val network = BackgammonNetwork(evaluator)
        val player = BackgammonNetworkPlayer(network)
        val results = mutableListOf<Stats>()

        // Warm-up (JIT on ART/JVM; caches everywhere).
        positions.take(20).forEach { BackgammonSearch(Random(1), player).choose(it, BackgammonAiLevel.STRONG, SearchBudget.Unlimited) }

        results += measure("move generator (wildbg finals + per-die analysis, one roll)", positions) { game ->
            BackgammonRules.legalPlays(game.board, game.sideToMove, game.dice!!)
        }
        val batchInputs = positions.take(40).map { BackgammonRules.toPosition(it.board, it.sideToMove) }
        val mlp = MlpEvaluator(contactNetwork, ContactInputsGen())
        results += measure("MlpEvaluator contact batch of 20", List(200) { it }) { index ->
            val start = (index * 3) % 20
            mlp.evalPositions(batchInputs.subList(start, start + 20))
        }
        results += measure("level 3 Club", positions) { game ->
            BackgammonSearch(Random(1)).choose(game, BackgammonAiLevel.CLUB, SearchBudget.Unlimited)
        }
        results += measure("level 4 Strong", positions) { game ->
            BackgammonSearch(Random(1), player).choose(game, BackgammonAiLevel.STRONG, SearchBudget.Unlimited)
        }
        val expertSample = positions.filterIndexed { index, _ -> index % 3 == 0 }
        results += measure("level 5 Expert (top 6, no deadline)", expertSample) { game ->
            BackgammonSearch(Random(1), player).choose(game, BackgammonAiLevel.EXPERT, SearchBudget.Unlimited)
        }
        val topFour = BackgammonNetworkPlayer(network, topPlays = 4)
        results += measure("level 5 Expert (top 4, no deadline)", expertSample) { game ->
            BackgammonSearch(Random(1), topFour).choose(game, BackgammonAiLevel.EXPERT, SearchBudget.Unlimited)
        }
        results.forEach { log(it.toString()) }
        return results
    }

    private fun <T> measure(name: String, inputs: List<T>, block: (T) -> Any?): Stats {
        val times = DoubleArray(inputs.size)
        var sink = 0
        inputs.forEachIndexed { index, input ->
            val mark = TimeSource.Monotonic.markNow()
            sink += block(input).hashCode()
            times[index] = mark.elapsedNow().toMillis()
        }
        if (sink == 42) println() // keep the results alive
        times.sort()
        val p95 = times[((times.size - 1) * 0.95).toInt()]
        return Stats(name, times.size, times.average(), p95, times.last())
    }

    private fun Duration.toMillis(): Double = inWholeNanoseconds / 1_000_000.0

    private fun fmt(value: Double): String {
        val scaled = kotlin.math.round(value * 100).toLong()
        return "${scaled / 100}.${(scaled % 100).toString().padStart(2, '0')}"
    }
}
