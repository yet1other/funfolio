package ge.yet.game.checkers.component.root

import com.app.common.decompose.firstInstanceOf
import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.router.stack.ChildStack
import com.arkivanov.decompose.router.stack.StackNavigation
import com.arkivanov.decompose.router.stack.childStack
import com.arkivanov.decompose.router.stack.navigate
import com.arkivanov.decompose.router.stack.pop
import com.arkivanov.decompose.value.Value
import com.arkivanov.decompose.value.operator.map
import dev.zacsweers.metro.Inject
import ge.yet.game.checkers.component.game.CheckersComponent
import ge.yet.game.checkers.component.game.store.CheckersStore
import ge.yet.game.checkers.component.result.CheckersResultComponent
import ge.yet.game.checkers.component.result.CheckersResultSnapshot
import ge.yet.game.miniapp.compose.MiniAppFrameMode
import kotlinx.serialization.Serializable

/** The session-owned root: Playing, with Result pushed on top when a game ends. */
internal interface RootComponent {
    val stack: Value<ChildStack<*, Child>>
    val frameMode: Value<MiniAppFrameMode>

    /** False hands Back to the host, which leaves the MiniApp. */
    fun handleBack(): Boolean

    sealed interface Child {
        class Playing(val component: CheckersComponent) : Child
        class Result(val component: CheckersResultComponent) : Child
    }

    fun interface Factory {
        fun create(componentContext: ComponentContext): RootComponent
    }
}

internal class DefaultRootComponent(
    componentContext: ComponentContext,
    private val gameFactory: CheckersComponent.Factory,
    private val resultFactory: CheckersResultComponent.Factory,
) : RootComponent, ComponentContext by componentContext {
    private val navigation = StackNavigation<Config>()

    override val stack: Value<ChildStack<*, RootComponent.Child>> = childStack(
        source = navigation,
        serializer = Config.serializer(),
        initialConfiguration = Config.Playing,
        handleBackButton = false,
        childFactory = ::createChild,
    )

    override val frameMode: Value<MiniAppFrameMode> = stack.map { children ->
        when (children.active.instance) {
            is RootComponent.Child.Playing -> MiniAppFrameMode.Standard
            // The canvas keeps the host bar (Back, level tab, Settings) over the result panel.
            is RootComponent.Child.Result -> MiniAppFrameMode.Standard
        }
    }

    /** On Result, Back belongs to the host; on Playing, only an open picker or sheet consumes it. */
    override fun handleBack(): Boolean = when (val active = stack.value.active.instance) {
        is RootComponent.Child.Playing -> active.component.handleBack()
        is RootComponent.Child.Result -> false
    }

    private fun createChild(config: Config, context: ComponentContext): RootComponent.Child = when (config) {
        Config.Playing -> RootComponent.Child.Playing(
            gameFactory.create(context, onGameEnded = ::showResult),
        )
        is Config.Result -> RootComponent.Child.Result(
            component = resultFactory.create(
                componentContext = context,
                snapshot = config.snapshot,
                onNewGame = { closeResult(config) { playing()?.accept(CheckersStore.Intent.OpenNewGame) } },
                onReview = { closeResult(config) },
            ),
        )
    }

    private fun showResult(gameId: Long) {
        val playing = playing() ?: return
        val state = playing.model.value
        val position = state.position ?: return
        if (position.record.gameId != gameId || !position.isOver) return
        val snapshot = CheckersResultSnapshot.from(position, state.newBestLevel) ?: return
        navigation.navigate { configurations ->
            if (configurations.lastOrNull() is Config.Result) configurations else configurations + Config.Result(snapshot)
        }
    }

    /**
     * Pops [config] only while it is the active child, then runs [then]: a second
     * tap or a late callback from a closed panel does nothing.
     */
    private fun closeResult(config: Config.Result, then: () -> Unit = {}) {
        if (stack.value.active.configuration != config) return
        navigation.pop()
        then()
    }

    private fun playing(): CheckersComponent? = stack.value.firstInstanceOf<RootComponent.Child.Playing>()?.component
}

@Inject
internal class DefaultRootComponentFactory(
    private val gameFactory: CheckersComponent.Factory,
    private val resultFactory: CheckersResultComponent.Factory,
) : RootComponent.Factory {
    override fun create(componentContext: ComponentContext): RootComponent =
        DefaultRootComponent(componentContext, gameFactory, resultFactory)
}

@Serializable
private sealed interface Config {
    @Serializable
    data object Playing : Config

    @Serializable
    data class Result(val snapshot: CheckersResultSnapshot) : Config
}
