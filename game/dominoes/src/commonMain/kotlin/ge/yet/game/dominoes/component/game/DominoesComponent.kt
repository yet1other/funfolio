package ge.yet.game.dominoes.component.game

import com.app.common.decompose.asValue
import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.value.Value
import com.arkivanov.essenty.lifecycle.doOnDestroy
import com.arkivanov.mvikotlin.core.rx.observer
import dev.zacsweers.metro.Inject
import ge.yet.game.dominoes.component.game.store.DominoesStore
import ge.yet.game.dominoes.component.game.store.DominoesStoreFactory

/** The Game child: the table, the hand, the actions and the new-match sheet. */
internal interface DominoesComponent {
    val model: Value<DominoesStore.State>

    fun accept(intent: DominoesStore.Intent)

    /** Back inside the game: closes the new-match sheet or drops a selection. False when there is nothing to close. */
    fun handleBack(): Boolean

    fun interface Factory {
        fun create(componentContext: ComponentContext, onLabel: (DominoesStore.Label) -> Unit): DominoesComponent
    }
}

internal class DefaultDominoesComponent(
    componentContext: ComponentContext,
    private val store: DominoesStore,
    onLabel: (DominoesStore.Label) -> Unit,
) : DominoesComponent, ComponentContext by componentContext {
    override val model: Value<DominoesStore.State> = store.asValue()

    init {
        val labels = store.labels(observer(onNext = onLabel))
        lifecycle.doOnDestroy {
            labels.dispose()
            store.dispose()
        }
    }

    override fun accept(intent: DominoesStore.Intent) = store.accept(intent)

    override fun handleBack(): Boolean {
        val state = store.state
        return when {
            state.sheetOpen && !state.preview && state.match?.isOver == false -> {
                store.accept(DominoesStore.Intent.DismissNewMatch)
                true
            }
            state.selected != null -> {
                store.accept(DominoesStore.Intent.ClearSelection)
                true
            }
            else -> false
        }
    }
}

@Inject
internal class DefaultDominoesComponentFactory(
    private val storeFactory: DominoesStoreFactory,
) : DominoesComponent.Factory {
    override fun create(componentContext: ComponentContext, onLabel: (DominoesStore.Label) -> Unit): DominoesComponent =
        DefaultDominoesComponent(componentContext, storeFactory.create(), onLabel)
}
