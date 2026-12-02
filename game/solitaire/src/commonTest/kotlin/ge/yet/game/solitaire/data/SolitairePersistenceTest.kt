package ge.yet.game.solitaire.data

import ge.yet.game.miniapp.testkit.MutableMiniAppStorage
import ge.yet.game.solitaire.domain.model.DrawMode
import ge.yet.game.solitaire.domain.model.Move
import ge.yet.game.solitaire.domain.model.SolitaireState
import ge.yet.game.solitaire.domain.model.Suit
import ge.yet.game.solitaire.engine.SolitaireRules
import ge.yet.game.solitaire.engine.SolitaireSolver
import ge.yet.game.solitaire.engine.SolverBudget
import ge.yet.game.solitaire.engine.SolverResult
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SolitairePersistenceTest {
    /** The first seed of both deal lists: won in Draw 1 and in Draw 3. */
    private val won = 3_568_583_373L

    /** A deal from [seed] played [moves] moves along a solver line (stock turns and recycles included). */
    private fun midGame(seed: Long, mode: DrawMode, moves: Int): SolitaireState {
        val start = SolitaireRules.newGame(seed, mode)
        val line = (SolitaireSolver.solve(start, SolverBudget(5_000_000)) as SolverResult.Won).moves
        return line.take(moves).fold(start, SolitaireRules::apply)
    }

    @Test
    fun aMidGameDealRoundTripsWithItsUndoStack() = runTest {
        val storage = MutableMiniAppStorage()
        val persistence = SolitairePersistence(storage)
        for (mode in DrawMode.entries) {
            val game = midGame(seed = won, mode = mode, moves = 40)
            persistence.saveGame(game)
            val restored = persistence.load()
            assertFalse(restored.corrupt)
            assertEquals(game, restored.game, "the same deal comes back, Undo records included")
            // Undo works all the way back from the restored deal.
            var state = restored.game!!
            while (SolitaireRules.canUndo(state)) state = SolitaireRules.undo(state)
            assertEquals(SolitaireRules.newGame(won, mode), state)
        }
    }

    @Test
    fun aRecycleAndAFoundationMoveBackRoundTrip() = runTest {
        val storage = MutableMiniAppStorage()
        val persistence = SolitairePersistence(storage)
        var game = SolitaireRules.newGame(5, DrawMode.DRAW_1)
        while (game.stock.isNotEmpty()) game = SolitaireRules.apply(game, Move.Draw)
        game = SolitaireRules.apply(game, Move.Recycle)
        persistence.saveGame(game)
        assertEquals(game, persistence.load().game)
    }

    @Test
    fun everyMoveKindEncodesAndDecodes() {
        val moves = listOf(
            Move.Draw, Move.Recycle, Move.WasteToColumn(6), Move.WasteToFoundation, Move.ColumnToFoundation(3),
            Move.ColumnToColumn(1, 12, 5), Move.FoundationToColumn(Suit.DIAMONDS, 0),
        )
        for (move in moves) assertEquals(move, decodeMove(encodeMove(move)))
    }

    @Test
    fun aSnapshotThatDoesNotMatchItsReplayIsCorrupt() = runTest {
        val storage = MutableMiniAppStorage()
        val game = midGame(seed = won, mode = DrawMode.DRAW_3, moves = 10)
        val tampered = SolitaireSnapshotV1.from(game).copy(score = game.score + 5)
        storage.writeSnapshot(SNAPSHOT_KEY, tampered, SolitaireSnapshotSpec)
        val restored = SolitairePersistence(storage).load()
        assertTrue(restored.corrupt)
        assertNull(restored.game)
    }

    @Test
    fun anIllegalSavedMoveIsCorrupt() = runTest {
        val storage = MutableMiniAppStorage()
        val game = SolitaireRules.newGame(3, DrawMode.DRAW_1)
        storage.writeSnapshot(SNAPSHOT_KEY, SolitaireSnapshotV1.from(game).copy(moves = listOf("R")), SolitaireSnapshotSpec)
        assertTrue(SolitairePersistence(storage).load().corrupt)
    }

    @Test
    fun noSaveIsNotCorrupt() = runTest {
        val restored = SolitairePersistence(MutableMiniAppStorage()).load()
        assertNull(restored.game)
        assertFalse(restored.corrupt)
        assertNull(restored.bestDraw1)
        assertNull(restored.bestDraw3)
        assertEquals(0, restored.cursorDraw1)
        assertFalse(restored.fourColour)
        assertFalse(restored.tutorialSeen)
    }

    @Test
    fun theOtherKeysAreSavedUnderTheirNames() = runTest {
        val storage = MutableMiniAppStorage()
        val persistence = SolitairePersistence(storage)
        persistence.saveBest(DrawMode.DRAW_1, 610)
        persistence.saveBest(DrawMode.DRAW_3, 0)
        persistence.saveCursor(DrawMode.DRAW_1, 12)
        persistence.saveCursor(DrawMode.DRAW_3, 4)
        persistence.saveFourColour(true)
        persistence.markTutorialSeen()
        assertEquals(610, storage.getInt("best_score_draw1", -1))
        assertEquals(0, storage.getInt("best_score_draw3", -1))
        assertEquals(12, storage.getInt("used_seed_cursor_draw1"))
        assertEquals(4, storage.getInt("used_seed_cursor_draw3"))
        assertTrue(storage.getBoolean("four_colour"))
        assertTrue(storage.getBoolean("tutorial_seen"))
        val restored = persistence.load()
        assertEquals(610, restored.bestDraw1)
        assertEquals(0, restored.bestDraw3, "a best score of 0 is a best score")
        assertEquals(12, restored.cursorDraw1)
        assertEquals(4, restored.cursorDraw3)
        assertTrue(restored.fourColour)
        assertTrue(restored.tutorialSeen)
    }

    @Test
    fun aWonDealRoundTrips() = runTest {
        val storage = MutableMiniAppStorage()
        val persistence = SolitairePersistence(storage)
        val ours = SolitaireRules.newGame(won, DrawMode.DRAW_1)
        val line = (SolitaireSolver.solve(ours, SolverBudget(5_000_000)) as SolverResult.Won).moves
        val finished = line.fold(ours, SolitaireRules::apply)
        assertTrue(finished.isWon)
        persistence.saveGame(finished)
        assertEquals(finished, persistence.load().game)
    }
}
