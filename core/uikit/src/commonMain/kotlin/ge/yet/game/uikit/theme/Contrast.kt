package ge.yet.game.uikit.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import kotlin.math.max
import kotlin.math.min

/**
 * WCAG 2.x contrast ratio of [foreground] over [background], from 1 to 21.
 * A translucent foreground is composited over the background first.
 */
fun contrastRatio(foreground: Color, background: Color): Float {
    val fg = foreground.compositeOver(background).luminance()
    val bg = background.luminance()
    return (max(fg, bg) + 0.05f) / (min(fg, bg) + 0.05f)
}
