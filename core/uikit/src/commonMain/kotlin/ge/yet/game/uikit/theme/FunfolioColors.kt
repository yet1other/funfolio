package ge.yet.game.uikit.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Pressed Paper tokens that have no Material 3 role.
 *
 * Read them with `LocalFunfolioColors.current`. [FunfolioTheme] provides the
 * light or dark set to match its color scheme.
 */
@Immutable
data class FunfolioColors(
    /** True for the dark set; for the few states whose recipe differs by mode. */
    val isDark: Boolean,
    val primaryPressed: Color,
    val primaryDisabled: Color,
    val secondaryPressed: Color,
    val stateOverlay: Color,
    /** Top edge of raised surfaces. [Color.Transparent] in light, where hairlines do the job. */
    val edgeLight: Color,
    val focusRing: Color,
    /** Color of piece 6 (DarkWarm in light, [Piece6Dark] in dark). */
    val piece6: Color,
    val inkMark: Color,
    val inkMarkDark: Color,
)

val LightFunfolioColors = FunfolioColors(
    isDark = false,
    primaryPressed = PrimaryPressed,
    primaryDisabled = PrimaryDisabled,
    secondaryPressed = RingWarm,
    stateOverlay = StateOverlay,
    edgeLight = Color.Transparent,
    focusRing = FocusBlue,
    piece6 = DarkWarm,
    inkMark = InkMark,
    inkMarkDark = InkMarkDark,
)

val DarkFunfolioColors = FunfolioColors(
    isDark = true,
    primaryPressed = PrimaryPressed,
    primaryDisabled = PrimaryDisabled,
    secondaryPressed = Color(0xFF3A3A38), // Dark400
    stateOverlay = StateOverlayDark,
    edgeLight = EdgeLight,
    focusRing = FocusBlue,
    piece6 = Piece6Dark,
    inkMark = InkMark,
    inkMarkDark = InkMarkDark,
)

val LocalFunfolioColors = staticCompositionLocalOf { LightFunfolioColors }
