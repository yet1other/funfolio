package ge.yet.game.backgammon

interface BackgammonGameEngine {
    fun reduce(state: BackgammonGameState, action: BackgammonGameAction): BackgammonGameState
}

internal object DefaultBackgammonGameEngine : BackgammonGameEngine {
    override fun reduce(
        state: BackgammonGameState,
        action: BackgammonGameAction,
    ): BackgammonGameState = when (action) {
        BackgammonGameAction.Reset -> BackgammonGameState()
        BackgammonGameAction.Tick -> state
    }
}
