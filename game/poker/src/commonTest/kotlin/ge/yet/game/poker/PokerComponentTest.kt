package ge.yet.game.poker

import ge.yet.game.miniapp.testkit.MiniAppLifecycleHarness
import ge.yet.game.poker.component.root.DefaultRootComponent
import kotlin.test.Test
import kotlin.test.assertEquals

class PokerComponentTest {
    @Test
    fun `component delegates typed actions to the engine`() {
        val lifecycle = MiniAppLifecycleHarness()
        val component = DefaultRootComponent(
            componentContext = lifecycle.componentContext,
            engine = IncrementingPokerGameEngine,
        )

        component.dispatch(PokerGameAction.Tick)

        assertEquals(1, component.model.value.state.score)
        lifecycle.destroy()
    }
}

private object IncrementingPokerGameEngine : PokerGameEngine {
    override fun reduce(
        state: PokerGameState,
        action: PokerGameAction,
    ): PokerGameState = when (action) {
        PokerGameAction.Reset -> PokerGameState()
        PokerGameAction.Tick -> state.copy(score = state.score + 1)
    }
}
