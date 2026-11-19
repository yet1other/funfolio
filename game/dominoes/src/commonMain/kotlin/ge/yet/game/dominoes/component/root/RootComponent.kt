package ge.yet.game.dominoes.component.root

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.value.MutableValue
import com.arkivanov.decompose.value.Value
import com.arkivanov.decompose.value.update
import com.arkivanov.essenty.lifecycle.doOnDestroy
import ge.yet.game.dominoes.DominoesGameAction
import ge.yet.game.dominoes.DominoesGameEngine
import ge.yet.game.dominoes.DominoesGameState
import ge.yet.game.dominoes.DefaultDominoesGameEngine

interface RootComponent {
    val model: Value<Model>

    fun dispatch(action: DominoesGameAction)

    data class Model(
        val state: DominoesGameState = DominoesGameState(),
    )
}

internal class DefaultRootComponent(
    componentContext: ComponentContext,
    private val engine: DominoesGameEngine = DefaultDominoesGameEngine,
) : RootComponent, ComponentContext by componentContext {
    private val mutableModel = MutableValue(RootComponent.Model())
    override val model: Value<RootComponent.Model> = mutableModel

    init { componentContext.lifecycle.doOnDestroy { } }

    override fun dispatch(action: DominoesGameAction) {
        mutableModel.update { current ->
            current.copy(state = engine.reduce(current.state, action))
        }
    }
}
