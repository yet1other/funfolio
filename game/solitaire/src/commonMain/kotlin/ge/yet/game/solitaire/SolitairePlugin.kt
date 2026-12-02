package ge.yet.game.solitaire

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
import ge.yet.game.solitaire.generated.resources.MR
import ge.yet.game.solitaire.generated.resources.solitaire_miniapp_description
import ge.yet.game.solitaire.generated.resources.solitaire_miniapp_icon
import ge.yet.game.solitaire.generated.resources.solitaire_miniapp_title

@Inject
@ContributesIntoSet(AppScope::class)
class SolitairePlugin(
    private val graphFactory: SolitaireSessionGraph.Factory,
) : MiniAppPlugin {
    override val manifest = MiniAppManifest(
        id = MiniAppId("game.solitaire"), title = MR.strings.solitaire_miniapp_title, description = MR.strings.solitaire_miniapp_description,
        icon = MR.images.solitaire_miniapp_icon, category = MiniAppCategoryId("game"), sortPriority = 0,
    )
    override fun createSession(context: MiniAppSessionContext): MiniAppSession {
        val graph = graphFactory.createGameSolitaireSessionGraph(context)
        return RetainedMiniAppSession(graph, graph.session)
    }
}
