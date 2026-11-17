package ge.yet.game.chess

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
import ge.yet.game.chess.generated.resources.MR
import ge.yet.game.chess.generated.resources.chess_miniapp_description
import ge.yet.game.chess.generated.resources.chess_miniapp_icon
import ge.yet.game.chess.generated.resources.chess_miniapp_title
import ge.yet.game.chess.di.ChessSessionGraph

@Inject
@ContributesIntoSet(AppScope::class)
class ChessPlugin(
    private val graphFactory: ChessSessionGraph.Factory,
) : MiniAppPlugin {
    override val manifest = MiniAppManifest(
        id = MiniAppId("game.chess"), title = MR.strings.chess_miniapp_title, description = MR.strings.chess_miniapp_description,
        icon = MR.images.chess_miniapp_icon, category = MiniAppCategoryId("game"), sortPriority = 0,
    )
    override fun createSession(context: MiniAppSessionContext): MiniAppSession {
        val graph = graphFactory.createGameChessSessionGraph(context)
        return RetainedMiniAppSession(graph, graph.session)
    }
}
