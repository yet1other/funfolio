package ge.yet.game.backgammon.ui.board

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import ge.yet.game.uikit.theme.AnthropicNearBlack
import ge.yet.game.uikit.theme.DarkSurface
import ge.yet.game.uikit.theme.Ivory
import ge.yet.game.uikit.theme.LocalFunfolioColors
import ge.yet.game.uikit.theme.OliveGray
import ge.yet.game.uikit.theme.RingDeep
import ge.yet.game.uikit.theme.RingWarm
import ge.yet.game.uikit.theme.TerracottaBrand
import ge.yet.game.uikit.theme.WarmSand

/*
 * The brief's token table ("Visual language and tokens"). Every colour is an
 * existing Pressed Paper token, an alpha of one, or a named mix of two in sRGB.
 * A mix is stored as its rounded hex (Compose's own lerp mixes in Oklab and
 * would drift); BackgammonColorsTest checks each hex against its recipe.
 */

/** Dark150 (#1E1E1C): 36% DarkSurface into NearBlack. The dark field, trays and popup plates. */
internal val BgDark150: Color = Color(0xFF1E1E1C)

/** Dark400 (#3A3A38): the dark point B, the dark bar and the dark idle tab. */
internal val BgDark400: Color = Color(0xFF3A3A38)

/** Light point B and the bar: 45% StoneGray into WarmSand (#BCBBB2). */
internal val BgPointBLight: Color = Color(0xFFBCBBB2)

/** The last-move tint: 22% Terracotta into a light surface, 30% into a dark one. */
internal const val LastMoveTintLight = 0.22f
internal const val LastMoveTintDark = 0.30f

/** Light tints: Field #EFD8CE, point A #E1C9BA, point B #BFA899. */
internal val FieldTintLight: Color = Color(0xFFEFD8CE)
internal val PointATintLight: Color = Color(0xFFE1C9BA)
internal val PointBTintLight: Color = Color(0xFFBFA899)

/** Dark tints: Field #513327, point A #5E4034, point B #65473B. */
internal val FieldTintDark: Color = Color(0xFF513327)
internal val PointATintDark: Color = Color(0xFF5E4034)
internal val PointBTintDark: Color = Color(0xFF65473B)

/** Black's checker in dark mode: 60% WarmSilver into StoneGray (#A09E96). */
internal val BgBlackDark: Color = Color(0xFFA09E96)

/** Marks (rings, ticks, hint, active tab) in light mode: 40% NearBlack into Terracotta (#81442F). */
internal val MarkInkLight: Color = Color(0xFF81442F)

/** Marks in dark mode: 40% Ivory into Terracotta (#DDA08A); 3.76:1 even on a tinted Dark400 point. */
internal val BgMarkDark: Color = Color(0xFFDDA08A)

/** The dark active tab and selected chip, as the canvas: 15% Ivory into Terracotta (#D07A5D). */
internal val TabActiveDark: Color = Color(0xFFD07A5D)

/** Refused (illegal) ring and "No legal move" text, light: 30% NearBlack into Crimson (#852A29). */
internal val RefusedLight: Color = Color(0xFF852A29)

/** Refused, dark: 30% Ivory into Crimson (#CA6E6D). */
internal val RefusedDark: Color = Color(0xFFCA6E6D)

/** The folded half of a point: BevelShade (NearBlack 18%) in light, edgeLight (Ivory 6%) in dark. */
internal val ShadeLight: Color = AnthropicNearBlack.copy(alpha = 0.18f)
internal val ShadeDark: Color = Ivory.copy(alpha = 0.06f)

/** The 1 dp crease line and centre spine: NearBlack 30% in light, Ivory 12% in dark (canvas). */
internal val CreaseLight: Color = AnthropicNearBlack.copy(alpha = 0.30f)
internal val CreaseDark: Color = Ivory.copy(alpha = 0.12f)

/** The White checker's `Dot` mark: NearBlack at 60% (45% gives only 2.96:1). */
internal val WhiteDotMark: Color = AnthropicNearBlack.copy(alpha = 0.60f)

