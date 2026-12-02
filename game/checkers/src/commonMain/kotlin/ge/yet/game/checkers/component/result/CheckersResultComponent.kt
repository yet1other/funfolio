package ge.yet.game.checkers.component.result

import com.arkivanov.decompose.ComponentContext
import dev.zacsweers.metro.Inject

/** The Result child: the result panel over the final board. */
internal interface CheckersResultComponent {
    val snapshot: CheckersResultSnapshot

    /** Primary: close the panel and open the new-game sheet. */
    fun onNewGame()

    /** Secondary: close the panel and show the final board with its moves, read only. */
    fun onReview()

    fun interface Factory {
        fun create(
            componentContext: ComponentContext,
            snapshot: CheckersResultSnapshot,
            onNewGame: () -> Unit,
            onReview: () -> Unit,
        ): CheckersResultComponent
    }
}

internal class DefaultCheckersResultComponent(
    componentContext: ComponentContext,
    override val snapshot: CheckersResultSnapshot,
    private val newGame: () -> Unit,
    private val review: () -> Unit,
) : CheckersResultComponent, ComponentContext by componentContext {
    override fun onNewGame() = newGame()
    override fun onReview() = review()
}

@Inject
internal class DefaultCheckersResultComponentFactory : CheckersResultComponent.Factory {
    override fun create(
        componentContext: ComponentContext,
        snapshot: CheckersResultSnapshot,
        onNewGame: () -> Unit,
        onReview: () -> Unit,
    ): CheckersResultComponent = DefaultCheckersResultComponent(componentContext, snapshot, onNewGame, onReview)
}
