package ge.yet.game.checkers.di

import com.arkivanov.decompose.ComponentContext
import dev.zacsweers.metro.Binds
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import ge.yet.game.checkers.CheckersSession
import ge.yet.game.checkers.ai.CheckersAiRunner
import ge.yet.game.checkers.ai.DefaultCheckersAiRunner
import ge.yet.game.checkers.audio.CheckersAudioPlayer
import ge.yet.game.checkers.audio.SilentCheckersAudioPlayer
import ge.yet.game.checkers.component.game.CheckersComponent
import ge.yet.game.checkers.component.game.DefaultCheckersComponentFactory
import ge.yet.game.checkers.component.game.store.CheckersCoin
import ge.yet.game.checkers.component.game.store.DefaultCheckersCoin
import ge.yet.game.checkers.component.result.CheckersResultComponent
import ge.yet.game.checkers.component.result.DefaultCheckersResultComponentFactory
import ge.yet.game.checkers.component.root.DefaultRootComponentFactory
import ge.yet.game.checkers.component.root.RootComponent
import ge.yet.game.checkers.data.InMemoryCheckersRepository
import ge.yet.game.checkers.domain.repository.CheckersRepository
import ge.yet.game.miniapp.metro.MiniAppSessionScope

@BindingContainer
abstract class CheckersSessionBindings {
    @Binds internal abstract fun bindRepository(impl: InMemoryCheckersRepository): CheckersRepository
    @Binds internal abstract fun bindAudio(impl: SilentCheckersAudioPlayer): CheckersAudioPlayer
    @Binds internal abstract fun bindAi(impl: DefaultCheckersAiRunner): CheckersAiRunner
    @Binds internal abstract fun bindCoin(impl: DefaultCheckersCoin): CheckersCoin
    @Binds internal abstract fun bindGameFactory(impl: DefaultCheckersComponentFactory): CheckersComponent.Factory
    @Binds internal abstract fun bindResultFactory(impl: DefaultCheckersResultComponentFactory): CheckersResultComponent.Factory
    @Binds internal abstract fun bindRootFactory(impl: DefaultRootComponentFactory): RootComponent.Factory

    companion object {
        @Provides
        @SingleIn(MiniAppSessionScope::class)
        internal fun provideRoot(factory: RootComponent.Factory, context: ComponentContext): RootComponent =
            factory.create(context)

        @Provides
        @SingleIn(MiniAppSessionScope::class)
        internal fun provideSession(component: RootComponent): CheckersSession = CheckersSession(component)
    }
}
