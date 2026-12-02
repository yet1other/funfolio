package ge.yet.game.solitaire

data class SolitaireGameState(
    val score: Int = 0,
    val isGameOver: Boolean = false,
)

sealed interface SolitaireGameAction {
    data object Reset : SolitaireGameAction
    data object Tick : SolitaireGameAction
}
