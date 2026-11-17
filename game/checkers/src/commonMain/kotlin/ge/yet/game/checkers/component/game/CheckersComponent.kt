package ge.yet.game.checkers.component.game

import com.app.common.decompose.asValue
import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.value.Value
import com.arkivanov.essenty.lifecycle.doOnDestroy
import com.arkivanov.mvikotlin.core.rx.observer
import dev.zacsweers.metro.Inject
import ge.yet.game.checkers.component.game.store.CheckersStore
import ge.yet.game.checkers.component.game.store.CheckersStoreFactory

/** The Playing child: the board, the info strip and the new-game sheet. */
internal interface CheckersComponent {
    val model: Value<CheckersStore.State>

    fun accept(intent: CheckersStore.Intent)

    /** Back inside the game: drops a half-built capture path or closes the sheet. False when there is nothing to close. */
    fun handleBack(): Boolean

    fun interface Factory {
        fun create(componentContext: ComponentContext, onGameEnded: (gameId: Long) -> Unit): CheckersComponent
    }
}

internal class DefaultCheckersComponent(
    componentContext: ComponentContext,
    private val store: CheckersStore,
    onGameEnded: (Long) -> Unit,
) : CheckersComponent, ComponentContext by componentContext {
    override val model: Value<CheckersStore.State> = store.asValue()

    init {
        val labels = store.labels(observer { label ->
            when (label) {
                is CheckersStore.Label.GameEnded -> onGameEnded(label.gameId)
            }
        })
        lifecycle.doOnDestroy {
            labels.dispose()
            store.dispose()
        }
    }

    override fun accept(intent: CheckersStore.Intent) = store.accept(intent)

    override fun handleBack(): Boolean {
        val state = store.state
        return when {
            state.path.size > 1 -> {
                store.accept(CheckersStore.Intent.TapSquare(state.path.first())) // drops the half-built thread
                true
            }
            state.sheetOpen && state.position?.let { !it.isOver && it.plies.isNotEmpty() } == true -> {
                store.accept(CheckersStore.Intent.DismissNewGame)
                true
            }
            else -> false
        }
    }
}

@Inject
internal class DefaultCheckersComponentFactory(
    private val storeFactory: CheckersStoreFactory,
) : CheckersComponent.Factory {
    override fun create(componentContext: ComponentContext, onGameEnded: (Long) -> Unit): CheckersComponent =
        DefaultCheckersComponent(componentContext, storeFactory.create(), onGameEnded)
}
