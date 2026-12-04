package ge.yet.game.poker

import kotlin.test.Test
import kotlin.test.assertEquals

class PokerGameEngineTest {
    @Test
    fun `reset returns the initial state`() {
        val state = PokerGameState(score = 42, isGameOver = true)

        assertEquals(
            PokerGameState(),
            DefaultPokerGameEngine.reduce(state, PokerGameAction.Reset),
        )
    }

    @Test
    fun `tick is an explicit placeholder for game rules`() {
        val state = PokerGameState(score = 7)

        assertEquals(
            state,
            DefaultPokerGameEngine.reduce(state, PokerGameAction.Tick),
        )
    }
}
