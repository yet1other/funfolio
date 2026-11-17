package ge.yet.game.checkers

interface CheckersGameEngine {
    fun reduce(state: CheckersGameState, action: CheckersGameAction): CheckersGameState
}

internal object DefaultCheckersGameEngine : CheckersGameEngine {
    override fun reduce(
        state: CheckersGameState,
        action: CheckersGameAction,
    ): CheckersGameState = when (action) {
        CheckersGameAction.Reset -> CheckersGameState()
        CheckersGameAction.Tick -> state
    }
}
