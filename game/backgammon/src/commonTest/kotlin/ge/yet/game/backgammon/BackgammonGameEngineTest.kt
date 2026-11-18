package ge.yet.game.backgammon

import kotlin.test.Test
import kotlin.test.assertEquals

class BackgammonGameEngineTest {
    @Test
    fun `reset returns the initial state`() {
        val state = BackgammonGameState(score = 42, isGameOver = true)

        assertEquals(
            BackgammonGameState(),
            DefaultBackgammonGameEngine.reduce(state, BackgammonGameAction.Reset),
        )
    }

    @Test
    fun `tick is an explicit placeholder for game rules`() {
        val state = BackgammonGameState(score = 7)

        assertEquals(
            state,
            DefaultBackgammonGameEngine.reduce(state, BackgammonGameAction.Tick),
        )
    }
}
