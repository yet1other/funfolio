package ge.yet.game.checkers.component.root

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.value.MutableValue
import com.arkivanov.decompose.value.Value
import com.arkivanov.decompose.value.update
import com.arkivanov.essenty.lifecycle.doOnDestroy
import ge.yet.game.checkers.CheckersGameAction
import ge.yet.game.checkers.CheckersGameEngine
import ge.yet.game.checkers.CheckersGameState
import ge.yet.game.checkers.DefaultCheckersGameEngine

interface RootComponent {
    val model: Value<Model>

    fun dispatch(action: CheckersGameAction)

    data class Model(
        val state: CheckersGameState = CheckersGameState(),
    )
}

internal class DefaultRootComponent(
    componentContext: ComponentContext,
    private val engine: CheckersGameEngine = DefaultCheckersGameEngine,
) : RootComponent, ComponentContext by componentContext {
    private val mutableModel = MutableValue(RootComponent.Model())
    override val model: Value<RootComponent.Model> = mutableModel

    init { componentContext.lifecycle.doOnDestroy { } }

    override fun dispatch(action: CheckersGameAction) {
        mutableModel.update { current ->
            current.copy(state = engine.reduce(current.state, action))
        }
    }
}
