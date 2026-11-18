package ge.yet.game.backgammon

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
import ge.yet.game.backgammon.generated.resources.MR
import ge.yet.game.backgammon.generated.resources.backgammon_miniapp_description
import ge.yet.game.backgammon.generated.resources.backgammon_miniapp_icon
import ge.yet.game.backgammon.generated.resources.backgammon_miniapp_title
import ge.yet.game.backgammon.di.BackgammonSessionGraph

@Inject
@ContributesIntoSet(AppScope::class)
class BackgammonPlugin(
    private val graphFactory: BackgammonSessionGraph.Factory,
) : MiniAppPlugin {
    override val manifest = MiniAppManifest(
        id = MiniAppId("game.backgammon"), title = MR.strings.backgammon_miniapp_title, description = MR.strings.backgammon_miniapp_description,
        icon = MR.images.backgammon_miniapp_icon, category = MiniAppCategoryId("game"), sortPriority = 0,
    )
    override fun createSession(context: MiniAppSessionContext): MiniAppSession {
        val graph = graphFactory.createGameBackgammonSessionGraph(context)
        return RetainedMiniAppSession(graph, graph.session)
    }
}
