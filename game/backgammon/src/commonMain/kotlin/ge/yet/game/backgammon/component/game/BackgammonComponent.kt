package ge.yet.game.backgammon.component.game

import com.app.common.decompose.asValue
import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.value.Value
import com.arkivanov.essenty.lifecycle.doOnDestroy
import com.arkivanov.mvikotlin.core.rx.observer
import dev.zacsweers.metro.Inject
import ge.yet.game.backgammon.component.game.store.BackgammonStore
import ge.yet.game.backgammon.component.game.store.BackgammonStoreFactory

/** The Game child: the table, the dice, the actions and the new-game sheet. */
internal interface BackgammonComponent {
    val model: Value<BackgammonStore.State>

    fun accept(intent: BackgammonStore.Intent)

    /** Back inside the game: closes the new-game sheet or drops a selection. False when there is nothing to close. */
    fun handleBack(): Boolean

    fun interface Factory {
        fun create(componentContext: ComponentContext, onGameEnded: (gameId: Long) -> Unit): BackgammonComponent
    }
}

internal class DefaultBackgammonComponent(
    componentContext: ComponentContext,
    private val store: BackgammonStore,
    onGameEnded: (Long) -> Unit,
) : BackgammonComponent, ComponentContext by componentContext {
    override val model: Value<BackgammonStore.State> = store.asValue()

    init {
        val labels = store.labels(observer { label ->
            when (label) {
                is BackgammonStore.Label.GameEnded -> onGameEnded(label.gameId)
            }
        })
        lifecycle.doOnDestroy {
            labels.dispose()
            store.dispose()
        }
    }

    override fun accept(intent: BackgammonStore.Intent) = store.accept(intent)

    override fun handleBack(): Boolean {
        val state = store.state
        val game = state.game
        return when {
            state.sheetOpen && game != null && !game.isOver && (game.turnMoves.isNotEmpty() || state.record?.lastTurn?.isNotEmpty() == true) -> {
                store.accept(BackgammonStore.Intent.DismissNewGame)
                true
            }
            state.selected != null -> {
                store.accept(BackgammonStore.Intent.Tap(state.selected))
                true
            }
            else -> false
        }
    }
}

@Inject
internal class DefaultBackgammonComponentFactory(
    private val storeFactory: BackgammonStoreFactory,
) : BackgammonComponent.Factory {
    override fun create(componentContext: ComponentContext, onGameEnded: (Long) -> Unit): BackgammonComponent =
        DefaultBackgammonComponent(componentContext, storeFactory.create(), onGameEnded)
}
