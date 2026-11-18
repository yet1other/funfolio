package ge.yet.game.backgammon

import ge.yet.game.miniapp.testkit.MiniAppLifecycleHarness
import ge.yet.game.backgammon.component.root.DefaultRootComponent
import kotlin.test.Test
import kotlin.test.assertEquals

class BackgammonComponentTest {
    @Test
    fun `component delegates typed actions to the engine`() {
        val lifecycle = MiniAppLifecycleHarness()
        val component = DefaultRootComponent(
            componentContext = lifecycle.componentContext,
            engine = IncrementingBackgammonGameEngine,
        )

        component.dispatch(BackgammonGameAction.Tick)

        assertEquals(1, component.model.value.state.score)
        lifecycle.destroy()
    }
}

private object IncrementingBackgammonGameEngine : BackgammonGameEngine {
    override fun reduce(
        state: BackgammonGameState,
        action: BackgammonGameAction,
    ): BackgammonGameState = when (action) {
        BackgammonGameAction.Reset -> BackgammonGameState()
        BackgammonGameAction.Tick -> state.copy(score = state.score + 1)
    }
}
