package ge.yet.game.solitaire.component.root

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.value.MutableValue
import com.arkivanov.decompose.value.Value
import com.arkivanov.decompose.value.update
import com.arkivanov.essenty.lifecycle.doOnDestroy
import ge.yet.game.solitaire.SolitaireGameAction
import ge.yet.game.solitaire.SolitaireGameEngine
import ge.yet.game.solitaire.SolitaireGameState
import ge.yet.game.solitaire.DefaultSolitaireGameEngine

interface RootComponent {
    val model: Value<Model>

    fun dispatch(action: SolitaireGameAction)

    data class Model(
        val state: SolitaireGameState = SolitaireGameState(),
    )
}

internal class DefaultRootComponent(
    componentContext: ComponentContext,
    private val engine: SolitaireGameEngine = DefaultSolitaireGameEngine,
) : RootComponent, ComponentContext by componentContext {
    private val mutableModel = MutableValue(RootComponent.Model())
    override val model: Value<RootComponent.Model> = mutableModel

    init { componentContext.lifecycle.doOnDestroy { } }

    override fun dispatch(action: SolitaireGameAction) {
        mutableModel.update { current ->
            current.copy(state = engine.reduce(current.state, action))
        }
    }
}
