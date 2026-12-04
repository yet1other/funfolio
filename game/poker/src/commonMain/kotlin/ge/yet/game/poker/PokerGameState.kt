package ge.yet.game.poker

data class PokerGameState(
    val score: Int = 0,
    val isGameOver: Boolean = false,
)

sealed interface PokerGameAction {
    data object Reset : PokerGameAction
    data object Tick : PokerGameAction
}
