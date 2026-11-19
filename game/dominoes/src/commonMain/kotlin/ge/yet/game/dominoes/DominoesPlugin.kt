package ge.yet.game.dominoes

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import ge.yet.game.miniapp.api.MiniAppCategoryId
import ge.yet.game.miniapp.api.MiniAppId
import ge.yet.game.miniapp.compose.MiniAppManifest
import ge.yet.game.miniapp.compose.MiniAppPlugin
import ge.yet.game.miniapp.compose.MiniAppSession
import ge.yet.game.miniapp.compose.MiniAppSessionContext
import ge.yet.game.miniapp.metro.RetainedMiniAppSession
import ge.yet.game.dominoes.generated.resources.MR
import ge.yet.game.dominoes.generated.resources.dominoes_miniapp_description
import ge.yet.game.dominoes.generated.resources.dominoes_miniapp_icon
import ge.yet.game.dominoes.generated.resources.dominoes_miniapp_title

@Inject
@ContributesIntoSet(AppScope::class)
class DominoesPlugin(
    private val graphFactory: DominoesSessionGraph.Factory,
) : MiniAppPlugin {
    override val manifest = MiniAppManifest(
        id = MiniAppId("game.dominoes"), title = MR.strings.dominoes_miniapp_title, description = MR.strings.dominoes_miniapp_description,
        icon = MR.images.dominoes_miniapp_icon, category = MiniAppCategoryId("game"), sortPriority = 0,
    )
    override fun createSession(context: MiniAppSessionContext): MiniAppSession {
        val graph = graphFactory.createGameDominoesSessionGraph(context)
        return RetainedMiniAppSession(graph, graph.session)
    }
}
