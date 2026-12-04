package ge.yet.game.poker.component.game

import com.app.common.decompose.asValue
import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.value.Value
import com.arkivanov.essenty.lifecycle.doOnDestroy
import com.arkivanov.mvikotlin.core.rx.observer
import dev.zacsweers.metro.Inject
import ge.yet.game.poker.component.game.store.PokerStore
import ge.yet.game.poker.component.game.store.PokerStoreFactory

/** The Game child: the table, your zone, the actions, the raise panel and the new-table sheet. */
internal interface PokerComponent {
    val model: Value<PokerStore.State>

    fun accept(intent: PokerStore.Intent)

    /** Back inside the game: closes the leave dialog, the raise panel or the sheet. False when there is nothing to close. */
    fun handleBack(): Boolean

    fun interface Factory {
        fun create(componentContext: ComponentContext, onLabel: (PokerStore.Label) -> Unit): PokerComponent
    }
}

internal class DefaultPokerComponent(
    componentContext: ComponentContext,
    private val store: PokerStore,
    onLabel: (PokerStore.Label) -> Unit,
) : PokerComponent, ComponentContext by componentContext {
    override val model: Value<PokerStore.State> = store.asValue()

    init {
        val labels = store.labels(observer(onNext = onLabel))
        lifecycle.doOnDestroy {
            labels.dispose()
            store.dispose()
        }
    }

    override fun accept(intent: PokerStore.Intent) = store.accept(intent)

    override fun handleBack(): Boolean {
        val state = store.state
        return when {
            state.leaveDialogOpen -> {
                store.accept(PokerStore.Intent.DismissLeave)
                true
            }
            state.raisePanel != null -> {
                store.accept(PokerStore.Intent.CancelRaise)
                true
            }
            state.sheetOpen && !state.preview && !state.tableOver -> {
                store.accept(PokerStore.Intent.DismissNewTable)
                true
            }
            else -> false
        }
    }
}

@Inject
internal class DefaultPokerComponentFactory(
    private val storeFactory: PokerStoreFactory,
) : PokerComponent.Factory {
    override fun create(componentContext: ComponentContext, onLabel: (PokerStore.Label) -> Unit): PokerComponent =
        DefaultPokerComponent(componentContext, storeFactory.create(), onLabel)
}
