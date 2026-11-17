package ge.yet.game.chess.component.result

import dev.zacsweers.metro.Inject

import com.arkivanov.decompose.ComponentContext

/** The Result child: the result panel over the final board. */
internal interface ChessResultComponent {
    val snapshot: ChessResultSnapshot

    /** Primary: close the panel and open the new-game sheet. */
    fun onNewGame()

    /** Secondary: close the panel and show the final board with its moves, read only. */
    fun onReview()

    fun interface Factory {
        fun create(
            componentContext: ComponentContext,
            snapshot: ChessResultSnapshot,
            onNewGame: () -> Unit,
            onReview: () -> Unit,
        ): ChessResultComponent
    }
}

internal class DefaultChessResultComponent(
    componentContext: ComponentContext,
    override val snapshot: ChessResultSnapshot,
    private val newGame: () -> Unit,
    private val review: () -> Unit,
) : ChessResultComponent, ComponentContext by componentContext {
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
internal class DefaultChessResultComponentFactory : ChessResultComponent.Factory {
    override fun create(
        componentContext: ComponentContext,
        snapshot: ChessResultSnapshot,
        onNewGame: () -> Unit,
        onReview: () -> Unit,
    ): ChessResultComponent = DefaultChessResultComponent(componentContext, snapshot, onNewGame, onReview)
}
