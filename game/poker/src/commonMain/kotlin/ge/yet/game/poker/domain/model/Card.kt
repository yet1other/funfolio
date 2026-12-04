package ge.yet.game.poker.domain.model

/** The four suits, in the order of [Card.code]. Hearts and Diamonds are red. */
internal enum class Suit(val letter: Char, val isRed: Boolean) {
    SPADES('s', false),
    HEARTS('h', true),
    DIAMONDS('d', true),
    CLUBS('c', false),
}

/**
 * A playing card. [rank] is 2 to 14 (Jack 11, Queen 12, King 13, Ace 14): poker ranks the Ace
 * high, and also low in the wheel straight A-2-3-4-5. The UI maps it to the shared card face
 * (`ge.yet.game.uikit.game.cards.CardFace`).
 */
internal class Card private constructor(val rank: Int, val suit: Suit) {
    /** 0..51: suit-major, then rank (2 is 0, Ace is 12). */
    val code: Int = suit.ordinal * RANKS + rank - TWO

    override fun equals(other: Any?): Boolean = other is Card && other.code == code
    override fun hashCode(): Int = code

    /** "As", "Td", "7c". */
    override fun toString(): String = "${RANK_LETTERS[rank - TWO]}${suit.letter}"

    companion object {
        const val TWO: Int = 2
        const val JACK: Int = 11
        const val QUEEN: Int = 12
        const val KING: Int = 13
        const val ACE: Int = 14
        const val RANKS: Int = 13
        const val DECK_SIZE: Int = 52

        private const val RANK_LETTERS = "23456789TJQKA"

        /** The 52 cards in [code] order. Every card is one of these instances. */
        val DECK: List<Card> = Suit.entries.flatMap { suit -> (TWO..ACE).map { Card(it, suit) } }

        fun of(rank: Int, suit: Suit): Card {
            require(rank in TWO..ACE) { "rank $rank" }
            return DECK[suit.ordinal * RANKS + rank - TWO]
        }

        fun fromCode(code: Int): Card {
            require(code in 0 until DECK_SIZE) { "card $code" }
            return DECK[code]
        }

        /** The rank of a [code]. */
        fun rankOf(code: Int): Int = code % RANKS + TWO

        /** The suit index (0..3) of a [code]. */
        fun suitOf(code: Int): Int = code / RANKS

        /** "As" → Ace of spades; "Td" → ten of diamonds. */
        fun parse(text: String): Card {
            require(text.length == 2) { "card '$text'" }
            val rank = RANK_LETTERS.indexOf(text[0].uppercaseChar())
            val suit = Suit.entries.firstOrNull { it.letter == text[1].lowercaseChar() }
            require(rank >= 0 && suit != null) { "card '$text'" }
            return of(rank + TWO, suit)
        }

        /** "As Kd 7c" → three cards. */
        fun parseList(text: String): List<Card> = text.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.map(::parse)
    }
}
