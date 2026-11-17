package ge.yet.game.checkers

import com.arkivanov.decompose.ComponentContext
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.GraphExtension
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import ge.yet.game.miniapp.compose.MiniAppSessionContext
import ge.yet.game.miniapp.metro.MiniAppSessionScope
import ge.yet.game.checkers.component.root.DefaultRootComponent
import ge.yet.game.checkers.component.root.RootComponent

@GraphExtension(MiniAppSessionScope::class)
interface CheckersSessionGraph {
    val session: CheckersSession

    @Provides @SingleIn(MiniAppSessionScope::class)
    fun provideComponent(componentContext: ComponentContext): RootComponent = DefaultRootComponent(componentContext)

    @Provides @SingleIn(MiniAppSessionScope::class)
    fun provideSession(component: RootComponent): CheckersSession = CheckersSession(component)

    @ContributesTo(AppScope::class)
    @GraphExtension.Factory
    fun interface Factory {
        fun createGameCheckersSessionGraph(
            @Provides context: MiniAppSessionContext,
        ): CheckersSessionGraph
    }
}
