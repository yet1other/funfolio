package ge.yet.game.dominoes.component.root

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
import ge.yet.game.dominoes.component.game.DominoesComponent
import ge.yet.game.dominoes.component.game.store.DominoesStore
import ge.yet.game.dominoes.component.result.DominoesMatchResultComponent
import ge.yet.game.dominoes.component.result.DominoesMatchSnapshot
import ge.yet.game.dominoes.component.result.DominoesRoundResultComponent
import ge.yet.game.dominoes.component.result.DominoesRoundSnapshot
import ge.yet.game.miniapp.compose.MiniAppFrameMode
import kotlinx.serialization.Serializable

/** The session-owned root: Game, with Round result or Match result pushed on top. */
internal interface RootComponent {
    val stack: Value<ChildStack<*, Child>>

    /** `ContentOnly` on the result children, `Standard` everywhere else. */
    val frameMode: Value<MiniAppFrameMode>

    /** False hands Back to the host, which leaves the MiniApp. */
    fun handleBack(): Boolean

    sealed interface Child {
        class Game(val component: DominoesComponent) : Child
        class RoundResult(val component: DominoesRoundResultComponent) : Child
        class MatchResult(val component: DominoesMatchResultComponent) : Child
    }

    fun interface Factory {
        fun create(componentContext: ComponentContext): RootComponent
    }
}

internal class DefaultRootComponent(
    componentContext: ComponentContext,
    private val gameFactory: DominoesComponent.Factory,
    private val roundResultFactory: DominoesRoundResultComponent.Factory,
    private val matchResultFactory: DominoesMatchResultComponent.Factory,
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
            is RootComponent.Child.RoundResult, is RootComponent.Child.MatchResult -> MiniAppFrameMode.ContentOnly
        }
    }

    override fun handleBack(): Boolean = when (val active = stack.value.active.instance) {
        is RootComponent.Child.Game -> active.component.handleBack()
        is RootComponent.Child.RoundResult, is RootComponent.Child.MatchResult -> false
    }

    private fun createChild(config: Config, context: ComponentContext): RootComponent.Child = when (config) {
        Config.Game -> RootComponent.Child.Game(gameFactory.create(context, onLabel = ::onLabel))
        is Config.RoundResult -> RootComponent.Child.RoundResult(
            roundResultFactory.create(
                componentContext = context,
                snapshot = config.snapshot,
                onNextRound = { close(config) { game()?.accept(DominoesStore.Intent.NextRound) } },
                onReview = { close(config) { game()?.accept(DominoesStore.Intent.Review) } },
            ),
        )
        is Config.MatchResult -> RootComponent.Child.MatchResult(
            matchResultFactory.create(
                componentContext = context,
                snapshot = config.snapshot,
                onNewMatch = { close(config) { game()?.accept(DominoesStore.Intent.OpenNewMatch) } },
                onReview = { close(config) { game()?.accept(DominoesStore.Intent.Review) } },
            ),
        )
    }

    private fun onLabel(label: DominoesStore.Label) {
        val game = game() ?: return
        val state = game.model.value
        val record = state.record ?: return
        if (state.reviewing) return
        val config: Config = when (label) {
            is DominoesStore.Label.RoundEnded -> {
                if (record.matchId != label.matchId || record.round.number != label.round || !record.round.isOver) return
                Config.RoundResult(DominoesRoundSnapshot.from(record) ?: return)
            }
            is DominoesStore.Label.MatchEnded -> {
                if (record.matchId != label.matchId || !record.match.isOver) return
                Config.MatchResult(DominoesMatchSnapshot.from(record, state.newBestLevel) ?: return)
            }
        }
        navigation.navigate { configurations ->
            if (configurations.lastOrNull() != Config.Game) configurations else configurations + config
        }
    }

    /**
     * Pops [config] only while it is the active child, then runs [then]: a second
     * tap or a late callback from a closed panel does nothing.
     */
    private fun close(config: Config, then: () -> Unit = {}) {
        if (stack.value.active.configuration != config) return
        navigation.pop()
        then()
    }

    private fun game(): DominoesComponent? = stack.value.firstInstanceOf<RootComponent.Child.Game>()?.component
}

@Inject
internal class DefaultRootComponentFactory(
    private val gameFactory: DominoesComponent.Factory,
    private val roundResultFactory: DominoesRoundResultComponent.Factory,
    private val matchResultFactory: DominoesMatchResultComponent.Factory,
) : RootComponent.Factory {
    override fun create(componentContext: ComponentContext): RootComponent =
        DefaultRootComponent(componentContext, gameFactory, roundResultFactory, matchResultFactory)
}

@Serializable
private sealed interface Config {
    @Serializable
    data object Game : Config

    @Serializable
    data class RoundResult(val snapshot: DominoesRoundSnapshot) : Config

    @Serializable
    data class MatchResult(val snapshot: DominoesMatchSnapshot) : Config
}
