package ge.yet.game.checkers

import ge.yet.game.miniapp.testkit.MiniAppLifecycleHarness
import ge.yet.game.checkers.component.root.DefaultRootComponent
import kotlin.test.Test
import kotlin.test.assertEquals

class CheckersComponentTest {
    @Test
    fun `component delegates typed actions to the engine`() {
        val lifecycle = MiniAppLifecycleHarness()
        val component = DefaultRootComponent(
            componentContext = lifecycle.componentContext,
            engine = IncrementingCheckersGameEngine,
        )

        component.dispatch(CheckersGameAction.Tick)

        assertEquals(1, component.model.value.state.score)
        lifecycle.destroy()
    }
}

private object IncrementingCheckersGameEngine : CheckersGameEngine {
    override fun reduce(
        state: CheckersGameState,
        action: CheckersGameAction,
    ): CheckersGameState = when (action) {
        CheckersGameAction.Reset -> CheckersGameState()
        CheckersGameAction.Tick -> state.copy(score = state.score + 1)
    }
}
