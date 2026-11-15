package ge.yet.game.twentyfortyeight.ui.board

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import ge.yet.game.twentyfortyeight.ui.overlay.tutorialPointerColor
import ge.yet.game.uikit.theme.NotchShape
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class LedgerTileTest {

    @Test
    fun pips_stay_on_one_row_up_to_nine_then_split_evenly() {
        assertEquals(1, pipsPerRow(1))
        assertEquals(9, pipsPerRow(9))
        assertEquals(5, pipsPerRow(10))
        assertEquals(9, pipsPerRow(17))
    }

    @Test
    fun only_notched_tiles_take_the_folio_notch() {
        assertIs<NotchShape>(tileShape(notched = true, tileSize = 72.dp))
        assertIs<RoundedCornerShape>(tileShape(notched = false, tileSize = 72.dp))
    }

    @Test
    fun tutorial_pointer_is_ivory_on_dark_and_near_black_on_light() {
        assertEquals(Color(0xFFFAF9F5), tutorialPointerColor(isDark = true))
        val light = tutorialPointerColor(isDark = false)
        assertEquals(0.85f, light.alpha, 0.01f)
        assertEquals(Color(0xFF141413).copy(alpha = light.alpha), light)
    }
}
