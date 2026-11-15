package ge.yet.game.chess

data class ChessGameState(
    val score: Int = 0,
    val isGameOver: Boolean = false,
)

sealed interface ChessGameAction {
    data object Reset : ChessGameAction
    data object Tick : ChessGameAction
}
