package ge.yet.game.solitaire.domain.model

/** The four suits in foundation-slot order. Hearts and Diamonds are red. */
internal enum class Suit(val isRed: Boolean) {
    SPADES(false),
    HEARTS(true),
    DIAMONDS(true),
    CLUBS(false),
}

/** A playing card; [rank] is 1 (Ace) to 13 (King). */
internal data class Card(val suit: Suit, val rank: Int) {
    init {
        require(rank in ACE..KING) { "rank $rank" }
    }

    val isRed: Boolean get() = suit.isRed

    /** 0..51: suit-major, then rank. */
    val code: Int get() = suit.ordinal * KING + rank - 1

    /** True when this card may go on [other] in the tableau: one rank lower, opposite colour. */
    fun buildsOn(other: Card): Boolean = rank + 1 == other.rank && isRed != other.isRed

    override fun toString(): String = "${RANK_NAMES[rank]}${"SHDC"[suit.ordinal]}"

    companion object {
        const val ACE = 1
        const val KING = 13
        const val DECK_SIZE = 52

        private val RANK_NAMES = arrayOf("", "A", "2", "3", "4", "5", "6", "7", "8", "9", "T", "J", "Q", "K")

        /** The 52 cards in [code] order. */
        val DECK: List<Card> = Suit.entries.flatMap { suit -> (ACE..KING).map { Card(suit, it) } }

        fun fromCode(code: Int): Card {
            require(code in 0 until DECK_SIZE) { "card $code" }
            return DECK[code]
        }
    }
}
