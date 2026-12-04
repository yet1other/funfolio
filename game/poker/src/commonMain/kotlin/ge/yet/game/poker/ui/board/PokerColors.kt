package ge.yet.game.poker.ui.board

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import ge.yet.game.uikit.theme.AnthropicNearBlack
import ge.yet.game.uikit.theme.BorderCream
import ge.yet.game.uikit.theme.DarkSurface
import ge.yet.game.uikit.theme.EdgeLight
import ge.yet.game.uikit.theme.Ivory
import ge.yet.game.uikit.theme.LocalFunfolioColors
import ge.yet.game.uikit.theme.OliveGray
import ge.yet.game.uikit.theme.Parchment
import ge.yet.game.uikit.theme.RingWarm
import ge.yet.game.uikit.theme.TerracottaBrand
import ge.yet.game.uikit.theme.WarmSand
import ge.yet.game.uikit.theme.WarmSilver

/*
 * The brief's token table ("Visual language and tokens"). Every colour is a Pressed Paper
 * token, an alpha of one, or a named mix of two in sRGB. A mix is stored as its rounded hex
 * (Compose's own lerp mixes in Oklab and would drift); PokerColorsTest checks each hex against
 * its recipe. The cards are the shared `:core:uikit` face and bring their own colours.
 */

/** Dark150 (#1E1E1C): 36% DarkSurface into NearBlack. The dark mat, the dark sheet and the dark popup plate. */
internal val PokerDark150: Color = Color(0xFF1E1E1C)

/** Dark400 (#3A3A38): the dark status pill, ledger rules and slider track. */
internal val PokerDark400: Color = Color(0xFF3A3A38)

/** The dark idle button and chip (#252523), as the canvas `btn`. */
internal val PokerDark200: Color = Color(0xFF252523)

/** The last action's pill in light mode: 22% Terracotta into WarmSand (#E1C9BA). */
internal val PillTintLight: Color = Color(0xFFE1C9BA)
internal const val PillTintAmountLight = 0.22f

/** The last action's pill in dark mode: 30% Terracotta into Dark400 (#65473B). */
internal val PillTintDark: Color = Color(0xFF65473B)
internal const val PillTintAmountDark = 0.30f

/** Marks (to act, the winning underline, the thinking bar) in light mode: 40% NearBlack into Terracotta (#81442F). */
internal val MarkInkLight: Color = Color(0xFF81442F)

/** Marks in dark mode, and the dark slider: 15% Ivory into Terracotta (#D07A5D). */
internal val MarkInkDark: Color = Color(0xFFD07A5D)

/** Refused (an invalid raise), light: 30% NearBlack into Crimson (#852A29). */
internal val RefusedLight: Color = Color(0xFF852A29)

/** Refused, dark: 30% Ivory into Crimson (#CA6E6D). */
internal val RefusedDark: Color = Color(0xFFCA6E6D)

/** Every colour the table draws, resolved once per theme. */
@Immutable
internal data class PokerColors(
    val isDark: Boolean,
    val page: Color,
    val mat: Color,
    /** The dark mat's 1 dp `edgeLight` top edge; null in light mode. */
    val matEdge: Color?,
    val plate: Color,
    /** The light plate's 1 dp OliveGray outline; null in dark mode. */
    val plateOutline: Color?,
    /** The dark plate's `edgeLight` top edge; null in light mode. */
    val plateEdge: Color?,
    val text: Color,
    val secondaryText: Color,
    val ledger: Color,
    /** The light ledger's 1 dp outline; null in dark mode. */
    val ledgerOutline: Color?,
    val ledgerRule: Color,
    val pill: Color,
    val pillTint: Color,
    val mark: Color,
    val refused: Color,
    val dealerDisc: Color,
    val dealerInk: Color,
    val button: Color,
    val chipSelected: Color,
    val chipSelectedInk: Color,
    /** The raise panel (sheet colour) and its light outline. */
    val panel: Color,
    val panelOutline: Color?,
    val track: Color,
    val thumb: Color,
    val thumbRing: Color,
    val popupPill: Color,
    val popupPlate: Color,
    val popupAccent: Color,
)

internal val LightPokerColors = PokerColors(
    isDark = false,
    page = Parchment,
    mat = WarmSand,
    matEdge = null,
    plate = Ivory,
    plateOutline = OliveGray,
    plateEdge = null,
    text = AnthropicNearBlack,
    secondaryText = OliveGray,
    ledger = Ivory,
    ledgerOutline = RingWarm,
    ledgerRule = RingWarm,
    pill = WarmSand,
    pillTint = PillTintLight,
    mark = MarkInkLight,
    refused = RefusedLight,
    dealerDisc = Ivory,
    dealerInk = AnthropicNearBlack,
    button = WarmSand,
    chipSelected = MarkInkLight,
    chipSelectedInk = Ivory,
    panel = Ivory,
    panelOutline = BorderCream,
    track = RingWarm,
    thumb = TerracottaBrand,
    thumbRing = Ivory,
    popupPill = WarmSand,
    popupPlate = Ivory,
    popupAccent = TerracottaBrand,
)

internal val DarkPokerColors = PokerColors(
    isDark = true,
    page = Color.Black,
    mat = PokerDark150,
    matEdge = EdgeLight,
    plate = DarkSurface,
    plateOutline = null,
    plateEdge = EdgeLight,
    text = Ivory,
    secondaryText = WarmSilver,
    ledger = DarkSurface,
    ledgerOutline = null,
    ledgerRule = PokerDark400,
    pill = PokerDark400,
    pillTint = PillTintDark,
    mark = MarkInkDark,
    refused = RefusedDark,
    dealerDisc = Ivory,
    dealerInk = AnthropicNearBlack,
    button = PokerDark200,
    chipSelected = MarkInkDark,
    chipSelectedInk = AnthropicNearBlack,
    panel = PokerDark150,
    panelOutline = null,
    track = PokerDark400,
    thumb = MarkInkDark,
    thumbRing = Ivory,
    popupPill = PokerDark400,
    popupPlate = PokerDark150,
    popupAccent = TerracottaBrand,
)

@Composable
internal fun rememberPokerColors(): PokerColors =
    if (LocalFunfolioColors.current.isDark) DarkPokerColors else LightPokerColors
