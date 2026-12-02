package ge.yet.game.solitaire.gated

import ge.yet.game.solitaire.domain.model.DrawMode
import ge.yet.game.solitaire.engine.SolitaireRng
import ge.yet.game.solitaire.engine.SolitaireRules
import ge.yet.game.solitaire.engine.SolitaireSolver
import ge.yet.game.solitaire.engine.SolverBudget
import ge.yet.game.solitaire.engine.SolverResult
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

/**
 * Generates `files/solitaire_deals_draw1.txt` and `_draw3.txt`. Gated: runs only when the
 * environment variable `SOLITAIRE_GENERATE_DEALS` names the output directory. The exact command
 * is in the module's AGENTS.md.
 *
 * Candidates come from a fixed SplitMix64 stream ([MASTER_SEED]) as 32-bit seeds. A seed is
 * kept only when the solver returns a replay-checked win within [NODE_LIMIT] visits and
 * [SECONDS_PER_SEED] seconds; candidates are tried in order until [COUNT] are kept.
 */
class SolitaireDealBankGenerator {
    @Test
    fun generate() {
        val dir = gatedEnv("SOLITAIRE_GENERATE_DEALS") ?: return
        for (mode in DrawMode.entries) {
            val kept = ArrayList<Long>(COUNT)
            var candidates = 0
            var noWin = 0
            var unknown = 0
            var state = MASTER_SEED
            val started = TimeSource.Monotonic.markNow()
            while (kept.size < COUNT) {
                val (bits, next) = SolitaireRng.next(state)
                state = next
                val seed = bits ushr 32
                candidates += 1
                val deal = SolitaireRules.newGame(seed, mode)
                val deadline = TimeSource.Monotonic.markNow() + SECONDS_PER_SEED.seconds
                when (SolitaireSolver.solve(deal, SolverBudget(NODE_LIMIT) { deadline.hasPassedNow() })) {
                    is SolverResult.Won -> kept += seed
                    SolverResult.NoWin -> noWin += 1
                    SolverResult.Unknown -> unknown += 1
                }
            }
            val share = kept.size * 100.0 / candidates
            val header = "# solitaire deals ${mode.name}: generator $GENERATOR_VERSION, master seed $MASTER_SEED, " +
                "lonelybot $SOLVER_COMMIT, limits $NODE_LIMIT visits / $SECONDS_PER_SEED s"
            val name = if (mode == DrawMode.DRAW_1) "solitaire_deals_draw1.txt" else "solitaire_deals_draw3.txt"
            writeTextFile("$dir/$name", (listOf(header) + kept.map(Long::toString)).joinToString("\n", postfix = "\n"))
            println(
                "DEALBANK ${mode.name}: kept ${kept.size} of $candidates candidates " +
                    "(${(share * 100).toLong() / 100.0} %), no win $noWin, dropped by limit $unknown, " +
                    "${started.elapsedNow().inWholeSeconds} s",
            )
            assertTrue(kept.size == COUNT)
        }
    }

    companion object {
        const val GENERATOR_VERSION = 1
        const val MASTER_SEED = 0x5011_7A1E_2026_1202L
        const val SOLVER_COMMIT = "41023bcd7cd9ea90bfbe9540d0220289b564e3fb"
        const val COUNT = 2_000
        const val NODE_LIMIT = 2_000_000L
        const val SECONDS_PER_SEED = 10
    }
}
