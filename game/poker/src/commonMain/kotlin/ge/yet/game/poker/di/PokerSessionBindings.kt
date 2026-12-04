package ge.yet.game.poker.di

import com.arkivanov.decompose.ComponentContext
import dev.zacsweers.metro.Binds
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import ge.yet.game.miniapp.metro.MiniAppSessionScope
import ge.yet.game.poker.PokerSession
import ge.yet.game.poker.ai.DefaultPokerAiRunner
import ge.yet.game.poker.ai.PokerAiRunner
import ge.yet.game.poker.audio.PokerAudioPlayer
import ge.yet.game.poker.audio.SilentPokerAudio
import ge.yet.game.poker.component.game.DefaultPokerComponentFactory
import ge.yet.game.poker.component.game.PokerComponent
import ge.yet.game.poker.component.game.store.DefaultPokerClock
import ge.yet.game.poker.component.game.store.DefaultPokerSeeds
import ge.yet.game.poker.component.game.store.PokerClock
import ge.yet.game.poker.component.game.store.PokerSeeds
import ge.yet.game.poker.component.result.DefaultPokerResultComponentFactory
import ge.yet.game.poker.component.result.PokerResultComponent
import ge.yet.game.poker.component.root.DefaultRootComponentFactory
import ge.yet.game.poker.component.root.RootComponent
import ge.yet.game.poker.data.PokerMemoryRepository
import ge.yet.game.poker.domain.repository.PokerRepository

/** The Poker session bindings, included explicitly on [ge.yet.game.poker.PokerSessionGraph]. */
@BindingContainer
abstract class PokerSessionBindings {
    @Binds internal abstract fun bindRepository(impl: PokerMemoryRepository): PokerRepository
    @Binds internal abstract fun bindAudio(impl: SilentPokerAudio): PokerAudioPlayer
    @Binds internal abstract fun bindSeeds(impl: DefaultPokerSeeds): PokerSeeds
    @Binds internal abstract fun bindClock(impl: DefaultPokerClock): PokerClock
    @Binds internal abstract fun bindGameFactory(impl: DefaultPokerComponentFactory): PokerComponent.Factory
    @Binds internal abstract fun bindResultFactory(impl: DefaultPokerResultComponentFactory): PokerResultComponent.Factory
    @Binds internal abstract fun bindRootFactory(impl: DefaultRootComponentFactory): RootComponent.Factory

    companion object {
        /** The search runs on Dispatchers.Default; the store's session coroutine cancels it. */
        @Provides
        @SingleIn(MiniAppSessionScope::class)
        internal fun provideAi(): PokerAiRunner = DefaultPokerAiRunner()

        @Provides
        @SingleIn(MiniAppSessionScope::class)
        internal fun provideRoot(factory: RootComponent.Factory, context: ComponentContext): RootComponent =
            factory.create(context)

        @Provides
        @SingleIn(MiniAppSessionScope::class)
        internal fun provideSession(component: RootComponent): PokerSession = PokerSession(component)
    }
}
