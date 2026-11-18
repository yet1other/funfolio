package ge.yet.game.backgammon.component.root

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.value.MutableValue
import com.arkivanov.decompose.value.Value
import com.arkivanov.decompose.value.update
import com.arkivanov.essenty.lifecycle.doOnDestroy
import ge.yet.game.backgammon.BackgammonGameAction
import ge.yet.game.backgammon.BackgammonGameEngine
import ge.yet.game.backgammon.BackgammonGameState
import ge.yet.game.backgammon.DefaultBackgammonGameEngine

interface RootComponent {
    val model: Value<Model>

    fun dispatch(action: BackgammonGameAction)

    data class Model(
        val state: BackgammonGameState = BackgammonGameState(),
    )
}

internal class DefaultRootComponent(
    componentContext: ComponentContext,
    private val engine: BackgammonGameEngine = DefaultBackgammonGameEngine,
) : RootComponent, ComponentContext by componentContext {
    private val mutableModel = MutableValue(RootComponent.Model())
    override val model: Value<RootComponent.Model> = mutableModel

    init { componentContext.lifecycle.doOnDestroy { } }

    override fun dispatch(action: BackgammonGameAction) {
        mutableModel.update { current ->
            current.copy(state = engine.reduce(current.state, action))
        }
    }
}
