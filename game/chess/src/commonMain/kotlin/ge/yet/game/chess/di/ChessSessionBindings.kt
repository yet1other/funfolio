package ge.yet.game.chess.di

import com.arkivanov.decompose.ComponentContext
import dev.zacsweers.metro.Binds
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import ge.yet.game.chess.ChessSession
import ge.yet.game.chess.ai.ChessAiRunner
import ge.yet.game.chess.ai.DefaultChessAiRunner
import ge.yet.game.chess.audio.ChessAudioPlayer
import ge.yet.game.chess.audio.SilentChessAudioPlayer
import ge.yet.game.chess.component.game.ChessComponent
import ge.yet.game.chess.component.game.DefaultChessComponentFactory
import ge.yet.game.chess.component.game.store.ChessCoin
import ge.yet.game.chess.component.game.store.DefaultChessCoin
import ge.yet.game.chess.component.result.ChessResultComponent
import ge.yet.game.chess.component.result.DefaultChessResultComponentFactory
import ge.yet.game.chess.component.root.DefaultRootComponentFactory
import ge.yet.game.chess.component.root.RootComponent
import ge.yet.game.chess.data.InMemoryChessRepository
import ge.yet.game.chess.domain.repository.ChessRepository
import ge.yet.game.miniapp.metro.MiniAppSessionScope

@BindingContainer
abstract class ChessSessionBindings {
    @Binds internal abstract fun bindRepository(impl: InMemoryChessRepository): ChessRepository
    @Binds internal abstract fun bindAudio(impl: SilentChessAudioPlayer): ChessAudioPlayer
    @Binds internal abstract fun bindAi(impl: DefaultChessAiRunner): ChessAiRunner
    @Binds internal abstract fun bindCoin(impl: DefaultChessCoin): ChessCoin
    @Binds internal abstract fun bindGameFactory(impl: DefaultChessComponentFactory): ChessComponent.Factory
    @Binds internal abstract fun bindResultFactory(impl: DefaultChessResultComponentFactory): ChessResultComponent.Factory
    @Binds internal abstract fun bindRootFactory(impl: DefaultRootComponentFactory): RootComponent.Factory

    companion object {
        @Provides
        @SingleIn(MiniAppSessionScope::class)
        internal fun provideRoot(factory: RootComponent.Factory, context: ComponentContext): RootComponent =
            factory.create(context)

        @Provides
        @SingleIn(MiniAppSessionScope::class)
        internal fun provideSession(component: RootComponent): ChessSession = ChessSession(component)
    }
}
