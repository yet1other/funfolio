package ge.yet.game.poker

interface PokerGameEngine {
    fun reduce(state: PokerGameState, action: PokerGameAction): PokerGameState
}

internal object DefaultPokerGameEngine : PokerGameEngine {
    override fun reduce(
        state: PokerGameState,
        action: PokerGameAction,
    ): PokerGameState = when (action) {
        PokerGameAction.Reset -> PokerGameState()
        PokerGameAction.Tick -> state
    }
}
