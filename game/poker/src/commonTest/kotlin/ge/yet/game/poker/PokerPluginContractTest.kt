package ge.yet.game.poker

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.createGraph
import ge.yet.game.miniapp.api.MiniAppId
import ge.yet.game.miniapp.audio.presets.PlacementClick
import ge.yet.game.miniapp.compose.MiniAppRegistry
import ge.yet.game.miniapp.metro.MiniAppMetroBindings
import ge.yet.game.miniapp.testkit.MiniAppContractAssertions
import ge.yet.game.miniapp.testkit.withMiniAppSession
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@DependencyGraph(
    scope = AppScope::class,
    bindingContainers = [MiniAppMetroBindings::class],
)
interface PokerPluginTestGraph {
    val registry: MiniAppRegistry
}

class PokerPluginContractTest {
    @Test
    fun `isolated graph contains exactly this plugin`() {
        val expectedId = MiniAppId("game.poker")
        val graph = createGraph<PokerPluginTestGraph>()

        MiniAppContractAssertions.assertSinglePlugin(graph.registry, expectedId)
        val plugin = assertNotNull(graph.registry[expectedId])
        MiniAppContractAssertions.assertManifest(plugin, expectedId)
    }

    @Test
    fun `plugin creates a graph retained session`() {
        val expectedId = MiniAppId("game.poker")
        val graph = createGraph<PokerPluginTestGraph>()
        val plugin = assertNotNull(graph.registry[expectedId])
        withMiniAppSession { harness ->
            val sharedSfx = PlacementClick()
            assertNotNull(harness.context.audio)
            assertNotNull(sharedSfx)
            val session = plugin.createSession(harness.context)
            assertTrue(session.wantsBanner)
            MiniAppContractAssertions.assertRetainedGraphSession(session)
            harness.resume()
        }
    }
}
