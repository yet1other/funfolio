package ge.yet.game.checkers

data class CheckersGameState(
    val score: Int = 0,
    val isGameOver: Boolean = false,
)

sealed interface CheckersGameAction {
    data object Reset : CheckersGameAction
    data object Tick : CheckersGameAction
}
