package ge.yet.game.solitaire

interface SolitaireGameEngine {
    fun reduce(state: SolitaireGameState, action: SolitaireGameAction): SolitaireGameState
}

internal object DefaultSolitaireGameEngine : SolitaireGameEngine {
    override fun reduce(
        state: SolitaireGameState,
        action: SolitaireGameAction,
    ): SolitaireGameState = when (action) {
        SolitaireGameAction.Reset -> SolitaireGameState()
        SolitaireGameAction.Tick -> state
    }
}
