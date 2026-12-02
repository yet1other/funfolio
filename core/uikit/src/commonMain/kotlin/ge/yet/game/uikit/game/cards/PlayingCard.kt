package ge.yet.game.uikit.game.cards

import androidx.compose.runtime.Immutable

/** The four suits of the shared card. Hearts and Diamonds are red. */
enum class Suit(val isRed: Boolean) {
    Spades(isRed = false),
    Hearts(isRed = true),
    Diamonds(isRed = true),
    Clubs(isRed = false),
}

/** The thirteen ranks, Ace low, with the index [label] the card prints. */
enum class Rank(val label: String) {
    Ace("A"),
    Two("2"),
    Three("3"),
    Four("4"),
    Five("5"),
    Six("6"),
    Seven("7"),
    Eight("8"),
    Nine("9"),
    Ten("10"),
    Jack("J"),
    Queen("Q"),
    King("K"),
    ;

    /** 1 for the Ace up to 13 for the King. */
    val value: Int get() = ordinal + 1

    /** True for the Jack, the Queen and the King. */
    val isCourt: Boolean get() = this >= Jack
}

/** One face-up card. */
@Immutable
data class CardFace(val rank: Rank, val suit: Suit)
