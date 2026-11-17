package ge.yet.game.checkers.di

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.GraphExtension
import dev.zacsweers.metro.Provides
import ge.yet.game.checkers.CheckersSession
import ge.yet.game.miniapp.compose.MiniAppSessionContext
import ge.yet.game.miniapp.metro.MiniAppSessionScope

@GraphExtension(
    scope = MiniAppSessionScope::class,
    bindingContainers = [CheckersSessionBindings::class],
)
interface CheckersSessionGraph {
    val session: CheckersSession

    @ContributesTo(AppScope::class)
    @GraphExtension.Factory
    fun interface Factory {
        fun createGameCheckersSessionGraph(
            @Provides context: MiniAppSessionContext,
        ): CheckersSessionGraph
    }
}
