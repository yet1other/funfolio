package ge.yet.game.backgammon.component.root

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
import ge.yet.game.backgammon.component.game.BackgammonComponent
import ge.yet.game.backgammon.component.game.store.BackgammonStore
import ge.yet.game.backgammon.component.result.BackgammonResultComponent
import ge.yet.game.backgammon.component.result.BackgammonResultSnapshot
import ge.yet.game.miniapp.compose.MiniAppFrameMode
import kotlinx.serialization.Serializable

/** The session-owned root: Game, with Result pushed on top when a game ends. */
internal interface RootComponent {
    val stack: Value<ChildStack<*, Child>>

    /** `ContentOnly` on the result child, `Standard` everywhere else. */
    val frameMode: Value<MiniAppFrameMode>

    /** False hands Back to the host, which leaves the MiniApp. */
    fun handleBack(): Boolean

    sealed interface Child {
        class Game(val component: BackgammonComponent) : Child
        class Result(val component: BackgammonResultComponent) : Child
    }

    fun interface Factory {
        fun create(componentContext: ComponentContext): RootComponent
    }
}

internal class DefaultRootComponent(
    componentContext: ComponentContext,
    private val gameFactory: BackgammonComponent.Factory,
    private val resultFactory: BackgammonResultComponent.Factory,
) : RootComponent, ComponentContext by componentContext {
    private val navigation = StackNavigation<Config>()

    override val stack: Value<ChildStack<*, RootComponent.Child>> = childStack(
        source = navigation,
        serializer = Config.serializer(),
        initialConfiguration = Config.Game,
        handleBackButton = false,
        childFactory = ::createChild,
    )

    override val frameMode: Value<MiniAppFrameMode> = stack.map { children ->
        when (children.active.instance) {
            is RootComponent.Child.Game -> MiniAppFrameMode.Standard
            is RootComponent.Child.Result -> MiniAppFrameMode.ContentOnly
        }
    }

    override fun handleBack(): Boolean = when (val active = stack.value.active.instance) {
        is RootComponent.Child.Game -> active.component.handleBack()
        is RootComponent.Child.Result -> false
    }

    private fun createChild(config: Config, context: ComponentContext): RootComponent.Child = when (config) {
        Config.Game -> RootComponent.Child.Game(gameFactory.create(context, onGameEnded = ::showResult))
        is Config.Result -> RootComponent.Child.Result(
            resultFactory.create(
                componentContext = context,
                snapshot = config.snapshot,
                onNewGame = { closeResult(config) { game()?.accept(BackgammonStore.Intent.OpenNewGame) } },
                onReview = { closeResult(config) { game()?.accept(BackgammonStore.Intent.Review) } },
            ),
        )
    }

    private fun showResult(gameId: Long) {
        val game = game() ?: return
        val state = game.model.value
        val record = state.record ?: return
        if (record.gameId != gameId || !record.game.isOver || state.reviewing) return
        val snapshot = BackgammonResultSnapshot.from(record, state.newBestLevel) ?: return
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

    private fun game(): BackgammonComponent? = stack.value.firstInstanceOf<RootComponent.Child.Game>()?.component
}

@Inject
internal class DefaultRootComponentFactory(
    private val gameFactory: BackgammonComponent.Factory,
    private val resultFactory: BackgammonResultComponent.Factory,
) : RootComponent.Factory {
    override fun create(componentContext: ComponentContext): RootComponent =
        DefaultRootComponent(componentContext, gameFactory, resultFactory)
}

@Serializable
private sealed interface Config {
    @Serializable
    data object Game : Config

    @Serializable
    data class Result(val snapshot: BackgammonResultSnapshot) : Config
}
