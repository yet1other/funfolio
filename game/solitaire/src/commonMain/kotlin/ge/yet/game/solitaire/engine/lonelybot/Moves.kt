// Ported from https://github.com/vuonghy2442/lonelybot at commit 41023bcd7cd9ea90bfbe9540d0220289b564e3fb,
// file src/moves.rs.
// Licensed under the MIT License; see LICENSE and NOTICE in this directory.
// Modified: translated from Rust to common Kotlin, package renamed, declarations made internal;
// Move is a value class (kind * 64 + card), and the ControlFlow callbacks return true to break.

package ge.yet.game.solitaire.engine.lonelybot

import kotlin.jvm.JvmField
import kotlin.jvm.JvmInline

/** `enum Move { DeckStack(Card), PileStack(Card), DeckPile(Card), StackPile(Card), Reveal(Card) }`. */
@JvmInline
internal value class Move(val value: Int) {
    val kind: Int get() = value ushr 6
    val card: Card get() = Card(value and 63)

    override fun toString(): String = when (kind) {
        DECK_STACK -> "DS $card"
        PILE_STACK -> "PS $card"
        DECK_PILE -> "DP $card"
        STACK_PILE -> "SP $card"
        REVEAL -> "R $card"
        else -> "None"
    }

    companion object {
        const val DECK_STACK = 0
        const val PILE_STACK = 1
        const val DECK_PILE = 2
        const val STACK_PILE = 3
        const val REVEAL = 4

        /** The `None` of an `Option<Move>`. */
        val NONE: Move = Move(-1)

        fun of(kind: Int, card: Card): Move = Move((kind shl 6) or card.value)
        fun deckStack(card: Card) = of(DECK_STACK, card)
        fun pileStack(card: Card) = of(PILE_STACK, card)
        fun deckPile(card: Card) = of(DECK_PILE, card)
        fun stackPile(card: Card) = of(STACK_PILE, card)
        fun reveal(card: Card) = of(REVEAL, card)
    }
}

internal class MoveMask(
    @JvmField var pileStack: Long = 0,
    @JvmField var deckStack: Long = 0,
    @JvmField var stackPile: Long = 0,
    @JvmField var deckPile: Long = 0,
    @JvmField var reveal: Long = 0,
) {
    fun len(): Int = pileStack.countOneBits() + deckStack.countOneBits() + stackPile.countOneBits() +
        deckPile.countOneBits() + reveal.countOneBits()

    fun isEmpty(): Boolean = pileStack == 0L && deckStack == 0L && stackPile == 0L && deckPile == 0L && reveal == 0L

    fun filter(remove: MoveMask): MoveMask = MoveMask(
        pileStack and remove.pileStack.inv(),
        deckStack and remove.deckStack.inv(),
        stackPile and remove.stackPile.inv(),
        deckPile and remove.deckPile.inv(),
        reveal and remove.reveal.inv(),
    )

    fun combine(other: MoveMask): MoveMask = MoveMask(
        pileStack or other.pileStack,
        deckStack or other.deckStack,
        stackPile or other.stackPile,
        deckPile or other.deckPile,
        reveal or other.reveal,
    )

    /**
     * Calls [func] for each move in upstream order (reveal, pile_stack, deck_pile, deck_stack,
     * stack_pile); [func] returns true to break. Returns true when it broke.
     */
    inline fun iterMoves(func: (Move) -> Boolean): Boolean {
        // the only case a card can be in two different moves
        // deck_to_stack/deck_to_pile (maximum duplicate N_SUITS cards)
        // reveal/pile_stack (maximum duplicate N_SUITS cards)
        // these two cases can't happen simultaneously (only max N_SUIT card can be move to a stack)
        // => Maximum moves <= N_CARDS + N_SUIT
        if (iterMask(reveal, Move.REVEAL, func)) return true
        if (iterMask(pileStack, Move.PILE_STACK, func)) return true
        if (iterMask(deckPile, Move.DECK_PILE, func)) return true
        if (iterMask(deckStack, Move.DECK_STACK, func)) return true
        return iterMask(stackPile, Move.STACK_PILE, func)
        // <= N_PILES * 2 + 2 + N_SUITS * 2 = 14 + 8 + 2 = 24 moves
    }

    fun toList(): List<Move> {
        val moves = ArrayList<Move>()
        iterMoves {
            moves.add(it)
            false
        }
        return moves
    }

    override fun equals(other: Any?): Boolean = other is MoveMask && other.pileStack == pileStack &&
        other.deckStack == deckStack && other.stackPile == stackPile && other.deckPile == deckPile && other.reveal == reveal

    override fun hashCode(): Int = arrayOf(pileStack, deckStack, stackPile, deckPile, reveal).contentHashCode()

    companion object {
        fun from(m: Move): MoveMask {
            val filter = MoveMask()
            if (m == Move.NONE) return filter
            val mask = m.card.mask
            when (m.kind) {
                Move.PILE_STACK -> filter.pileStack = filter.pileStack or mask
                Move.DECK_STACK -> filter.deckStack = filter.deckStack or mask
                Move.STACK_PILE -> filter.stackPile = filter.stackPile or mask
                Move.DECK_PILE -> filter.deckPile = filter.deckPile or mask
                Move.REVEAL -> filter.reveal = filter.reveal or mask
            }
            return filter
        }
    }
}

internal inline fun iterMask(mask: Long, kind: Int, func: (Move) -> Boolean): Boolean {
    var m = mask
    while (true) {
        val idx = m.countTrailingZeroBits()
        if (idx >= N_CARDS) return false
        if (func(Move((kind shl 6) or idx))) return true
        m = m and (m - 1)
    }
}

internal const val N_MOVES_MAX: Int = N_PILES * 2 + N_SUITS * 2 + 2
