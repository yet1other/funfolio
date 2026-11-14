package ge.yet.sample.counter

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
import ge.yet.miniapp.samples.counter.generated.resources.MR
import ge.yet.miniapp.samples.counter.generated.resources.counter_miniapp_description
import ge.yet.miniapp.samples.counter.generated.resources.counter_miniapp_icon
import ge.yet.miniapp.samples.counter.generated.resources.counter_miniapp_title

@Inject
@ContributesIntoSet(AppScope::class)
class CounterPlugin(
    private val graphFactory: CounterSessionGraph.Factory,
) : MiniAppPlugin {
    override val manifest = MiniAppManifest(
        id = MiniAppId("sample.counter"),
        title = MR.strings.counter_miniapp_title,
        description = MR.strings.counter_miniapp_description,
        icon = MR.images.counter_miniapp_icon,
        category = MiniAppCategoryId("sample"),
        sortPriority = 0,
    )

    override fun createSession(context: MiniAppSessionContext): MiniAppSession {
        val graph = graphFactory.createSampleCounterSessionGraph(context)
        return RetainedMiniAppSession(graph, graph.session)
    }
}
