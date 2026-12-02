package ge.yet.game.solitaire.gated

import ge.yet.game.solitaire.data.SolitaireDealList
import ge.yet.game.solitaire.di.IosSolitaireDealFiles
import ge.yet.game.solitaire.domain.model.DrawMode
import ge.yet.game.solitaire.domain.model.SolitaireState
import ge.yet.game.solitaire.engine.SolitaireHintBudget
import ge.yet.game.solitaire.engine.SolitaireRules
import ge.yet.game.solitaire.engine.SolitaireSolver
import ge.yet.game.solitaire.engine.SolverBudget
import ge.yet.game.solitaire.engine.SolverResult
import kotlin.test.Test
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource

/**
 * The solver benchmark: not a gate. Runs only when `SOLITAIRE_BENCHMARK` is set (the command is
 * in the module's AGENTS.md) and prints one `BENCH` line per measurement:
 * - whole deals from the lists, solved from the deal (the deal-bank limit, 2 000 000 visits);
 * - Hint from mid-game positions (20 moves along the winning line) with Hint's own budget.
 */
class SolitaireSolverBenchmark {
    @Test
    fun benchmark() {
        gatedEnv("SOLITAIRE_BENCHMARK") ?: return
        val deals = gatedEnv("SOLITAIRE_BENCHMARK_DEALS")?.toIntOrNull() ?: 100
        for (mode in DrawMode.entries) {
            val text = if (mode == DrawMode.DRAW_1) IosSolitaireDealFiles.draw1() else IosSolitaireDealFiles.draw3()
            val seeds = SolitaireDealList.parse(text).take(deals)
            val times = ArrayList<Duration>()
            var visits = 0L
            val lines = ArrayList<Pair<SolitaireState, Int>>()
            for (seed in seeds) {
                val start = SolitaireRules.newGame(seed, mode)
                val stats = SolitaireSolver.Stats()
                val mark = TimeSource.Monotonic.markNow()
                val result = SolitaireSolver.solve(start, SolverBudget(2_000_000), stats)
                times += mark.elapsedNow()
                visits += stats.visits
                if (result is SolverResult.Won) lines += start to 0
                if (result is SolverResult.Won && result.moves.size > MID_GAME) {
                    lines[lines.lastIndex] = result.moves.take(MID_GAME).fold(start, SolitaireRules::apply) to MID_GAME
                }
            }
            report("deal ${mode.name}", times, visits)

            val hintTimes = ArrayList<Duration>()
            var hintVisits = 0L
            var inTime = 0
            for ((position, _) in lines) {
                val stats = SolitaireSolver.Stats()
                val mark = TimeSource.Monotonic.markNow()
                val deadline = mark + SolitaireHintBudget.DEADLINE_MILLIS.milliseconds
                val result = SolitaireSolver.solve(position, SolverBudget(SolitaireHintBudget.NODE_LIMIT) { deadline.hasPassedNow() }, stats)
                hintTimes += mark.elapsedNow()
                hintVisits += stats.visits
                if (result is SolverResult.Won) inTime += 1
            }
            report("hint ${mode.name} (after $MID_GAME moves)", hintTimes, hintVisits)
            println("BENCH hint ${mode.name}: won within ${SolitaireHintBudget.DEADLINE_MILLIS} ms in $inTime of ${lines.size}")
        }
    }

    private fun report(label: String, times: List<Duration>, visits: Long) {
        val sorted = times.sorted()
        fun at(q: Double) = sorted[((sorted.size - 1) * q).toInt()].inWholeMicroseconds / 1000.0
        val total = times.fold(Duration.ZERO) { a, b -> a + b }
        val rate = if (total.inWholeMilliseconds > 0) visits * 1000 / total.inWholeMilliseconds else 0
        println(
            "BENCH $label: n ${times.size}, median ${at(0.5)} ms, p90 ${at(0.9)} ms, p99 ${at(0.99)} ms, " +
                "max ${at(1.0)} ms, total ${total.inWholeMilliseconds} ms, $rate visits/s",
        )
    }

    private companion object {
        const val MID_GAME = 20
    }
}
