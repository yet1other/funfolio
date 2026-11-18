package ge.yet.game.backgammon.component.result

import com.arkivanov.decompose.ComponentContext
import dev.zacsweers.metro.Inject

/** The Result child: the result panel over the final board. */
internal interface BackgammonResultComponent {
    val snapshot: BackgammonResultSnapshot

    /** Primary: close the panel and open the new-game sheet. */
    fun onNewGame()

    /** Secondary: close the panel and open the new-game sheet on the level choice. */
    fun onChangeLevel()

    /** Secondary: close the panel and leave the final board read-only. */
    fun onReview()

    fun interface Factory {
        fun create(
            componentContext: ComponentContext,
            snapshot: BackgammonResultSnapshot,
            onNewGame: () -> Unit,
            onReview: () -> Unit,
        ): BackgammonResultComponent
    }
}

internal class DefaultBackgammonResultComponent(
    componentContext: ComponentContext,
    override val snapshot: BackgammonResultSnapshot,
    private val newGame: () -> Unit,
    private val review: () -> Unit,
) : BackgammonResultComponent, ComponentContext by componentContext {
    private var handled = false

    override fun onNewGame() = once(newGame)
    override fun onChangeLevel() = once(newGame)
    override fun onReview() = once(review)

    private fun once(action: () -> Unit) {
        if (handled) return
        handled = true
        action()
    }
}

@Inject
internal class DefaultBackgammonResultComponentFactory : BackgammonResultComponent.Factory {
    override fun create(
        componentContext: ComponentContext,
        snapshot: BackgammonResultSnapshot,
        onNewGame: () -> Unit,
        onReview: () -> Unit,
    ): BackgammonResultComponent = DefaultBackgammonResultComponent(componentContext, snapshot, onNewGame, onReview)
}
