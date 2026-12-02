// Ported from https://github.com/vuonghy2442/lonelybot at commit 41023bcd7cd9ea90bfbe9540d0220289b564e3fb,
// file src/deck.rs.
// Licensed under the MIT License; see LICENSE and NOTICE in this directory.
// Modified: translated from Rust to common Kotlin, package renamed, declarations made internal;
// the ArrayVec is an IntArray with a length, and the ControlFlow callbacks return true to break.

package ge.yet.game.solitaire.engine.lonelybot

internal const val N_PILES: Int = 7
internal const val N_PILE_CARDS: Int = N_PILES * (N_PILES + 1) / 2
internal const val N_DECK_CARDS: Int = N_CARDS - N_PILE_CARDS

private const val NO_POS: Int = 0xFF

internal enum class Drawable { None, Current, Next }

/** One entry of `iter_waste`/`iter_deck`/`iter_all`. */
internal data class DeckEntry(val pos: Int, val card: Card, val drawable: Drawable)

/** The stock and waste as one sequence: `deck[0 until drawCur]` is the waste (top last), the rest the stock. */
internal class Deck private constructor(
    private val deck: IntArray,
    private var size: Int,
    val drawStep: Int,
    // size of the previous pile
    private var drawCur: Int,
    private var mask: Int,
    private val map: IntArray,
) {
    fun copy(): Deck = Deck(deck.copyOf(), size, drawStep, drawCur, mask, map.copyOf())

    fun len(): Int = size

    fun isEmpty(): Boolean = size == 0

    /** Return whether it still exists in the deck and its position (packed: found in bit 8, position below). */
    fun findCard(card: Card): Int {
        val v = 1 shl map[card.maskIndex]
        val found = mask and v != 0
        val pos = (mask and (v - 1)).countOneBits()
        return (if (found) FOUND_BIT else 0) or pos
    }

    fun waste(): List<Card> = (0 until drawCur).map { Card(deck[it]) }

    fun stock(): List<Card> = (drawCur until size).map { Card(deck[it]) }

    fun cards(): List<Card> = (0 until size).map { Card(deck[it]) }

    fun iterWaste(): List<DeckEntry> = (0 until drawCur).map { pos ->
        DeckEntry(
            pos,
            Card(deck[pos]),
            when {
                pos + 1 == drawCur -> Drawable.Current
                (pos + 1) % drawStep == 0 -> Drawable.Next
                else -> Drawable.None
            },
        )
    }

    fun iterDeck(): List<DeckEntry> = (drawCur until size).map { truePos ->
        val pos = truePos - drawCur
        DeckEntry(
            truePos,
            Card(deck[truePos]),
            when {
                truePos + 1 == len() || (pos + 1) % drawStep == 0 -> Drawable.Current
                (truePos + 1) % drawStep == 0 -> Drawable.Next
                else -> Drawable.None
            },
        )
    }

    fun peek(pos: Int): Card = Card(deck[pos])

    fun iterAll(): List<DeckEntry> = iterWaste() + iterDeck()

    fun offset(nStep: Int): Int {
        val next = getOffset()
        val len = len()
        val step = drawStep
        val nStepToEnd = divCeil(len - next, step)
        return min(
            if (nStep <= nStepToEnd) {
                next + step * nStep
            } else {
                val totalStep = divCeil(len, step) + 1
                val n = (nStep - nStepToEnd - 1) % totalStep
                step * n
            },
            len,
        )
    }

    fun offsetOnce(cur: Int): Int {
        val len = len()
        return if (cur >= len) 0 else min(cur + drawStep, len)
    }

    inline fun iterCallback(filter: Boolean, func: (Int, Card) -> Boolean): Boolean {
        run {
            var i = drawCurrent() + (if (drawCurrent() == 0) drawStep else 0) - 1
            val end = maxOf(len() - 1, 0)
            while (i < end) {
                if (func(i, peek(i))) return true
                i += drawStep
            }
        }

        if (len() > 0) {
            if (func(len() - 1, peek(len() - 1))) return true
        }

        if (!filter) {
            var i = drawStep - 1
            val offset = drawCurrent() % drawStep
            val end = maxOf((if (offset != 0) len() else drawCurrent()) - 1, 0)
            while (i < end) {
                if (func(i, peek(i))) return true
                i += drawStep
            }
        }
        return false
    }

    fun computeMask(filter: Boolean): Long {
        var m = 0L
        iterCallback(filter) { _, card ->
            m = m or card.mask
            false
        }
        return m
    }

    fun peekLast(): Card = if (size == 0) Card.NONE else Card(deck[size - 1])

    fun setOffset(id: Int) {
        drawCur = id
    }

    fun popNext(): Card {
        drawCur -= 1
        val card = Card(deck[drawCur])
        deck.copyInto(deck, drawCur, drawCur + 1, size)
        size -= 1
        mask = mask xor (1 shl map[card.maskIndex])
        return card
    }

    fun push(card: Card) {
        // or you can undo
        mask = mask xor (1 shl map[card.maskIndex])
        deck.copyInto(deck, drawCur + 1, drawCur, size)
        deck[drawCur] = card.value
        size += 1
        drawCur += 1
    }

    fun draw(id: Int): Card {
        setOffset(id + 1)
        return popNext()
    }

    fun getOffset(): Int = drawCur

    /** The raw `draw_cur` for the inline [iterCallback]. */
    fun drawCurrent(): Int = drawCur

    // this will return true if the deck is pure (when deal repeated it will loop back to the current state)
    fun isPure(): Boolean = drawCur % drawStep == 0 || drawCur == len()

    // this is the standardized version
    fun normalizedOffset(): Int = if (isPure()) len() else drawCur

    // 29 bits
    fun encode(): Int = mask or (normalizedOffset() shl N_DECK_CARDS)

    fun decode(encode: Int) {
        val newMask = encode and ((1 shl N_DECK_CARDS) - 1)
        val offset = encode ushr N_DECK_CARDS

        val revMap = IntArray(N_DECK_CARDS) { -1 }
        for (i in 0 until N_CARDS) {
            val v = map[i]
            if (v < N_DECK_CARDS && (encode ushr v) and 1 != 0) revMap[v] = i
        }

        // rebuild instead of writing by index: the target deck can be larger
        // than the currently stored one, and the card order (by original
        // position) is preserved either way
        size = 0
        for (c in revMap) if (c >= 0) deck[size++] = c

        setOffset(offset)
        mask = newMask
    }

    fun equivalentTo(other: Deck): Boolean {
        val a = iterAll()
        val b = other.iterAll()
        return a.zip(b).all { (x, y) -> x.card == y.card && (x.drawable == Drawable.None) == (y.drawable == Drawable.None) }
    }

    fun dealOnce() {
        setOffset(offsetOnce(getOffset()))
    }

    fun peekCurrent(): Card? = if (drawCur == 0) null else Card(deck[drawCur - 1])

    fun drawCurrentCard(): Card? {
        val offset = getOffset()
        return if (offset == 0) null else draw(offset - 1)
    }

    companion object {
        const val FOUND_BIT: Int = 0x100

        /**
         * Creates a [Deck] from a midgame state where some cards may have
         * already been removed (drawn into the tableau or foundations).
         *
         * - `currentCards`: the cards currently in waste + stock, ordered as
         *   they appear in `fullDeckTemplate` (waste first, then stock). Any
         *   deck position reachable by play preserves this order.
         * - `drawCur`: The number of cards currently in the waste pile.
         * - `drawStep`: The draw rule (e.g., draw 1 or draw 3).
         * - `fullDeckTemplate`: The complete array of all N_DECK_CARDS cards
         *   used at game start (the position/index mapping is derived from it).
         *
         * Throws if `currentCards` is not ordered as in the template, contains
         * a card missing from the template, or if `drawCur` exceeds the number
         * of supplied cards. A template with duplicated cards is rejected too.
         */
        fun fromMidgame(currentCards: List<Card>, drawCur: Int, drawStep: Int, fullDeckTemplate: List<Card>): Deck {
            require(fullDeckTemplate.size == N_DECK_CARDS)
            require(drawStep > 0)
            // 1. Build the global map using the original template
            val map = IntArray(N_CARDS) { NO_POS }
            for ((i, c) in fullDeckTemplate.withIndex()) {
                val idx = c.maskIndex
                require(map[idx] == NO_POS) { "Duplicate card in deck template: $c" }
                map[idx] = i
            }
            // 2. Compute the bitmask for the cards currently present in the deck/waste
            require(drawCur <= currentCards.size) {
                "draw_cur ($drawCur) is larger than the supplied deck (${currentCards.size})"
            }

            var mask = 0
            var prevPos = -1
            for (c in currentCards) {
                val pos = map[c.maskIndex]
                require(pos != NO_POS) { "Card not found in deck template" }
                require(prevPos < pos) {
                    "current_cards must preserve the deck template order (waste first, then stock), $c is out of place"
                }
                prevPos = pos
                mask = mask or (1 shl pos)
            }

            val deck = IntArray(N_DECK_CARDS)
            currentCards.forEachIndexed { i, c -> deck[i] = c.value }
            return Deck(deck, currentCards.size, drawStep, drawCur, mask, map)
        }

        fun new(deck: List<Card>, drawStep: Int): Deck {
            require(deck.size == N_DECK_CARDS)
            require(drawStep > 0)
            val map = IntArray(N_CARDS) { NO_POS }
            for ((i, c) in deck.withIndex()) map[c.maskIndex] = i
            return Deck(
                IntArray(N_DECK_CARDS) { deck[it].value },
                N_DECK_CARDS,
                drawStep,
                0,
                fullMask(N_DECK_CARDS).toInt(),
                map,
            )
        }

        private fun divCeil(a: Int, b: Int): Int = (a + b - 1) / b
    }
}
