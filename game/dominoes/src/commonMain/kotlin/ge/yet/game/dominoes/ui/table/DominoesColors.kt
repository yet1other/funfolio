package ge.yet.game.dominoes.ui.table

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import ge.yet.game.uikit.theme.AnthropicNearBlack
import ge.yet.game.uikit.theme.DarkSurface
import ge.yet.game.uikit.theme.DarkWarm
import ge.yet.game.uikit.theme.EdgeLight
import ge.yet.game.uikit.theme.Ivory
import ge.yet.game.uikit.theme.LocalFunfolioColors
import ge.yet.game.uikit.theme.OliveGray
import ge.yet.game.uikit.theme.Parchment
import ge.yet.game.uikit.theme.StoneGray
import ge.yet.game.uikit.theme.TerracottaBrand
import ge.yet.game.uikit.theme.WarmSand
import ge.yet.game.uikit.theme.WarmSilver

/*
 * The brief's token table ("Visual language and tokens"). Every colour is a
 * Pressed Paper token, an alpha of one, or a named mix of two in sRGB. A mix
 * is stored as its rounded hex (Compose's own lerp mixes in Oklab and would
 * drift); DominoesColorsTest checks each hex against its recipe.
 */

/** Dark150 (#1E1E1C): 36% DarkSurface into NearBlack. The dark mat and the dark popup plate. */
internal val DominoesDark150: Color = Color(0xFF1E1E1C)

/** Dark400 (#3A3A38): the dark S popup pill. */
internal val DominoesDark400: Color = Color(0xFF3A3A38)

/** The dark idle chip and button (#252523), as the canvas `btn`. */
internal val DominoesDark200: Color = Color(0xFF252523)

/** The last-tile tint: 22% Terracotta into the face in light, 30% in dark. */
internal const val TileLastAmountLight = 0.22f
internal const val TileLastAmountDark = 0.30f

/** The newest table tile in light mode: 22% Terracotta into Ivory (#EFD8CE). */
internal val TileLast: Color = Color(0xFFEFD8CE)

/** The newest table tile in dark mode: 30% Terracotta into Ivory (#EBCCBF). */
internal val TileLastDark: Color = Color(0xFFEBCCBF)

/** Marks (targets, end dots, ticks, the acting seat) in light mode: 40% NearBlack into Terracotta (#81442F). */
internal val MarkInkLight: Color = Color(0xFF81442F)

/** Marks in dark mode: 15% Ivory into Terracotta (#D07A5D). They sit on the mat, never on tinted tiles. */
internal val MarkInkDark: Color = Color(0xFFD07A5D)

/** Refused, light: 30% NearBlack into Crimson (#852A29). */
internal val RefusedLight: Color = Color(0xFF852A29)

/** Refused, dark: 30% Ivory into Crimson (#CA6E6D). */
internal val RefusedDark: Color = Color(0xFFCA6E6D)

/** The 1 dp divider between the halves: DarkWarm at 70%. */
internal val TileDivider: Color = DarkWarm.copy(alpha = 0.70f)

/** Every colour the table draws, resolved once per theme. */
@Immutable
internal data class DominoesColors(
    val isDark: Boolean,
    val page: Color,
    val mat: Color,
    /** The dark mat's 1 dp `edgeLight` top edge; null in light mode. */
    val matEdge: Color?,
    val face: Color,
    /** The 1.5 dp tile outline; null in dark mode (bevel highlight only). */
    val faceOutline: Color?,
    val pip: Color,
    val divider: Color,
    val lastTint: Color,
    /** Face-down tiles (seats, boneyard) and their `Slash` mark. */
    val faceDown: Color,
    val faceDownMark: Color,
    val mark: Color,
    val refused: Color,
    val plate: Color,
    /** The light plate's 1 dp OliveGray outline; null in dark mode. */
    val plateOutline: Color?,
    /** The dark plate's `edgeLight` top edge; null in light mode. */
    val plateEdge: Color?,
    val plateText: Color,
    val secondaryText: Color,
    /** Rail ticks, numerals and baseline. */
    val railInk: Color,
    /** Rail marker discs: the page colour with an ink outline and mark. */
    val markerFill: Color,
    val markerInk: Color,
    val button: Color,
    val chipSelected: Color,
    val chipSelectedInk: Color,
    val popupPill: Color,
    val popupPlate: Color,
    val popupAccent: Color,
)

internal val LightDominoesColors = DominoesColors(
    isDark = false,
    page = Parchment,
    mat = WarmSand,
    matEdge = null,
    face = Ivory,
    faceOutline = DarkWarm,
    pip = AnthropicNearBlack,
    divider = TileDivider,
    lastTint = TileLast,
    faceDown = OliveGray,
    faceDownMark = Ivory,
    mark = MarkInkLight,
    refused = RefusedLight,
    plate = Ivory,
    plateOutline = OliveGray,
    plateEdge = null,
    plateText = AnthropicNearBlack,
    secondaryText = OliveGray,
    railInk = OliveGray,
    markerFill = Parchment,
    markerInk = AnthropicNearBlack,
    button = WarmSand,
    chipSelected = MarkInkLight,
    chipSelectedInk = Ivory,
    popupPill = WarmSand,
    popupPlate = Ivory,
    popupAccent = TerracottaBrand,
)

internal val DarkDominoesColors = DominoesColors(
    isDark = true,
    page = Color.Black,
    mat = DominoesDark150,
    matEdge = EdgeLight,
    face = Ivory,
    faceOutline = null,
    pip = AnthropicNearBlack,
    divider = TileDivider,
    lastTint = TileLastDark,
    faceDown = StoneGray,
    faceDownMark = AnthropicNearBlack,
    mark = MarkInkDark,
    refused = RefusedDark,
    plate = DarkSurface,
    plateOutline = null,
    plateEdge = EdgeLight,
    plateText = Ivory,
    secondaryText = WarmSilver,
    railInk = WarmSilver,
    markerFill = Color.Black,
    markerInk = Ivory,
    button = DominoesDark200,
    chipSelected = MarkInkDark,
    chipSelectedInk = AnthropicNearBlack,
    popupPill = DominoesDark400,
    popupPlate = DominoesDark150,
    popupAccent = TerracottaBrand,
)

@Composable
internal fun rememberDominoesColors(): DominoesColors =
    if (LocalFunfolioColors.current.isDark) DarkDominoesColors else LightDominoesColors
