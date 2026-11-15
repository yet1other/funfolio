package ge.yet.game.chess

import ge.yet.game.miniapp.testkit.MiniAppLifecycleHarness
import ge.yet.game.chess.component.root.DefaultRootComponent
import kotlin.test.Test
import kotlin.test.assertEquals

class ChessComponentTest {
    @Test
    fun `component delegates typed actions to the engine`() {
        val lifecycle = MiniAppLifecycleHarness()
        val component = DefaultRootComponent(
            componentContext = lifecycle.componentContext,
            engine = IncrementingChessGameEngine,
        )

        component.dispatch(ChessGameAction.Tick)

        assertEquals(1, component.model.value.state.score)
        lifecycle.destroy()
    }
}

private object IncrementingChessGameEngine : ChessGameEngine {
    override fun reduce(
        state: ChessGameState,
        action: ChessGameAction,
    ): ChessGameState = when (action) {
        ChessGameAction.Reset -> ChessGameState()
        ChessGameAction.Tick -> state.copy(score = state.score + 1)
    }
}
