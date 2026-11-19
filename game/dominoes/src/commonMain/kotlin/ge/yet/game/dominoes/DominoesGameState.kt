package ge.yet.game.dominoes

data class DominoesGameState(
    val score: Int = 0,
    val isGameOver: Boolean = false,
)

sealed interface DominoesGameAction {
    data object Reset : DominoesGameAction
    data object Tick : DominoesGameAction
}
