package ge.yet.game.uikit.game.cards

import androidx.compose.ui.graphics.Color
import ge.yet.game.uikit.theme.AnthropicNearBlack
import ge.yet.game.uikit.theme.ErrorCrimson
import ge.yet.game.uikit.theme.Ivory
import ge.yet.game.uikit.theme.OliveGray
import ge.yet.game.uikit.theme.TerracottaBrand
import ge.yet.game.uikit.theme.WarmSilver

/**
 * Every colour the shared card draws (brief, "Visual language and tokens").
 * Each one is a Pressed Paper token, an alpha of one, or a named mix of two
 * in sRGB. A mix is stored as its rounded hex, because Compose's `lerp` mixes
 * in Oklab and would drift; `CardFaceColorsTest` checks each hex against its
 * recipe. The card is Ivory paper in both themes.
 */
object CardFaceColors {
    /** The card body, front and back: Ivory #FAF9F5. */
    val Face: Color = Ivory

    /** The last-moved tint: 20% Terracotta into Ivory, #F0DBD1. */
    val CardLast: Color = Color(0xFFF0DBD1)

    /** Amount of Terracotta in [CardLast]. At 22% Crimson text drops below 4.5:1. */
    const val CardLastAmount: Float = 0.20f

    /** Hearts, and Diamonds in the two-colour deck: Crimson #B53333. */
    val Crimson: Color = ErrorCrimson

    /** Spades, and Clubs in the two-colour deck: NearBlack #141413. */
    val NearBlack: Color = AnthropicNearBlack

    /** Four-colour Diamonds: 45% NearBlack into FocusBlue, #285D8A. */
    val SuitBlue4: Color = Color(0xFF285D8A)

    /** Four-colour Clubs: 30% NearBlack into Olive (piece 2, #6E7C5E), #535D48. */
    val SuitGreen4: Color = Color(0xFF535D48)

    /** Court accent: 35% NearBlack into Ochre (piece 4, #D8A051), #936F3B. Only inside court figures. */
    val CourtOchre: Color = Color(0xFF936F3B)

    /** Court accent: 25% NearBlack into FocusBlue, #2F77B6. Only inside court figures. */
    val CourtBlue: Color = Color(0xFF2F77B6)

    /** The 1 dp card outline in both themes: it parts overlapping cards, which are Ivory on any mat. */
    val Outline: Color = OliveGray

    /** The light-theme 1 dp bottom edge: NearBlack 12%. There is no edge on true black. */
    val DepthEdge: Color = AnthropicNearBlack.copy(alpha = 0.12f)

    /** The back's field: Terracotta #C96442. */
    val BackField: Color = TerracottaBrand

    /** The back's inner rule, medallion outline and core: Ivory. */
    val BackRule: Color = Ivory

    /** The back's crease lattice: Ivory 22%. */
    val BackLattice: Color = Ivory.copy(alpha = 0.22f)

    /** The empty slot's outline and suit on the light mat: OliveGray. */
    val SlotLight: Color = OliveGray

    /** The empty slot's outline and suit on the dark mat: WarmSilver. */
    val SlotDark: Color = WarmSilver

    /** The ink of [suit]: Crimson and NearBlack, or the four-colour Blue and Green for Diamonds and Clubs. */
    fun suitInk(suit: Suit, fourColour: Boolean): Color = when (suit) {
        Suit.Spades -> NearBlack
        Suit.Hearts -> Crimson
        Suit.Diamonds -> if (fourColour) SuitBlue4 else Crimson
        Suit.Clubs -> if (fourColour) SuitGreen4 else NearBlack
    }

    /** The card face fill: [CardLast] for the last-moved card(s), otherwise [Face]. */
    fun face(lastMoved: Boolean): Color = if (lastMoved) CardLast else Face

    /** The empty slot's ink for the mat theme. */
    fun slot(dark: Boolean): Color = if (dark) SlotDark else SlotLight
}
