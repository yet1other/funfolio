package ge.yet.game.chess

interface ChessGameEngine {
    fun reduce(state: ChessGameState, action: ChessGameAction): ChessGameState
}

internal object DefaultChessGameEngine : ChessGameEngine {
    override fun reduce(
        state: ChessGameState,
        action: ChessGameAction,
    ): ChessGameState = when (action) {
        ChessGameAction.Reset -> ChessGameState()
        ChessGameAction.Tick -> state
    }
}
