package ge.yet.game.solitaire

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.GraphExtension
import dev.zacsweers.metro.Provides
import ge.yet.game.miniapp.compose.MiniAppSessionContext
import ge.yet.game.miniapp.metro.MiniAppSessionScope
import ge.yet.game.solitaire.di.SolitaireSessionBindings

@GraphExtension(
    scope = MiniAppSessionScope::class,
    bindingContainers = [SolitaireSessionBindings::class],
)
interface SolitaireSessionGraph {
    val session: SolitaireSession

    @ContributesTo(AppScope::class)
    @GraphExtension.Factory
    fun interface Factory {
        fun createGameSolitaireSessionGraph(
            @Provides context: MiniAppSessionContext,
        ): SolitaireSessionGraph
    }
}
