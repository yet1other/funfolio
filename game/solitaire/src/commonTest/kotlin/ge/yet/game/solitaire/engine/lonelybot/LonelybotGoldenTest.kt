package ge.yet.game.solitaire.engine.lonelybot

import kotlin.test.Test
import kotlin.test.assertEquals

/** Counts what upstream `lonecli`'s AtomicSearchStats counts. */
internal class CountingStats : SearchStatistics {
    var totalVisit = 0L
    var uniqueVisit = 0L
    var maxDepth = 0

    override fun hitAState(depth: Int) {
        if (depth > maxDepth) maxDepth = depth
        totalVisit += 1
    }

    override fun hitUniqueState(depth: Int, nMoves: Int) {
        uniqueVisit += 1
    }

    override fun finishMove(depth: Int) {}
}

/**
 * The port's fidelity: for Klondike-Solver seeds, the result and the exact search counts (total
 * visits, unique states, maximum depth) equal upstream's. Any change in move generation,
 * pruning, encoding or move order changes the counts. Here: every golden seed up to
 * [BUDGET] total visits; the full 2 × 1 000 seeds run in the gated host test.
 */
class LonelybotGoldenTest {
    @Test
    fun draw1MatchesUpstream() = check(1)

    @Test
    fun draw3MatchesUpstream() = check(3)

    private fun check(drawStep: Int) {
        val rows = LonelybotGolden.rows(drawStep).filter { it.totalVisit <= BUDGET }.take(LIMIT)
        for (row in rows) assertGolden(row, drawStep)
    }

    companion object {
        const val BUDGET = 50_000L
        const val LIMIT = 150

        internal fun assertGolden(row: LonelybotGolden.Row, drawStep: Int) {
            val game = Solitaire.new(ksShuffle(row.seed), drawStep)
            val stats = CountingStats()
            val (result, _) = solveWithTracking(game, stats, DefaultTerminateSignal)
            val label = "K-${row.seed} draw $drawStep"
            assertEquals(if (row.solved) SearchResult.Solved else SearchResult.Unsolvable, result, label)
            assertEquals(row.totalVisit, stats.totalVisit, "$label total visits")
            assertEquals(row.uniqueVisit, stats.uniqueVisit, "$label unique visits")
            assertEquals(row.maxDepth, stats.maxDepth, "$label max depth")
        }
    }
}
