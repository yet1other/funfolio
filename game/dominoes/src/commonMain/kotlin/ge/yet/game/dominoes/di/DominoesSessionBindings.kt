package ge.yet.game.dominoes.di

import com.arkivanov.decompose.ComponentContext
import dev.zacsweers.metro.Binds
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import ge.yet.game.dominoes.DominoesSession
import ge.yet.game.dominoes.ai.DefaultDominoesAiRunner
import ge.yet.game.dominoes.ai.DominoesAiRunner
import ge.yet.game.dominoes.audio.DominoesAudioPlayer
import ge.yet.game.dominoes.audio.SilentDominoesAudio
import ge.yet.game.dominoes.component.game.DefaultDominoesComponentFactory
import ge.yet.game.dominoes.component.game.DominoesComponent
import ge.yet.game.dominoes.component.game.store.DefaultDominoesClock
import ge.yet.game.dominoes.component.game.store.DefaultDominoesSeeds
import ge.yet.game.dominoes.component.game.store.DominoesClock
import ge.yet.game.dominoes.component.game.store.DominoesSeeds
import ge.yet.game.dominoes.component.result.DefaultDominoesMatchResultComponentFactory
import ge.yet.game.dominoes.component.result.DefaultDominoesRoundResultComponentFactory
import ge.yet.game.dominoes.component.result.DominoesMatchResultComponent
import ge.yet.game.dominoes.component.result.DominoesRoundResultComponent
import ge.yet.game.dominoes.component.root.DefaultRootComponentFactory
import ge.yet.game.dominoes.component.root.RootComponent
import ge.yet.game.dominoes.data.InMemoryDominoesRepository
import ge.yet.game.dominoes.domain.repository.DominoesRepository
import ge.yet.game.miniapp.metro.MiniAppSessionScope

/** The Dominoes session bindings, included explicitly on [ge.yet.game.dominoes.DominoesSessionGraph]. */
@BindingContainer
abstract class DominoesSessionBindings {
    @Binds internal abstract fun bindRepository(impl: InMemoryDominoesRepository): DominoesRepository
    @Binds internal abstract fun bindAudio(impl: SilentDominoesAudio): DominoesAudioPlayer
    @Binds internal abstract fun bindSeeds(impl: DefaultDominoesSeeds): DominoesSeeds
    @Binds internal abstract fun bindClock(impl: DefaultDominoesClock): DominoesClock
    @Binds internal abstract fun bindGameFactory(impl: DefaultDominoesComponentFactory): DominoesComponent.Factory
    @Binds internal abstract fun bindRoundResultFactory(impl: DefaultDominoesRoundResultComponentFactory): DominoesRoundResultComponent.Factory
    @Binds internal abstract fun bindMatchResultFactory(impl: DefaultDominoesMatchResultComponentFactory): DominoesMatchResultComponent.Factory
    @Binds internal abstract fun bindRootFactory(impl: DefaultRootComponentFactory): RootComponent.Factory

    companion object {
        /** The search runs on Dispatchers.Default; the store's session coroutine cancels it. */
        @Provides
        @SingleIn(MiniAppSessionScope::class)
        internal fun provideAi(): DominoesAiRunner = DefaultDominoesAiRunner()

        @Provides
        @SingleIn(MiniAppSessionScope::class)
        internal fun provideRoot(factory: RootComponent.Factory, context: ComponentContext): RootComponent =
            factory.create(context)

        @Provides
        @SingleIn(MiniAppSessionScope::class)
        internal fun provideSession(component: RootComponent): DominoesSession = DominoesSession(component)
    }
}
