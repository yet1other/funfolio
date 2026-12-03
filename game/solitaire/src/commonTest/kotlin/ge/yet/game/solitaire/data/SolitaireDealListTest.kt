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

class SolitaireDealListTest {
    @Test
    fun eachListHas2000DistinctSeeds() {
        for (mode in DrawMode.entries) {
            val seeds = SolitaireDealSeeds.of(mode).toList()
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
            val seeds = SolitaireDealSeeds.of(mode).toList().shuffled(random).take(200)
            for (seed in seeds) {
                val result = SolitaireSolver.solve(SolitaireRules.newGame(seed, mode), SolverBudget(NODE_LIMIT))
                assertIs<SolverResult.Won>(result, "seed $seed ${mode.name}")
            }
        }
    }

    @Test
    fun theCursorWalksTheListAndWraps() {
        val deals = DefaultSolitaireDeals()
        val seeds = SolitaireDealSeeds.of(DrawMode.DRAW_3)
        assertEquals(seeds[0], deals.seed(DrawMode.DRAW_3, 0))
        assertEquals(seeds[1], deals.seed(DrawMode.DRAW_3, 1))
        assertEquals(seeds[0], deals.seed(DrawMode.DRAW_3, 2_000))
    }

    private companion object {
        /** The generator's limit: every kept seed was won within it. */
        const val NODE_LIMIT = 2_000_000L
    }
}
