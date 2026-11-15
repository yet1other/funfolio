package ge.yet.game.fallingblocks.ui.board

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import ge.yet.game.fallingblocks.domain.model.Tetromino
import ge.yet.game.uikit.game.SeventhPieceId
import ge.yet.game.uikit.game.inkMarkFor
import ge.yet.game.uikit.game.themedPieceColor
import ge.yet.game.uikit.theme.AnthropicNearBlack
import ge.yet.game.uikit.theme.Ivory

internal data class PieceColors(
    val fill: Color,
    val content: Color,
    val highlight: Color,
    val outline: Color,
)

/**
 * The shared piece id of each tetromino: six family colours with their marks,
 * plus StoneGray with the slash for L. The pairs do not follow any reference set.
 */
internal fun Tetromino.pieceColorId(): Int = when (this) {
    Tetromino.T -> 1 // Terracotta · dot
    Tetromino.I -> 2 // Olive · bar
    Tetromino.S -> 3 // FocusBlue · ring
    Tetromino.O -> 4 // Ochre · cross
    Tetromino.Z -> 5 // Crimson · chevron
    Tetromino.J -> 6 // DarkWarm (WarmSilver on true black) · square
    Tetromino.L -> SeventhPieceId // StoneGray · slash
}

internal fun Tetromino.colors(scheme: ColorScheme): PieceColors {
    val isDark = scheme.background.luminance() < 0.5f
    val fill = themedPieceColor(pieceColorId(), isDark)
    val content = if (inkMarkFor(fill).luminance() > 0.5f) Ivory else AnthropicNearBlack
    return PieceColors(
        fill = fill,
        content = content,
        highlight = lerp(fill, Ivory, 0.3f),
        outline = lerp(fill, AnthropicNearBlack, 0.2f),
    )
}
