package ge.yet.game.chess.ui.board

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import ge.yet.game.uikit.theme.AnthropicNearBlack
import ge.yet.game.uikit.theme.DarkSurface
import ge.yet.game.uikit.theme.ErrorCrimson
import ge.yet.game.uikit.theme.Ivory
import ge.yet.game.uikit.theme.LocalFunfolioColors
import ge.yet.game.uikit.theme.OliveGray
import ge.yet.game.uikit.theme.StoneGray
import ge.yet.game.uikit.theme.TerracottaBrand
import ge.yet.game.uikit.theme.WarmSand
import ge.yet.game.uikit.theme.WarmSilver

/** Light board cell: Ivory in light mode, DarkSurface in dark mode. */
internal val BoardLightCell: Color = Ivory
internal val BoardLightCellDark: Color = DarkSurface

/** Dark board cell, light mode: 45% StoneGray mixed into WarmSand (#BCBBB2). */
internal val BoardDarkCell: Color = lerp(WarmSand, StoneGray, 0.45f)

/** Dark board cell, dark mode: Dark150 (#1E1E1C), 36% DarkSurface mixed into NearBlack. */
internal val BoardDarkCellDark: Color = lerp(AnthropicNearBlack, DarkSurface, 0.36f)

/** Every colour the board draws, resolved once per theme. */
@Immutable
internal data class ChessBoardColors(
    val isDark: Boolean,
    val lightCell: Color,
    val darkCell: Color,
    val coordinates: Color,
    val whiteFill: Color,
    val whiteOutline: Color,
    val whiteOutlineWidthDp: Float,
    val blackFill: Color,
    val blackInner: Color,
    val selection: Color,
    val dot: Color,
    val capture: Color,
    val check: Color,
    /** The straightedge of your move (vs AI) or White's (two players): Terracotta at 85%. */
    val whiteStraightedge: Color,
    /** The straightedge of the reply: StoneGray, WarmSilver in dark mode. */
    val blackStraightedge: Color,
    val stateOverlay: Color,
    val bevelShade: Color,
)

@Composable
internal fun rememberChessBoardColors(): ChessBoardColors {
    val dark = LocalFunfolioColors.current.isDark
    return if (dark) DarkBoardColors else LightBoardColors
}

internal val LightBoardColors = ChessBoardColors(
    isDark = false,
    lightCell = BoardLightCell,
    darkCell = BoardDarkCell,
    coordinates = OliveGray,
    whiteFill = Ivory,
    whiteOutline = AnthropicNearBlack,
    whiteOutlineWidthDp = 2f,
    blackFill = AnthropicNearBlack,
    blackInner = Ivory,
    selection = TerracottaBrand,
    dot = AnthropicNearBlack.copy(alpha = 0.35f),
    capture = AnthropicNearBlack.copy(alpha = 0.45f),
    check = ErrorCrimson,
    whiteStraightedge = TerracottaBrand.copy(alpha = 0.85f),
    blackStraightedge = StoneGray,
    stateOverlay = AnthropicNearBlack.copy(alpha = 0.08f),
    bevelShade = AnthropicNearBlack.copy(alpha = 0.18f),
)

internal val DarkBoardColors = ChessBoardColors(
    isDark = true,
    lightCell = BoardLightCellDark,
    darkCell = BoardDarkCellDark,
    coordinates = WarmSilver,
    whiteFill = Ivory,
    whiteOutline = AnthropicNearBlack,
    whiteOutlineWidthDp = 1.5f,
    blackFill = StoneGray,
    blackInner = AnthropicNearBlack,
    selection = TerracottaBrand,
    dot = Ivory.copy(alpha = 0.38f),
    capture = Ivory.copy(alpha = 0.5f),
    check = ErrorCrimson,
    whiteStraightedge = TerracottaBrand.copy(alpha = 0.85f),
    blackStraightedge = WarmSilver,
    stateOverlay = Ivory.copy(alpha = 0.08f),
    // No shadows on true black: depth comes from lightness steps only.
    bevelShade = Color.Transparent,
)
