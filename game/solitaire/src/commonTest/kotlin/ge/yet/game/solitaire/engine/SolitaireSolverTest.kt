package ge.yet.game.solitaire.engine

import ge.yet.game.solitaire.domain.model.DrawMode
import ge.yet.game.solitaire.domain.model.Move
import ge.yet.game.solitaire.domain.model.SolitaireState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SolitaireSolverTest {
    private val budget = SolverBudget(nodeLimit = 5_000_000)

    private fun assertWinningLine(start: SolitaireState, result: SolverResult) {
        assertIs<SolverResult.Won>(result)
        var state = start
        for (move in result.moves) {
            assertTrue(SolitaireRules.isLegal(state, move), "illegal $move")
            state = SolitaireRules.apply(state, move)
        }
        assertTrue(state.isWon)
    }

    /** Draw 3 of this deck needs about 19 million visits, so it runs in the gated benchmark only. */
    @Test
    fun winnableFixtureIsWonInDrawOne() {
        val start = SolitaireRules.start(KsFixtures.deckString(KsFixtures.WINNABLE_DECK, DrawMode.DRAW_1))
        assertWinningLine(start, SolitaireSolver.solve(start, budget))
    }

    @Test
    fun impossibleFixtureIsNoWinAfterTheCycleRecheck() {
        for (mode in DrawMode.entries) {
            val start = SolitaireRules.start(KsFixtures.deckString(KsFixtures.IMPOSSIBLE_DECK, mode))
            val stats = SolitaireSolver.Stats()
            assertEquals(SolverResult.NoWin, SolitaireSolver.solve(start, budget, stats))
            assertTrue(stats.cycleRecheck)
        }
    }

    @Test
    fun klondikeSolverGameNumbersAreWon() {
        for (mode in DrawMode.entries) {
            val start = SolitaireRules.start(KsFixtures.game(KsFixtures.GAME_37547, mode))
            assertWinningLine(start, SolitaireSolver.solve(start, budget))
        }
        val start = SolitaireRules.start(KsFixtures.game(KsFixtures.GAME_6330, DrawMode.DRAW_1))
        assertWinningLine(start, SolitaireSolver.solve(start, budget))
    }

    @Test
    fun midGamePositionsSolveFromWhereTheyAre() {
        // Walk the winning line part way (through stock turns and a recycle-capable waste) and solve again.
        for (mode in DrawMode.entries) {
            val start = SolitaireRules.start(KsFixtures.game(KsFixtures.GAME_37547, mode))
            val line = (SolitaireSolver.solve(start, budget) as SolverResult.Won).moves
            for (cut in listOf(1, line.size / 3, line.size / 2, line.size - 1)) {
                val mid = line.take(cut).fold(start, SolitaireRules::apply)
                assertWinningLine(mid, SolitaireSolver.solve(mid, budget))
            }
        }
    }

    @Test
    fun nodeLimitGivesUnknown() {
        val start = SolitaireRules.start(KsFixtures.deckString(KsFixtures.IMPOSSIBLE_DECK, DrawMode.DRAW_1))
        assertEquals(SolverResult.Unknown, SolitaireSolver.solve(start, SolverBudget(nodeLimit = 1_000)))
    }

    @Test
    fun stopSignalGivesUnknown() {
        val start = SolitaireRules.start(KsFixtures.deckString(KsFixtures.WINNABLE_DECK, DrawMode.DRAW_3))
        assertEquals(SolverResult.Unknown, SolitaireSolver.solve(start, SolverBudget(5_000_000) { true }))
    }

    @Test
    fun wonPositionIsAnEmptyLine() {
        val start = SolitaireRules.start(KsFixtures.deckString(KsFixtures.WINNABLE_DECK, DrawMode.DRAW_1))
        val line = (SolitaireSolver.solve(start, budget) as SolverResult.Won).moves
        val won = line.fold(start, SolitaireRules::apply)
        assertEquals(SolverResult.Won(emptyList()), SolitaireSolver.solve(won, budget))
    }

    @Test
    fun cardMappingRoundTrips() {
        for (card in ge.yet.game.solitaire.domain.model.Card.DECK) {
            assertEquals(card, SolitaireSolver.fromLonely(SolitaireSolver.toLonely(card)))
        }
    }

    // ---- Hint ----

    @Test
    fun hintOfAWinIsItsFirstMove() {
        val start = SolitaireRules.newGame(7, DrawMode.DRAW_1)
        val line = listOf<Move>(Move.Draw, Move.Draw)
        val hint = SolitaireHint.of(start, SolverResult.Won(line))
        assertEquals(Move.Draw, hint.move)
        assertFalse(hint.noSureWin)
        assertEquals(listOf<Move>(Move.Draw), hint.line)
    }

    @Test
    fun hintOfNoWinIsTheSafeMoveWithTheNote() {
        val start = SolitaireRules.start(KsFixtures.deckString(KsFixtures.IMPOSSIBLE_DECK, DrawMode.DRAW_1))
        val hint = SolitaireHint.of(start, SolitaireSolver.solve(start, budget))
        assertEquals(SolitaireRules.safeMove(start), hint.move)
        assertTrue(hint.noSureWin)
    }

    @Test
    fun hintOfUnknownIsTheSafeMoveWithoutTheNote() {
        val start = SolitaireRules.newGame(7, DrawMode.DRAW_3)
        val hint = SolitaireHint.of(start, SolverResult.Unknown)
        assertEquals(SolitaireRules.safeMove(start), hint.move)
        assertFalse(hint.noSureWin)
    }

    @Test
    fun hintOfAWonPositionIsNoMove() {
        val start = SolitaireRules.newGame(7, DrawMode.DRAW_1)
        assertNull(SolitaireHint.of(start, SolverResult.Won(emptyList())).move)
    }
}
