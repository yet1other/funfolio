package ge.yet.game.dominoes

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.GraphExtension
import dev.zacsweers.metro.Provides
import ge.yet.game.dominoes.di.DominoesSessionBindings
import ge.yet.game.miniapp.compose.MiniAppSessionContext
import ge.yet.game.miniapp.metro.MiniAppSessionScope

@GraphExtension(
    scope = MiniAppSessionScope::class,
    bindingContainers = [DominoesSessionBindings::class],
)
interface DominoesSessionGraph {
    val session: DominoesSession

    @ContributesTo(AppScope::class)
    @GraphExtension.Factory
    fun interface Factory {
        fun createGameDominoesSessionGraph(
            @Provides context: MiniAppSessionContext,
        ): DominoesSessionGraph
    }
}
