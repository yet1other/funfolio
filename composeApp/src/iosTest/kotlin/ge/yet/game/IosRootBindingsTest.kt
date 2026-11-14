package ge.yet.game

import dev.icerock.moko.resources.desc.Resource
import dev.icerock.moko.resources.desc.StringDesc
import ge.yet.game.di.getNativeAppGraph
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull

class IosRootBindingsTest {

    @Test
    fun production_manifests_resolve_moko_titles_and_icons_for_swift() {
        getNativeAppGraph().miniAppRegistry.manifests.forEach { manifest ->
            val title = StringDesc.Resource(manifest.title).localized()
            // An unresolved key comes back unchanged on Apple platforms.
            assertNotEquals(manifest.title.resourceId, title, "${manifest.id.value} title must resolve")
            assertNotNull(manifest.icon.toUIImage(), "${manifest.id.value} icon must resolve")
        }
    }

    @Test
    fun state_flow_value_reports_current_and_updates() {
        val flow = MutableStateFlow(false)
        val value = flow.asValue()
        val seen = mutableListOf<Boolean>()

        val cancellation = value.subscribe { seen += it }
        flow.value = true
        cancellation.cancel()
        flow.value = false

        assertEquals(listOf(false, true), seen)
        assertEquals(false, value.value)
    }
}
