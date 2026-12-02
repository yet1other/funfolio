package ge.yet.game.solitaire

import kotlin.test.Test
import kotlin.test.assertEquals

class SolitaireGameEngineTest {
    @Test
    fun `reset returns the initial state`() {
        val state = SolitaireGameState(score = 42, isGameOver = true)

        assertEquals(
            SolitaireGameState(),
            DefaultSolitaireGameEngine.reduce(state, SolitaireGameAction.Reset),
        )
    }

    @Test
    fun `tick is an explicit placeholder for game rules`() {
        val state = SolitaireGameState(score = 7)

        assertEquals(
            state,
            DefaultSolitaireGameEngine.reduce(state, SolitaireGameAction.Tick),
        )
    }
}
