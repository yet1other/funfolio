package ge.yet.game.poker.component.root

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
import ge.yet.game.miniapp.compose.MiniAppFrameMode
import ge.yet.game.poker.component.game.PokerComponent
import ge.yet.game.poker.component.game.store.PokerStore
import ge.yet.game.poker.component.result.PokerResultComponent
import ge.yet.game.poker.component.result.PokerResultSnapshot
import kotlinx.serialization.Serializable

/** The session-owned root: Game, with the Result pushed on top when a table ends. */
internal interface RootComponent {
    val stack: Value<ChildStack<*, Child>>

    /** `ContentOnly` on the result child, `Standard` everywhere else. */
    val frameMode: Value<MiniAppFrameMode>

    /** False hands Back to the host, which leaves the MiniApp. */
    fun handleBack(): Boolean

    sealed interface Child {
        class Game(val component: PokerComponent) : Child
        class Result(val component: PokerResultComponent) : Child
    }

    fun interface Factory {
        fun create(componentContext: ComponentContext): RootComponent
    }
}

internal class DefaultRootComponent(
    componentContext: ComponentContext,
    private val gameFactory: PokerComponent.Factory,
    private val resultFactory: PokerResultComponent.Factory,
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
        Config.Game -> RootComponent.Child.Game(gameFactory.create(context, onLabel = ::onLabel))
        is Config.Result -> RootComponent.Child.Result(
            resultFactory.create(
                componentContext = context,
                snapshot = config.snapshot,
                onNewTable = { close(config) { game()?.accept(PokerStore.Intent.FreeNewTable) } },
                onChangeTable = { close(config) { game()?.accept(PokerStore.Intent.OpenNewTable) } },
            ),
        )
    }

    private fun onLabel(label: PokerStore.Label) {
        val game = game() ?: return
        val record = game.model.value.record ?: return
        when (label) {
            is PokerStore.Label.TableEnded -> {
                if (record.tableId != label.tableId || record.end != label.end) return
                val config = Config.Result(PokerResultSnapshot.from(record) ?: return)
                navigation.navigate { configurations ->
                    if (configurations.lastOrNull() != Config.Game) configurations else configurations + config
                }
            }
        }
    }

    /**
     * Pops [config] only while it is the active child, then runs [then]: a second tap or a late
     * callback from a closed panel does nothing.
     */
    private fun close(config: Config, then: () -> Unit = {}) {
        if (stack.value.active.configuration != config) return
        navigation.pop()
        then()
    }

    private fun game(): PokerComponent? = stack.value.firstInstanceOf<RootComponent.Child.Game>()?.component
}

@Inject
internal class DefaultRootComponentFactory(
    private val gameFactory: PokerComponent.Factory,
    private val resultFactory: PokerResultComponent.Factory,
) : RootComponent.Factory {
    override fun create(componentContext: ComponentContext): RootComponent =
        DefaultRootComponent(componentContext, gameFactory, resultFactory)
}

@Serializable
private sealed interface Config {
    @Serializable
    data object Game : Config

    @Serializable
    data class Result(val snapshot: PokerResultSnapshot) : Config
}
