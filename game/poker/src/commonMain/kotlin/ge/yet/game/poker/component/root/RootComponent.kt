package ge.yet.game.poker.component.root

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.value.MutableValue
import com.arkivanov.decompose.value.Value
import com.arkivanov.decompose.value.update
import com.arkivanov.essenty.lifecycle.doOnDestroy
import ge.yet.game.poker.PokerGameAction
import ge.yet.game.poker.PokerGameEngine
import ge.yet.game.poker.PokerGameState
import ge.yet.game.poker.DefaultPokerGameEngine

interface RootComponent {
    val model: Value<Model>

    fun dispatch(action: PokerGameAction)

    data class Model(
        val state: PokerGameState = PokerGameState(),
    )
}

internal class DefaultRootComponent(
    componentContext: ComponentContext,
    private val engine: PokerGameEngine = DefaultPokerGameEngine,
) : RootComponent, ComponentContext by componentContext {
    private val mutableModel = MutableValue(RootComponent.Model())
    override val model: Value<RootComponent.Model> = mutableModel

    init { componentContext.lifecycle.doOnDestroy { } }

    override fun dispatch(action: PokerGameAction) {
        mutableModel.update { current ->
            current.copy(state = engine.reduce(current.state, action))
        }
    }
}
