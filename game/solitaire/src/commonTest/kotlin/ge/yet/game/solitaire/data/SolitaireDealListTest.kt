package ge.yet.game.solitaire.data

import ge.yet.game.solitaire.domain.model.DrawMode
import ge.yet.game.solitaire.engine.SolitaireRules
import ge.yet.game.solitaire.engine.SolitaireSolver
import ge.yet.game.solitaire.engine.SolverBudget
import ge.yet.game.solitaire.engine.SolverResult
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** The platform's reader of the real moko files (the deal-list test reads what the app reads). */
internal expect fun testDealFiles(): SolitaireDealFiles

class SolitaireDealListTest {
    private fun list(mode: DrawMode): List<Long> =
        SolitaireDealList.parse(if (mode == DrawMode.DRAW_1) testDealFiles().draw1() else testDealFiles().draw3())

    @Test
    fun eachListHas2000DistinctSeedsAndAHeader() {
        for (mode in DrawMode.entries) {
            val text = if (mode == DrawMode.DRAW_1) testDealFiles().draw1() else testDealFiles().draw3()
            val header = text.lineSequence().first()
            assertTrue(header.startsWith("# solitaire deals ${mode.name}"), header)
            assertTrue("41023bcd7cd9ea90bfbe9540d0220289b564e3fb" in header, header)
            val seeds = list(mode)
            assertEquals(2_000, seeds.size)
            assertEquals(2_000, seeds.toSet().size)
            assertTrue(seeds.all { it in 0 until (1L shl 32) })
        }
    }

    /** Brief: re-solve 200 random seeds from each list; every one is won, with the replay check. */
    @Test
    fun twoHundredRandomSeedsFromEachListAreWon() {
        val random = Random(2026_12_02)
        for (mode in DrawMode.entries) {
            val seeds = list(mode).shuffled(random).take(200)
            for (seed in seeds) {
                val result = SolitaireSolver.solve(SolitaireRules.newGame(seed, mode), SolverBudget(NODE_LIMIT))
                assertIs<SolverResult.Won>(result, "seed $seed ${mode.name}")
            }
        }
    }

    @Test
    fun theCursorWalksTheListAndWraps() {
        val deals = DefaultSolitaireDeals(testDealFiles())
        val seeds = list(DrawMode.DRAW_3)
        assertEquals(seeds[0], deals.seed(DrawMode.DRAW_3, 0))
        assertEquals(seeds[1], deals.seed(DrawMode.DRAW_3, 1))
        assertEquals(seeds[0], deals.seed(DrawMode.DRAW_3, 2_000))
    }

    @Test
    fun parseSkipsTheHeaderAndBlankLines() {
        assertEquals(listOf(12L, 34L), SolitaireDealList.parse("# header\n12\n\n34\n"))
    }

    private companion object {
        /** The generator's limit: every kept seed was won within it. */
        const val NODE_LIMIT = 2_000_000L
    }
}
