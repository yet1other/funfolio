package ge.yet.game.uikit.components.scoresheet

import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ScoreSheetModelTest {
    private fun ply(index: Int, first: Boolean) = ScoreSheetPly(index = index, first = first, notation = "p$index")

    @Test
    fun pairs_the_first_and_second_side_by_move_number() {
        val rows = scoreSheetRows(listOf(ply(0, true), ply(1, false), ply(2, true)))

        assertEquals(
            listOf(
                ScoreSheetRow(1, first = ply(0, true), second = ply(1, false)),
                ScoreSheetRow(2, first = ply(2, true), second = null),
            ),
            rows,
        )
    }

    @Test
    fun a_game_opened_by_the_second_side_starts_with_an_empty_first_cell() {
        val rows = scoreSheetRows(listOf(ply(1, false), ply(2, true)))

        assertEquals(ScoreSheetRow(1, first = null, second = ply(1, false)), rows.first())
        assertEquals(ScoreSheetRow(2, first = ply(2, true), second = null), rows.last())
    }

    @Test
    fun falls_back_to_one_column_only_below_a_72_dp_cell() {
        assertFalse(scoreSheetColumns(390.dp, fontScale = 2f).oneColumn)
        assertTrue(scoreSheetColumns(390.dp, fontScale = 2f).cell >= 72.dp)
        assertTrue(scoreSheetColumns(250.dp, fontScale = 2f).oneColumn)
    }

    @Test
    fun the_number_column_grows_with_the_type_up_to_twice() {
        assertEquals(36.dp, scoreSheetColumns(390.dp, fontScale = 0.8f).number)
        assertEquals(54.dp, scoreSheetColumns(390.dp, fontScale = 1.5f).number)
        assertEquals(72.dp, scoreSheetColumns(390.dp, fontScale = 3f).number)
    }
}
