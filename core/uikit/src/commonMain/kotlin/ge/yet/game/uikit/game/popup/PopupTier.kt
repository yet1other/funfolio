package ge.yet.game.uikit.game.popup

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * The four reward sizes from the Tokens board (game tokens). A game picks the
 * tier from its own event; the tier sets size, rise, length, overshoot,
 * particles and whether the board may punch.
 *
 * Text style and color by tier: S is sans 600 on a surface-high pill; M is
 * serif 400 in ink; L is serif 400 in primary; XL is serif 400 with tally
 * strokes.
 */
enum class PopupTier(
    val fontSize: TextUnit,
    val serif: Boolean,
    val rise: Dp,
    val durationMillis: Int,
    /** Peak scale; 1 means no overshoot. */
    val overshoot: Float,
    /** Paper flecks emitted with the popup. */
    val particles: Int,
    /** Board punch; only XL moves the board, and never in reduced motion. */
    val punch: Dp,
) {
    S(fontSize = 14.sp, serif = false, rise = 12.dp, durationMillis = 600, overshoot = 1f, particles = 0, punch = 0.dp),
    M(fontSize = 22.sp, serif = true, rise = 16.dp, durationMillis = 700, overshoot = 1f, particles = 8, punch = 0.dp),
    L(fontSize = 32.sp, serif = true, rise = 20.dp, durationMillis = 800, overshoot = 1.12f, particles = 16, punch = 0.dp),
    XL(fontSize = 44.sp, serif = true, rise = 24.dp, durationMillis = 900, overshoot = 1.12f, particles = 24, punch = 6.dp),
}

/** After this long a popup may no longer cover the cells of the next move; it rises and fades to 40%. */
const val PopupCoverLimitMillis = 300
const val PopupFadedAlpha = 0.4f
