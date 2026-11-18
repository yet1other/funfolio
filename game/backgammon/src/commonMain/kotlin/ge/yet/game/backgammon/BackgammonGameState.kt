package ge.yet.game.backgammon

data class BackgammonGameState(
    val score: Int = 0,
    val isGameOver: Boolean = false,
)

sealed interface BackgammonGameAction {
    data object Reset : BackgammonGameAction
    data object Tick : BackgammonGameAction
}
