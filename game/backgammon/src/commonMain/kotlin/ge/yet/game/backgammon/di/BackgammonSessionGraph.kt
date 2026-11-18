package ge.yet.game.backgammon.di

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.GraphExtension
import dev.zacsweers.metro.Provides
import ge.yet.game.backgammon.BackgammonSession
import ge.yet.game.miniapp.compose.MiniAppSessionContext
import ge.yet.game.miniapp.metro.MiniAppSessionScope

@GraphExtension(
    scope = MiniAppSessionScope::class,
    bindingContainers = [BackgammonSessionBindings::class],
)
interface BackgammonSessionGraph {
    val session: BackgammonSession

    @ContributesTo(AppScope::class)
    @GraphExtension.Factory
    fun interface Factory {
        fun createGameBackgammonSessionGraph(
            @Provides context: MiniAppSessionContext,
        ): BackgammonSessionGraph
    }
}
