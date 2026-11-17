package ge.yet.game.chess.di

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.GraphExtension
import dev.zacsweers.metro.Provides
import ge.yet.game.chess.ChessSession
import ge.yet.game.miniapp.compose.MiniAppSessionContext
import ge.yet.game.miniapp.metro.MiniAppSessionScope

@GraphExtension(
    scope = MiniAppSessionScope::class,
    bindingContainers = [ChessSessionBindings::class],
)
interface ChessSessionGraph {
    val session: ChessSession

    @ContributesTo(AppScope::class)
    @GraphExtension.Factory
    fun interface Factory {
        fun createGameChessSessionGraph(
            @Provides context: MiniAppSessionContext,
        ): ChessSessionGraph
    }
}
