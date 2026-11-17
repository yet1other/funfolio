package ge.yet.game.checkers

import kotlin.test.Test
import kotlin.test.assertEquals

class CheckersGameEngineTest {
    @Test
    fun `reset returns the initial state`() {
        val state = CheckersGameState(score = 42, isGameOver = true)

        assertEquals(
            CheckersGameState(),
            DefaultCheckersGameEngine.reduce(state, CheckersGameAction.Reset),
        )
    }

    @Test
    fun `tick is an explicit placeholder for game rules`() {
        val state = CheckersGameState(score = 7)

        assertEquals(
            state,
            DefaultCheckersGameEngine.reduce(state, CheckersGameAction.Tick),
        )
    }
}
