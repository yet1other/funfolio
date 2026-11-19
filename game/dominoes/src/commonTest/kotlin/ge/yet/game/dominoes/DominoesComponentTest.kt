package ge.yet.game.dominoes

import ge.yet.game.miniapp.testkit.MiniAppLifecycleHarness
import ge.yet.game.dominoes.component.root.DefaultRootComponent
import kotlin.test.Test
import kotlin.test.assertEquals

class DominoesComponentTest {
    @Test
    fun `component delegates typed actions to the engine`() {
        val lifecycle = MiniAppLifecycleHarness()
        val component = DefaultRootComponent(
            componentContext = lifecycle.componentContext,
            engine = IncrementingDominoesGameEngine,
        )

        component.dispatch(DominoesGameAction.Tick)

        assertEquals(1, component.model.value.state.score)
        lifecycle.destroy()
    }
}

private object IncrementingDominoesGameEngine : DominoesGameEngine {
    override fun reduce(
        state: DominoesGameState,
        action: DominoesGameAction,
    ): DominoesGameState = when (action) {
        DominoesGameAction.Reset -> DominoesGameState()
        DominoesGameAction.Tick -> state.copy(score = state.score + 1)
    }
}
