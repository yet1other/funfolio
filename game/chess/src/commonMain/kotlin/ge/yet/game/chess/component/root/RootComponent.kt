package ge.yet.game.chess.component.root

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.value.MutableValue
import com.arkivanov.decompose.value.Value
import com.arkivanov.decompose.value.update
import com.arkivanov.essenty.lifecycle.doOnDestroy
import ge.yet.game.chess.ChessGameAction
import ge.yet.game.chess.ChessGameEngine
import ge.yet.game.chess.ChessGameState
import ge.yet.game.chess.DefaultChessGameEngine

interface RootComponent {
    val model: Value<Model>

    fun dispatch(action: ChessGameAction)

    data class Model(
        val state: ChessGameState = ChessGameState(),
    )
}

internal class DefaultRootComponent(
    componentContext: ComponentContext,
    private val engine: ChessGameEngine = DefaultChessGameEngine,
) : RootComponent, ComponentContext by componentContext {
    private val mutableModel = MutableValue(RootComponent.Model())
    override val model: Value<RootComponent.Model> = mutableModel

    init { componentContext.lifecycle.doOnDestroy { } }

    override fun dispatch(action: ChessGameAction) {
        mutableModel.update { current ->
            current.copy(state = engine.reduce(current.state, action))
        }
    }
}