/** The light Black checker's `Ring` mark: Ivory at 55%. */
internal val BlackRingMarkLight: Color = Ivory.copy(alpha = 0.55f)

/** Every colour the table draws, resolved once per theme. */
@Immutable
internal data class BackgammonColors(
    val isDark: Boolean,
    val field: Color,
    val pointA: Color,
    val pointB: Color,
    val fieldTint: Color,
    val pointATint: Color,
    val pointBTint: Color,
    val shade: Color,
    val crease: Color,
    val trayBorder: Color,
    val whiteFill: Color,
    val whiteOutline: Color,
    val whiteOutlineDp: Float,
    val whiteMark: Color,
    val blackFill: Color,
    val blackMark: Color,
    /** Count ink on a White checker and on a Black one. */
    val whiteCountInk: Color,
    val blackCountInk: Color,
    val mark: Color,
    val refused: Color,
    val die: Color,
    val dieUsed: Color,
    val dieOutline: Color?,
    val pip: Color,
    /** Turn tabs: the side to move, and the other side. */
    val tabActive: Color,
    val tabActiveInk: Color,
    val tabIdle: Color,
    val tabIdleInk: Color,
    /** The S popup pill and the L/XL popup plate. */
    val popupPill: Color,
    val popupPlate: Color,
    val popupAccent: Color,
)

internal val LightBackgammonColors = BackgammonColors(
    isDark = false,
    field = Ivory,
    pointA = WarmSand,
    pointB = BgPointBLight,
    fieldTint = FieldTintLight,
    pointATint = PointATintLight,
    pointBTint = PointBTintLight,
    shade = ShadeLight,
    crease = CreaseLight,
    trayBorder = RingDeep,
    whiteFill = Ivory,
    whiteOutline = AnthropicNearBlack,
    whiteOutlineDp = 2f,
    whiteMark = WhiteDotMark,
    blackFill = AnthropicNearBlack,
    blackMark = BlackRingMarkLight,
    whiteCountInk = AnthropicNearBlack,
    blackCountInk = Ivory,
    mark = MarkInkLight,
    refused = RefusedLight,
    die = Ivory,
    dieUsed = RingWarm,
    dieOutline = OliveGray,
    pip = AnthropicNearBlack,
    tabActive = MarkInkLight,
    tabActiveInk = Ivory,
    tabIdle = WarmSand,
    tabIdleInk = AnthropicNearBlack,
    popupPill = WarmSand,
    popupPlate = Ivory,
    popupAccent = TerracottaBrand,
)

internal val DarkBackgammonColors = BackgammonColors(
    isDark = true,
    field = BgDark150,
    pointA = DarkSurface,
    pointB = BgDark400,
    fieldTint = FieldTintDark,
    pointATint = PointATintDark,
    pointBTint = PointBTintDark,
    shade = ShadeDark,
    crease = CreaseDark,
    trayBorder = DarkSurface,
    whiteFill = Ivory,
    whiteOutline = AnthropicNearBlack,
    whiteOutlineDp = 1.5f,
    whiteMark = WhiteDotMark,
    blackFill = BgBlackDark,
    blackMark = AnthropicNearBlack,
    whiteCountInk = AnthropicNearBlack,
    blackCountInk = AnthropicNearBlack,
    mark = BgMarkDark,
    refused = RefusedDark,
    die = Ivory,
    dieUsed = RingWarm,
    dieOutline = null,
    pip = AnthropicNearBlack,
    tabActive = TabActiveDark,
    tabActiveInk = AnthropicNearBlack,
    tabIdle = BgDark400,
    tabIdleInk = Ivory,
    popupPill = BgDark400,
    popupPlate = BgDark150,
    popupAccent = TerracottaBrand,
)

@Composable
internal fun rememberBackgammonColors(): BackgammonColors =
    if (LocalFunfolioColors.current.isDark) DarkBackgammonColors else LightBackgammonColors
