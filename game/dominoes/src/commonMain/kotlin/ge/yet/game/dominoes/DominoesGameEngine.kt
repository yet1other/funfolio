package ge.yet.game.dominoes

interface DominoesGameEngine {
    fun reduce(state: DominoesGameState, action: DominoesGameAction): DominoesGameState
}

internal object DefaultDominoesGameEngine : DominoesGameEngine {
    override fun reduce(
        state: DominoesGameState,
        action: DominoesGameAction,
    ): DominoesGameState = when (action) {
        DominoesGameAction.Reset -> DominoesGameState()
        DominoesGameAction.Tick -> state
    }
}
