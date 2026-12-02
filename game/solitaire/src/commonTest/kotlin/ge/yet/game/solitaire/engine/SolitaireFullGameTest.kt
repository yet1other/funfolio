package ge.yet.game.solitaire.engine

import ge.yet.game.solitaire.data.SolitaireDealList
import ge.yet.game.solitaire.data.testDealFiles
import ge.yet.game.solitaire.domain.model.DrawMode
import ge.yet.game.solitaire.domain.model.Move
import ge.yet.game.solitaire.domain.model.SolitaireState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/**
 * Brief: the solver plays 200 seeded deals from each list to the win; every move is legal, the
 * score matches the score table (computed here independently of the rules engine), and Undo of
 * the whole game returns the first deal.
 */
class SolitaireFullGameTest {
    @Test
    fun drawOneDealsArePlayedToTheWin() = playDeals(DrawMode.DRAW_1)

    @Test
    fun drawThreeDealsArePlayedToTheWin() = playDeals(DrawMode.DRAW_3)

    private fun playDeals(mode: DrawMode) {
        val text = if (mode == DrawMode.DRAW_1) testDealFiles().draw1() else testDealFiles().draw3()
        val seeds = SolitaireDealList.parse(text).take(DEALS)
        assertEquals(DEALS, seeds.size)
        for (seed in seeds) playDeal(seed, mode)
    }

    private fun playDeal(seed: Long, mode: DrawMode) {
        val start = SolitaireRules.newGame(seed, mode)
        val line = assertIs<SolverResult.Won>(SolitaireSolver.solve(start, SolverBudget(NODE_LIMIT)), "seed $seed").moves
        var state = start
        var expectedScore = 0
        for (move in line) {
            assertTrue(SolitaireRules.isLegal(state, move), "seed $seed: illegal $move")
            val next = SolitaireRules.apply(state, move)
            expectedScore = (expectedScore + tablePoints(state, next, move)).coerceAtLeast(0)
            assertEquals(expectedScore, next.score, "seed $seed: score after $move")
            state = next
        }
        assertTrue(state.isWon, "seed $seed is won")
        assertEquals(line.size, state.moveCount)
        while (SolitaireRules.canUndo(state)) state = SolitaireRules.undo(state)
        assertEquals(start, state, "seed $seed: Undo of the whole game returns the first deal")
    }

    /** The brief's score table (standard scoring), applied to one move. */
    private fun tablePoints(before: SolitaireState, after: SolitaireState, move: Move): Int {
        val moved = when (move) {
            is Move.WasteToColumn -> 5
            Move.WasteToFoundation, is Move.ColumnToFoundation -> 10
            is Move.FoundationToColumn -> -15
            Move.Recycle -> if (before.mode == DrawMode.DRAW_1) -100 else -20
            Move.Draw, is Move.ColumnToColumn -> 0
        }
        val faceDownBefore = before.columns.sumOf { it.faceDown.size }
        val faceDownAfter = after.columns.sumOf { it.faceDown.size }
        return moved + 5 * (faceDownBefore - faceDownAfter)
    }

    private companion object {
        const val DEALS = 200
        const val NODE_LIMIT = 2_000_000L
    }
}
