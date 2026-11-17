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

/**
 * Marks on light-mode cells: Terracotta deepened with 40% NearBlack (#81442F),
 * because brand Terracotta is only 2.0:1 on the light-mode dark cell.
 */
internal val MarkInkLight: Color = lerp(TerracottaBrand, AnthropicNearBlack, 0.4f)

/** Marks on dark-mode cells: Terracotta lifted 15% toward Ivory (#D07A5D), 3:1 even on a last-move cell. */
internal val MarkInkDark: Color = lerp(TerracottaBrand, Ivory, 0.15f)

/** Black's fill in dark mode: StoneGray lifted 30% toward WarmSilver (#93928A), 3:1 even on a last-move cell. */
internal val BlackFillDark: Color = lerp(StoneGray, WarmSilver, 0.3f)

/** Check in dark mode: Crimson lifted 30% toward Ivory (#CA6E6D); plain Crimson is 2.2:1 on DarkSurface. */
internal val CheckDark: Color = lerp(ErrorCrimson, Ivory, 0.3f)

/** The last-move cell tint: Terracotta mixed into the cell, 22% on light squares and 30% on dark squares. */
internal const val LAST_MOVE_TINT_LIGHT_SQUARE = 0.22f
internal const val LAST_MOVE_TINT_DARK_SQUARE = 0.30f

internal fun lastMoveTint(cell: Color, darkSquare: Boolean): Color =
    lerp(cell, TerracottaBrand, if (darkSquare) LAST_MOVE_TINT_DARK_SQUARE else LAST_MOVE_TINT_LIGHT_SQUARE)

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
    /** The last move's from and to cells, light and dark squares. */
    val lastMoveLightCell: Color,
    val lastMoveDarkCell: Color,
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
    selection = MarkInkLight,
    dot = AnthropicNearBlack.copy(alpha = 0.6f),
    capture = AnthropicNearBlack.copy(alpha = 0.6f),
    check = ErrorCrimson,
    whiteStraightedge = TerracottaBrand.copy(alpha = 0.85f),
    blackStraightedge = StoneGray,
    stateOverlay = AnthropicNearBlack.copy(alpha = 0.08f),
    lastMoveLightCell = lastMoveTint(BoardLightCell, darkSquare = false),
    lastMoveDarkCell = lastMoveTint(BoardDarkCell, darkSquare = true),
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
    blackFill = BlackFillDark,
    blackInner = AnthropicNearBlack,
    selection = MarkInkDark,
    dot = Ivory.copy(alpha = 0.5f),
    capture = Ivory.copy(alpha = 0.5f),
    check = CheckDark,
    whiteStraightedge = TerracottaBrand.copy(alpha = 0.85f),
    blackStraightedge = WarmSilver,
    stateOverlay = Ivory.copy(alpha = 0.08f),
    lastMoveLightCell = lastMoveTint(BoardLightCellDark, darkSquare = false),
    lastMoveDarkCell = lastMoveTint(BoardDarkCellDark, darkSquare = true),
    // No shadows on true black: depth comes from lightness steps only.
    bevelShade = Color.Transparent,
)
