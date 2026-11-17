package ge.yet.game.checkers.component.result

import dev.zacsweers.metro.Inject

import com.arkivanov.decompose.ComponentContext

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
    private var handled = false

    override fun onNewGame() {
        if (handled) return
        handled = true
        newGame()
    }

    override fun onReview() {
        if (handled) return
        handled = true
        review()
    }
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
