package ge.yet.game.solitaire.component.game

import com.app.common.decompose.asValue
import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.value.Value
import com.arkivanov.essenty.lifecycle.doOnDestroy
import com.arkivanov.mvikotlin.core.rx.observer
import dev.zacsweers.metro.Inject
import ge.yet.game.solitaire.component.game.store.SolitaireStore
import ge.yet.game.solitaire.component.game.store.SolitaireStoreFactory

/** The Game child: the table, the action row, the new-game sheet and the New deal dialog. */
internal interface SolitaireComponent {
    val model: Value<SolitaireStore.State>

    fun accept(intent: SolitaireStore.Intent)

    /**
     * Back inside the game: closes the dialog, then the new-game sheet (not the first one), then
     * drops a selection or a hint. False when there is nothing to close.
     */
    fun handleBack(): Boolean

    fun interface Factory {
        fun create(componentContext: ComponentContext, onLabel: (SolitaireStore.Label) -> Unit): SolitaireComponent
    }
}

internal class DefaultSolitaireComponent(
    componentContext: ComponentContext,
    private val store: SolitaireStore,
    onLabel: (SolitaireStore.Label) -> Unit,
) : SolitaireComponent, ComponentContext by componentContext {
    override val model: Value<SolitaireStore.State> = store.asValue()

    init {
        val labels = store.labels(observer(onNext = onLabel))
        lifecycle.doOnDestroy {
            labels.dispose()
            store.dispose()
        }
    }

    override fun accept(intent: SolitaireStore.Intent) = store.accept(intent)

    override fun handleBack(): Boolean {
        val state = store.state
        return when {
            state.dialog != null -> {
                store.accept(SolitaireStore.Intent.DismissDialog)
                true
            }
            state.sheetOpen && !state.preview -> {
                store.accept(SolitaireStore.Intent.DismissNewDeal)
                true
            }
            state.selected != null -> {
                store.accept(SolitaireStore.Intent.ClearSelection)
                true
            }
            else -> false
        }
    }
}

@Inject
internal class DefaultSolitaireComponentFactory(
    private val storeFactory: SolitaireStoreFactory,
) : SolitaireComponent.Factory {
    override fun create(componentContext: ComponentContext, onLabel: (SolitaireStore.Label) -> Unit): SolitaireComponent =
        DefaultSolitaireComponent(componentContext, storeFactory.create(), onLabel)
}
