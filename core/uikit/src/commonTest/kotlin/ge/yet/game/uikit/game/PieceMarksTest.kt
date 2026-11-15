package ge.yet.game.uikit.game

import ge.yet.game.uikit.theme.InkMark
import ge.yet.game.uikit.theme.InkMarkDark
import ge.yet.game.uikit.theme.Piece6Dark
import ge.yet.game.uikit.theme.pieceColor
import kotlin.test.Test
import kotlin.test.assertEquals

class PieceMarksTest {

    @Test
    fun each_piece_color_has_its_own_mark() {
        assertEquals(
            listOf(PieceMark.Dot, PieceMark.Bar, PieceMark.Ring, PieceMark.Cross, PieceMark.Chevron, PieceMark.Square),
            (1..6).map(::pieceMark),
        )
        assertEquals(6, (1..6).map(::pieceMark).toSet().size)
    }

    @Test
    fun ids_outside_one_to_six_wrap_instead_of_crashing() {
        assertEquals(PieceMark.Dot, pieceMark(7))
        assertEquals(PieceMark.Square, pieceMark(0))
    }

    @Test
    fun ink_follows_the_board_light_ink_on_dark_pieces() {
        // Terracotta, Olive, Crimson and DarkWarm take Ivory ink; Blue and Ochre take NearBlack ink.
        assertEquals(
            listOf(InkMark, InkMark, InkMarkDark, InkMarkDark, InkMark, InkMark),
            (1..6).map { inkMarkFor(pieceColor(it)) },
        )
    }

    @Test
    fun charcoal_piece_lifts_on_true_black_and_takes_dark_ink() {
        assertEquals(Piece6Dark, themedPieceColor(6, isDark = true))
        assertEquals(pieceColor(6), themedPieceColor(6, isDark = false))
        assertEquals(pieceColor(1), themedPieceColor(1, isDark = true))
        assertEquals(InkMarkDark, inkMarkFor(Piece6Dark))
    }
}
