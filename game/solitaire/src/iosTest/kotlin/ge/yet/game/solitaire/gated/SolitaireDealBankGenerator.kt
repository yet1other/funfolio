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
 * Generates `data/SolitaireDealSeeds.kt`. Gated: runs only when the environment variable
 * `SOLITAIRE_GENERATE_DEALS` names the output file. The exact command
 * is in the module's AGENTS.md.
 *
 * Candidates come from a fixed SplitMix64 stream ([MASTER_SEED]) as 32-bit seeds. A seed is
 * kept only when the solver returns a replay-checked win within [NODE_LIMIT] visits and
 * [SECONDS_PER_SEED] seconds; candidates are tried in order until [COUNT] are kept.
 */
class SolitaireDealBankGenerator {
    @Test
    fun generate() {
        val path = gatedEnv("SOLITAIRE_GENERATE_DEALS") ?: return
        val lists = DrawMode.entries.associateWith { mode ->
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
            println(
                "DEALBANK ${mode.name}: kept ${kept.size} of $candidates candidates " +
                    "(${(share * 100).toLong() / 100.0} %), no win $noWin, dropped by limit $unknown, " +
                    "${started.elapsedNow().inWholeSeconds} s",
            )
            assertTrue(kept.size == COUNT)
            kept
        }
        writeTextFile(path, source(draw1 = lists.getValue(DrawMode.DRAW_1), draw3 = lists.getValue(DrawMode.DRAW_3)))
    }

    private fun source(draw1: List<Long>, draw3: List<Long>): String = """
        |package ge.yet.game.solitaire.data
        |
        |import ge.yet.game.solitaire.domain.model.DrawMode
        |
        |/**
        | * The seeds of the deals that the solver won, in the generator's (pseudo-random) order.
        | * Written by `SolitaireDealBankGenerator`; do not edit by hand.
        | *
        | * Generator $GENERATOR_VERSION, master seed $MASTER_SEED, lonelybot $SOLVER_COMMIT,
        | * limits $NODE_LIMIT visits / $SECONDS_PER_SEED s.
        | */
        |internal object SolitaireDealSeeds {
        |    private val draw1 = longArrayOf(
        |${rows(draw1)}
        |    )
        |
        |    private val draw3 = longArrayOf(
        |${rows(draw3)}
        |    )
        |
        |    fun of(mode: DrawMode): LongArray = when (mode) {
        |        DrawMode.DRAW_1 -> draw1
        |        DrawMode.DRAW_3 -> draw3
        |    }
        |}
        |
    """.trimMargin()

    private fun rows(seeds: List<Long>): String =
        seeds.chunked(10).joinToString("\n") { row -> row.joinToString(prefix = "|        ", postfix = ",") }.removePrefix("|")

    companion object {
        const val GENERATOR_VERSION = 1
        const val MASTER_SEED = 0x5011_7A1E_2026_1202L
        const val SOLVER_COMMIT = "41023bcd7cd9ea90bfbe9540d0220289b564e3fb"
        const val COUNT = 2_000
        const val NODE_LIMIT = 2_000_000L
        const val SECONDS_PER_SEED = 10
    }
}
