package ge.yet.game.chess

import kotlin.test.Test
import kotlin.test.assertEquals

class ChessGameEngineTest {
    @Test
    fun `reset returns the initial state`() {
        val state = ChessGameState(score = 42, isGameOver = true)

        assertEquals(
            ChessGameState(),
            DefaultChessGameEngine.reduce(state, ChessGameAction.Reset),
        )
    }

    @Test
    fun `tick is an explicit placeholder for game rules`() {
        val state = ChessGameState(score = 7)

        assertEquals(
            state,
            DefaultChessGameEngine.reduce(state, ChessGameAction.Tick),
        )
    }
}
