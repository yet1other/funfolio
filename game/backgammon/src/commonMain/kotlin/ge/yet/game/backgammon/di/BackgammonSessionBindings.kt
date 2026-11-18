package ge.yet.game.backgammon.di

import com.arkivanov.decompose.ComponentContext
import dev.zacsweers.metro.Binds
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import ge.yet.game.backgammon.BackgammonSession
import ge.yet.game.backgammon.ai.BackgammonAiRunner
import ge.yet.game.backgammon.ai.BackgammonNetworkPlayer
import ge.yet.game.backgammon.ai.DefaultBackgammonAiRunner
import ge.yet.game.backgammon.audio.BackgammonAudioPlayer
import ge.yet.game.backgammon.audio.SilentBackgammonAudio
import ge.yet.game.backgammon.component.game.BackgammonComponent
import ge.yet.game.backgammon.component.game.DefaultBackgammonComponentFactory
import ge.yet.game.backgammon.component.game.store.BackgammonSeeds
import ge.yet.game.backgammon.component.game.store.DefaultBackgammonSeeds
import ge.yet.game.backgammon.component.result.BackgammonResultComponent
import ge.yet.game.backgammon.component.result.DefaultBackgammonResultComponentFactory
import ge.yet.game.backgammon.component.root.DefaultRootComponentFactory
import ge.yet.game.backgammon.component.root.RootComponent
import ge.yet.game.backgammon.data.BackgammonNetworks
import ge.yet.game.backgammon.data.InMemoryBackgammonRepository
import ge.yet.game.backgammon.domain.repository.BackgammonRepository
import ge.yet.game.backgammon.engine.BackgammonNetwork
import ge.yet.game.miniapp.metro.MiniAppSessionScope

@BindingContainer
abstract class BackgammonSessionBindings {
    @Binds internal abstract fun bindRepository(impl: InMemoryBackgammonRepository): BackgammonRepository
    @Binds internal abstract fun bindAudio(impl: SilentBackgammonAudio): BackgammonAudioPlayer
    @Binds internal abstract fun bindSeeds(impl: DefaultBackgammonSeeds): BackgammonSeeds
    @Binds internal abstract fun bindGameFactory(impl: DefaultBackgammonComponentFactory): BackgammonComponent.Factory
    @Binds internal abstract fun bindResultFactory(impl: DefaultBackgammonResultComponentFactory): BackgammonResultComponent.Factory
    @Binds internal abstract fun bindRootFactory(impl: DefaultRootComponentFactory): RootComponent.Factory

    companion object {
        /** Levels 4–5 load the networks once per session, off the main thread, on first use. */
        @Provides
        @SingleIn(MiniAppSessionScope::class)
        internal fun provideAi(networks: BackgammonNetworks): BackgammonAiRunner = DefaultBackgammonAiRunner(
            network = { networks.evaluator()?.let { BackgammonNetworkPlayer(BackgammonNetwork(it)) } },
        )

        @Provides
        @SingleIn(MiniAppSessionScope::class)
        internal fun provideRoot(factory: RootComponent.Factory, context: ComponentContext): RootComponent =
            factory.create(context)

        @Provides
        @SingleIn(MiniAppSessionScope::class)
        internal fun provideSession(component: RootComponent): BackgammonSession = BackgammonSession(component)
    }
}
