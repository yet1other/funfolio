package ge.yet.game.poker

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.GraphExtension
import dev.zacsweers.metro.Provides
import ge.yet.game.miniapp.compose.MiniAppSessionContext
import ge.yet.game.miniapp.metro.MiniAppSessionScope
import ge.yet.game.poker.di.PokerSessionBindings

@GraphExtension(
    scope = MiniAppSessionScope::class,
    bindingContainers = [PokerSessionBindings::class],
)
interface PokerSessionGraph {
    val session: PokerSession

    @ContributesTo(AppScope::class)
    @GraphExtension.Factory
    fun interface Factory {
        fun createGamePokerSessionGraph(
            @Provides context: MiniAppSessionContext,
        ): PokerSessionGraph
    }
}
