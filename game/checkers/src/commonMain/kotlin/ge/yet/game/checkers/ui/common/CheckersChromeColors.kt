package ge.yet.game.checkers.ui.common

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import ge.yet.game.uikit.theme.AnthropicNearBlack
import ge.yet.game.uikit.theme.BorderCream
import ge.yet.game.uikit.theme.DarkSurface
import ge.yet.game.uikit.theme.EdgeLight
import ge.yet.game.uikit.theme.ErrorCrimson
import ge.yet.game.uikit.theme.Ivory
import ge.yet.game.uikit.theme.LocalFunfolioColors
import ge.yet.game.uikit.theme.OliveGray
import ge.yet.game.uikit.theme.PureWhite
import ge.yet.game.uikit.theme.StoneGray
import ge.yet.game.uikit.theme.TerracottaBrand
import ge.yet.game.uikit.theme.WarmSand
import ge.yet.game.uikit.theme.WarmSilver

/**
 * The screen chrome around the board (turn tabs, move strip, actions, popup
 * chips), mapped from the canvas to existing tokens. The two dark greys the
 * canvas uses without a named token are read from their Material roles:
 * #252523 is the dark `outlineVariant` (Dark200) and #1E1E1C the dark
 * `surfaceVariant` (Dark150).
 */
@Immutable
internal data class CheckersChromeColors(
    val isDark: Boolean,
    val ink: Color,
    val secondaryInk: Color,
    /** Move numbers in the strip: OliveGray in light, StoneGray in dark. */
    val moveNumberInk: Color,
    val activeTab: Color,
    val activeTabInk: Color,
    val idleTab: Color,
    val idleTabInk: Color,
    /** Action buttons, the host-bar tab and the think-bar track: WarmSand, or #252523 in dark. */
    val button: Color,
    val strip: Color,
    /** Light: a 1 dp BorderCream outline. Dark: a 1 dp top hairline only. */
    val stripLine: Color,
    /** Popup chips: Ivory, or #252523 in dark. */
    val chip: Color,
    val accent: Color,
    val check: Color,
)

@Composable
internal fun rememberCheckersChromeColors(): CheckersChromeColors {
    val dark = LocalFunfolioColors.current.isDark
    val scheme = MaterialTheme.colorScheme
    return if (dark) {
        CheckersChromeColors(
            isDark = true,
            ink = Ivory,
            secondaryInk = WarmSilver,
            moveNumberInk = StoneGray,
            activeTab = TerracottaBrand,
            activeTabInk = PureWhite,
            idleTab = DarkSurface,
            idleTabInk = WarmSilver,
            button = scheme.outlineVariant,
            strip = scheme.surfaceVariant,
            stripLine = EdgeLight,
            chip = scheme.outlineVariant,
            accent = TerracottaBrand,
            check = ErrorCrimson,
        )
    } else {
        CheckersChromeColors(
            isDark = false,
            ink = AnthropicNearBlack,
            secondaryInk = OliveGray,
            moveNumberInk = OliveGray,
            activeTab = TerracottaBrand,
            activeTabInk = PureWhite,
            idleTab = AnthropicNearBlack,
            idleTabInk = Ivory,
            button = WarmSand,
            strip = Ivory,
            stripLine = BorderCream,
            chip = Ivory,
            accent = TerracottaBrand,
            check = ErrorCrimson,
        )
    }
}
