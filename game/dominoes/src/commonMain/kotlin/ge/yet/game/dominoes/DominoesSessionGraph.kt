package ge.yet.game.dominoes

import com.arkivanov.decompose.ComponentContext
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.GraphExtension
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import ge.yet.game.miniapp.compose.MiniAppSessionContext
import ge.yet.game.miniapp.metro.MiniAppSessionScope
import ge.yet.game.dominoes.component.root.DefaultRootComponent
import ge.yet.game.dominoes.component.root.RootComponent

@GraphExtension(MiniAppSessionScope::class)
interface DominoesSessionGraph {
    val session: DominoesSession

    @Provides @SingleIn(MiniAppSessionScope::class)
    fun provideComponent(componentContext: ComponentContext): RootComponent = DefaultRootComponent(componentContext)

    @Provides @SingleIn(MiniAppSessionScope::class)
    fun provideSession(component: RootComponent): DominoesSession = DominoesSession(component)

    @ContributesTo(AppScope::class)
    @GraphExtension.Factory
    fun interface Factory {
        fun createGameDominoesSessionGraph(
            @Provides context: MiniAppSessionContext,
        ): DominoesSessionGraph
    }
}
