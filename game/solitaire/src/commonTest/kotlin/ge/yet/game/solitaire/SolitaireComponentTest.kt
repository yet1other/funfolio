package ge.yet.game.solitaire

import ge.yet.game.miniapp.testkit.MiniAppLifecycleHarness
import ge.yet.game.solitaire.component.root.DefaultRootComponent
import kotlin.test.Test
import kotlin.test.assertEquals

class SolitaireComponentTest {
    @Test
    fun `component delegates typed actions to the engine`() {
        val lifecycle = MiniAppLifecycleHarness()
        val component = DefaultRootComponent(
            componentContext = lifecycle.componentContext,
            engine = IncrementingSolitaireGameEngine,
        )

        component.dispatch(SolitaireGameAction.Tick)

        assertEquals(1, component.model.value.state.score)
        lifecycle.destroy()
    }
}

private object IncrementingSolitaireGameEngine : SolitaireGameEngine {
    override fun reduce(
        state: SolitaireGameState,
        action: SolitaireGameAction,
    ): SolitaireGameState = when (action) {
        SolitaireGameAction.Reset -> SolitaireGameState()
        SolitaireGameAction.Tick -> state.copy(score = state.score + 1)
    }
}
