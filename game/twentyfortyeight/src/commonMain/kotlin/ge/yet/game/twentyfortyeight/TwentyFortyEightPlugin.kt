package ge.yet.game.twentyfortyeight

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
import ge.yet.game.twentyfortyeight.di.TwentyFortyEightSessionGraph
import ge.yet.game.twentyfortyeight.generated.resources.MR
import ge.yet.game.twentyfortyeight.generated.resources.twentyfortyeight_miniapp_description
import ge.yet.game.twentyfortyeight.generated.resources.twentyfortyeight_miniapp_icon
import ge.yet.game.twentyfortyeight.generated.resources.twentyfortyeight_miniapp_title

@Inject
@ContributesIntoSet(AppScope::class)
class TwentyFortyEightPlugin(
    private val graphFactory: TwentyFortyEightSessionGraph.Factory,
) : MiniAppPlugin {
    override val manifest = MiniAppManifest(
        id = MiniAppId("game.twentyfortyeight"),
        title = MR.strings.twentyfortyeight_miniapp_title,
        description = MR.strings.twentyfortyeight_miniapp_description,
        icon = MR.images.twentyfortyeight_miniapp_icon,
        category = MiniAppCategoryId("game"),
        sortPriority = 100,
    )

    override fun createSession(context: MiniAppSessionContext): MiniAppSession {
        val graph = graphFactory.createGameTwentyfortyeightSessionGraph(context)
        return RetainedMiniAppSession(graph, graph.session)
    }
}
