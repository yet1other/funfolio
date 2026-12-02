package ge.yet.game.solitaire.di

import com.arkivanov.decompose.ComponentContext
import dev.zacsweers.metro.Binds
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import ge.yet.game.miniapp.metro.MiniAppSessionScope
import ge.yet.game.solitaire.SolitaireSession
import ge.yet.game.solitaire.audio.SolitaireAudioAdapter
import ge.yet.game.solitaire.audio.SolitaireAudioPlayer
import ge.yet.game.solitaire.component.game.DefaultSolitaireComponentFactory
import ge.yet.game.solitaire.component.game.SolitaireComponent
import ge.yet.game.solitaire.component.result.DefaultSolitaireResultComponentFactory
import ge.yet.game.solitaire.component.result.SolitaireResultComponent
import ge.yet.game.solitaire.component.root.DefaultRootComponentFactory
import ge.yet.game.solitaire.component.root.RootComponent
import ge.yet.game.solitaire.data.DefaultSolitaireDeals
import ge.yet.game.solitaire.data.SolitairePersistence
import ge.yet.game.solitaire.domain.repository.SolitaireDeals
import ge.yet.game.solitaire.domain.repository.SolitaireRepository
import ge.yet.game.solitaire.engine.DefaultSolitaireSolverRunner
import ge.yet.game.solitaire.engine.SolitaireSolverRunner

/** The Solitaire session bindings, included explicitly on [ge.yet.game.solitaire.SolitaireSessionGraph]. */
@BindingContainer
abstract class SolitaireSessionBindings {
    @Binds internal abstract fun bindRepository(impl: SolitairePersistence): SolitaireRepository
    @Binds internal abstract fun bindDeals(impl: DefaultSolitaireDeals): SolitaireDeals
    @Binds internal abstract fun bindAudio(impl: SolitaireAudioAdapter): SolitaireAudioPlayer
    @Binds internal abstract fun bindGameFactory(impl: DefaultSolitaireComponentFactory): SolitaireComponent.Factory
    @Binds internal abstract fun bindResultFactory(impl: DefaultSolitaireResultComponentFactory): SolitaireResultComponent.Factory
    @Binds internal abstract fun bindRootFactory(impl: DefaultRootComponentFactory): RootComponent.Factory

    companion object {
        /** The solver runs on Dispatchers.Default; the store's session coroutine cancels it. */
        @Provides
        @SingleIn(MiniAppSessionScope::class)
        internal fun provideSolver(): SolitaireSolverRunner = DefaultSolitaireSolverRunner()

        @Provides
        @SingleIn(MiniAppSessionScope::class)
        internal fun provideRoot(factory: RootComponent.Factory, context: ComponentContext): RootComponent =
            factory.create(context)

        @Provides
        @SingleIn(MiniAppSessionScope::class)
        internal fun provideSession(component: RootComponent): SolitaireSession = SolitaireSession(component)
    }
}
