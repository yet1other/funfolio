package ge.yet.game.dominoes

import kotlin.test.Test
import kotlin.test.assertEquals

class DominoesGameEngineTest {
    @Test
    fun `reset returns the initial state`() {
        val state = DominoesGameState(score = 42, isGameOver = true)

        assertEquals(
            DominoesGameState(),
            DefaultDominoesGameEngine.reduce(state, DominoesGameAction.Reset),
        )
    }

    @Test
    fun `tick is an explicit placeholder for game rules`() {
        val state = DominoesGameState(score = 7)

        assertEquals(
            state,
            DefaultDominoesGameEngine.reduce(state, DominoesGameAction.Tick),
        )
    }
}
