package ge.yet.game.screen.catalog

import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

class CatalogLayoutPolicyTest {

    @Test
    fun columns_switch_to_two_at_840dp() {
        assertEquals(1, catalogColumnCount(839.dp))
        assertEquals(2, catalogColumnCount(840.dp))
        assertEquals(2, catalogColumnCount(1600.dp))
    }

    @Test
    fun gutters_are_16dp_compact_and_32dp_expanded() {
        assertEquals(16.dp, catalogOuterPadding(700.dp))
        assertEquals(32.dp, catalogOuterPadding(1000.dp))
    }

    @Test
    fun content_width_caps_by_window_class() {
        assertEquals(390.dp, catalogContentWidth(390.dp))
        assertEquals(560.dp + 32.dp, catalogContentWidth(700.dp))
        assertEquals(1000.dp, catalogContentWidth(1000.dp))
        assertEquals(1200.dp, catalogContentWidth(1600.dp))
    }

    @Test
    fun safe_drawing_insets_are_added_to_content_padding_once() {
        val padding = catalogContentPadding(
            contentPadding = 20.dp,
            safeTop = 24.dp,
            safeBottom = 16.dp,
        )

        assertEquals(20.dp, padding.start)
        assertEquals(20.dp, padding.end)
        assertEquals(44.dp, padding.top)
        assertEquals(36.dp, padding.bottom)
    }
}
