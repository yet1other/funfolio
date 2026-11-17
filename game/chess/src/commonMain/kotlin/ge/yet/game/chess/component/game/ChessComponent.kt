package ge.yet.game.chess.component.game

import com.app.common.decompose.asValue
import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.value.Value
import com.arkivanov.essenty.lifecycle.doOnDestroy
import com.arkivanov.mvikotlin.core.rx.observer
import dev.zacsweers.metro.Inject
import ge.yet.game.chess.component.game.store.ChessStore
import ge.yet.game.chess.component.game.store.ChessStoreFactory

/** The Playing child: the board, the info strip and the new-game sheet. */
internal interface ChessComponent {
    val model: Value<ChessStore.State>

    fun accept(intent: ChessStore.Intent)

    /** Back inside the game: closes the promotion picker or the sheet. False when there is nothing to close. */
    fun handleBack(): Boolean

    fun interface Factory {
        fun create(componentContext: ComponentContext, onGameEnded: (gameId: Long) -> Unit): ChessComponent
    }
}

internal class DefaultChessComponent(
    componentContext: ComponentContext,
    private val store: ChessStore,
    onGameEnded: (Long) -> Unit,
) : ChessComponent, ComponentContext by componentContext {
    override val model: Value<ChessStore.State> = store.asValue()

    init {
        val labels = store.labels(observer { label ->
            when (label) {
                is ChessStore.Label.GameEnded -> onGameEnded(label.gameId)
            }
        })
        lifecycle.doOnDestroy {
            labels.dispose()
            store.dispose()
        }
    }

    override fun accept(intent: ChessStore.Intent) = store.accept(intent)

    override fun handleBack(): Boolean {
        val state = store.state
        return when {
            state.promotion != null -> {
                store.accept(ChessStore.Intent.Promote(null))
                true
            }
            state.sheetOpen && state.position?.let { !it.isOver && it.plies.isNotEmpty() } == true -> {
                store.accept(ChessStore.Intent.DismissNewGame)
                true
            }
            else -> false
        }
    }
}

@Inject
internal class DefaultChessComponentFactory(
    private val storeFactory: ChessStoreFactory,
) : ChessComponent.Factory {
    override fun create(componentContext: ComponentContext, onGameEnded: (Long) -> Unit): ChessComponent =
        DefaultChessComponent(componentContext, storeFactory.create(), onGameEnded)
}
