package ge.yet.game.fallingblocks.ui.board

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import ge.yet.game.fallingblocks.domain.model.Tetromino
import ge.yet.game.uikit.game.PieceMark
import ge.yet.game.uikit.game.pieceMark
import ge.yet.game.uikit.theme.StoneGray
import ge.yet.game.uikit.theme.TerracottaBrand
import ge.yet.game.uikit.theme.WarmSilver
import kotlin.test.Test
import kotlin.test.assertEquals

class TetrominoStyleTest {
    private val light = lightColorScheme(background = Color(0xFFF5F4ED))
    private val dark = darkColorScheme(background = Color(0xFF000000))

    @Test
    fun `seven pieces take seven distinct palette colours and marks`() {
        assertEquals(Tetromino.entries.size, Tetromino.entries.map { it.colors(light).fill }.distinct().size)
        assertEquals(Tetromino.entries.size, Tetromino.entries.map { pieceMark(it.pieceColorId()) }.distinct().size)
        assertEquals(TerracottaBrand, Tetromino.T.colors(light).fill)
        assertEquals(PieceMark.Dot, pieceMark(Tetromino.T.pieceColorId()))
        assertEquals(StoneGray, Tetromino.L.colors(light).fill)
        assertEquals(PieceMark.Slash, pieceMark(Tetromino.L.pieceColorId()))
    }

    @Test
    fun `only the charcoal piece lifts on true black`() {
        assertEquals(WarmSilver, Tetromino.J.colors(dark).fill)
        Tetromino.entries.filter { it != Tetromino.J }.forEach {
            assertEquals(it.colors(light).fill, it.colors(dark).fill, "$it")
        }
    }
}
