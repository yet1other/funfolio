package ge.yet.game.miniapp.testkit

import ge.yet.game.miniapp.api.MiniAppId
import ge.yet.game.miniapp.api.requireValid
import ge.yet.game.miniapp.compose.MiniAppManifest
import ge.yet.game.miniapp.compose.MiniAppPlugin
import ge.yet.game.miniapp.compose.MiniAppRegistry
import ge.yet.game.miniapp.compose.MiniAppSession
import ge.yet.game.miniapp.metro.RetainedMiniAppSession
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

object MiniAppContractAssertions {
    fun assertSinglePlugin(registry: MiniAppRegistry, expectedId: MiniAppId) {
        assertEquals(listOf(expectedId), registry.manifests.map { it.id })
        assertNotNull(registry[expectedId])
    }

    fun assertManifest(plugin: MiniAppPlugin, expectedId: MiniAppId) {
        assertEquals(expectedId, plugin.manifest.id)
        plugin.manifest.id.requireValid()
    }

    fun assertRetainedGraphSession(session: MiniAppSession) {
        assertTrue(
            session is RetainedMiniAppSession<*>,
            "MiniAppPlugin must return RetainedMiniAppSession so the child graph stays alive",
        )
    }

    fun assertBackConsumed(session: MiniAppSession) {
        assertTrue(session.handleBack())
    }

    fun assertBackNotConsumed(session: MiniAppSession) {
        assertFalse(session.handleBack())
    }

    /**
     * Asserts that Back on a terminal Result delegates to the host.
     *
     * A Result screen must return `false` from `MiniAppSession.handleBack`
     * without popping its own stack: the host owns Back there and closes
     * the session. Returning `true` without internal navigation is the
     * Falling Blocks regression — session audio keeps playing and catalog
     * cards stay locked because the runtime still treats the MiniApp as
     * running.
     */
    fun assertBackDelegatesToHostOnResult(session: MiniAppSession) {
        assertFalse(
            session.handleBack(),
            "Back on Result must return false so the host closes the session, " +
                "stops session audio and unlocks the catalog",
        )
    }

    /** Asserts the manifest's moko title, description and icon resolve on the current platform. */
    fun assertResourcesResolvable(manifest: MiniAppManifest) {
        assertTrue(resolveText(manifest.title).isNotBlank(), "title must resolve")
        assertTrue(resolveText(manifest.description).isNotBlank(), "description must resolve")
        assertTrue(imageResolves(manifest.icon), "icon must resolve")
    }
}
