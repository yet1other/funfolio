package ge.yet.game.chess.component.result

import com.arkivanov.decompose.ComponentContext
import dev.zacsweers.metro.Inject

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
    override fun onNewGame() = newGame()
    override fun onReview() = review()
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
