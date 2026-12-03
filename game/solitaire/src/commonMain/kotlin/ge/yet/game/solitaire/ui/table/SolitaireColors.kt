package ge.yet.game.solitaire.ui.table

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import ge.yet.game.uikit.theme.AnthropicNearBlack
import ge.yet.game.uikit.theme.EdgeLight
import ge.yet.game.uikit.theme.Ivory
import ge.yet.game.uikit.theme.LocalFunfolioColors
import ge.yet.game.uikit.theme.OliveGray
import ge.yet.game.uikit.theme.Parchment
import ge.yet.game.uikit.theme.TerracottaBrand
import ge.yet.game.uikit.theme.WarmSand
import ge.yet.game.uikit.theme.WarmSilver

/*
 * The brief's table tokens ("Visual language and tokens"). Every colour is a Pressed Paper token
 * or a named mix of two in sRGB, stored as its rounded hex (Compose's lerp mixes in Oklab and
 * would drift); SolitaireColorsTest checks each hex against its recipe. The cards have their own
 * colours in the shared CardFaceColors.
 */

/** Dark150: 36% DarkSurface into NearBlack. The dark mat and the dark popup plate. */
internal val SolitaireDark150: Color = Color(0xFF1E1E1C)

/** Dark400: the dark S popup pill, as the canvas `pill`. */
internal val SolitaireDark400: Color = Color(0xFF3A3A38)

/** The dark idle choice tile, as the canvas `btn`. */
internal val SolitaireDark200: Color = Color(0xFF252523)

/** Marks (targets, ticks, the hint) in light mode: 40% NearBlack into Terracotta. */
internal val MarkInkLight: Color = Color(0xFF81442F)

/** Marks in dark mode: 15% Ivory into Terracotta. */
internal val MarkInkDark: Color = Color(0xFFD07A5D)

/** Refused, light: 30% NearBlack into Crimson. */
internal val RefusedLight: Color = Color(0xFF852A29)

/** Refused, dark: 30% Ivory into Crimson. */
internal val RefusedDark: Color = Color(0xFFCA6E6D)

/** Every colour the table draws around its cards, resolved once per theme. */
@Immutable
internal data class SolitaireColors(
    val isDark: Boolean,
    val page: Color,
    val mat: Color,
    /** The dark mat's 1 dp `edgeLight` top edge; null in light mode. */
    val matEdge: Color?,
    /** The recycle sign on the empty stock; the slots themselves are the shared `drawCardSlot`. */
    val slot: Color,
    val mark: Color,
    val refused: Color,
    val text: Color,
    val secondaryText: Color,
    val chip: Color,
    val chipSelected: Color,
    val chipSelectedInk: Color,
    val popupPill: Color,
    val popupPlate: Color,
    val popupAccent: Color,
)

internal val LightSolitaireColors = SolitaireColors(
    isDark = false,
    page = Parchment,
    mat = WarmSand,
    matEdge = null,
    slot = OliveGray,
    mark = MarkInkLight,
    refused = RefusedLight,
    text = AnthropicNearBlack,
    secondaryText = OliveGray,
    chip = WarmSand,
    chipSelected = MarkInkLight,
    chipSelectedInk = Ivory,
    popupPill = WarmSand,
    popupPlate = Ivory,
    popupAccent = TerracottaBrand,
)

internal val DarkSolitaireColors = SolitaireColors(
    isDark = true,
    page = Color.Black,
    mat = SolitaireDark150,
    matEdge = EdgeLight,
    slot = WarmSilver,
    mark = MarkInkDark,
    refused = RefusedDark,
    text = Ivory,
    secondaryText = WarmSilver,
    chip = SolitaireDark200,
    chipSelected = MarkInkDark,
    chipSelectedInk = AnthropicNearBlack,
    popupPill = SolitaireDark400,
    popupPlate = SolitaireDark150,
    popupAccent = TerracottaBrand,
)

@Composable
internal fun rememberSolitaireColors(): SolitaireColors =
    if (LocalFunfolioColors.current.isDark) DarkSolitaireColors else LightSolitaireColors
