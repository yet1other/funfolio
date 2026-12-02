// Ported from https://github.com/vuonghy2442/lonelybot at commit 41023bcd7cd9ea90bfbe9540d0220289b564e3fb,
// file src/standard.rs.
// Licensed under the MIT License; see LICENSE and NOTICE in this directory.
// Modified: translated from Rust to common Kotlin, package renamed, declarations made internal;
// the ArrayVec piles are mutable lists, and do_move returns false for InvalidMove.

package ge.yet.game.solitaire.engine.lonelybot

internal sealed interface Pos {
    data object Deck : Pos
    data class Stack(val suit: Int) : Pos
    data class Pile(val index: Int) : Pos
}

internal data class StandardMove(val from: Pos, val to: Pos, val card: Card) {
    companion object {
        val DRAW_NEXT: StandardMove = StandardMove(Pos.Deck, Pos.Deck, Card.DEFAULT)
    }
}

internal const val N_HIDDEN_MAX: Int = N_PILES - 1
internal const val N_OPEN_MAX: Int = N_RANKS

/** `split_at_card`: the index of [card] in [cards], or -1. */
internal fun splitAtCard(cards: List<Card>, card: Card): Int = cards.indexOf(card)

internal class StandardSolitaire private constructor(
    private var finalStack: Stack,
    private val deck: Deck,
    private val hiddenPiles: List<MutableList<Card>>,
    private val piles: List<MutableList<Card>>,
) {
    fun isWin(): Boolean = finalStack.isFull()

    fun getDeck(): Deck = deck

    fun getStack(): Stack = finalStack

    fun getPiles(): List<List<Card>> = piles

    fun getHidden(): List<List<Card>> = hiddenPiles

    fun findDeckCard(card: Card): Int? {
        for (i in 0..N_DECK_CARDS) {
            val offset = deck.offset(i)
            if (offset > 0 && deck.peek(offset - 1) == card) return i
        }
        return null
    }

    fun findFreePile(card: Card): Int? = piles.indexOfFirst { card.goAfterOrEmpty(it.lastOrNull()) }.takeIf { it >= 0 }

    fun findTopCard(card: Card): Int? = piles.indexOfFirst { it.firstOrNull() == card }.takeIf { it >= 0 }

    /** The pile holding [card] and the cards from [card] up. */
    fun findCard(card: Card): Pair<Int, List<Card>>? {
        for ((idx, pile) in piles.withIndex()) {
            val at = splitAtCard(pile, card)
            if (at >= 0) return idx to pile.subList(at, pile.size)
        }
        return null
    }

    fun validateMove(m: StandardMove): Boolean {
        val from = m.from
        val to = m.to
        val card = m.card
        return when {
            from == Pos.Deck && to == Pos.Deck -> card == Card.DEFAULT
            to == Pos.Deck || (from is Pos.Stack && to is Pos.Stack) -> false
            from == Pos.Deck && to is Pos.Pile -> to.index < N_PILES &&
                deck.peekCurrent() == card &&
                card.goAfterOrEmpty(piles[to.index].lastOrNull())
            from == Pos.Deck && to is Pos.Stack -> to.suit < N_SUITS &&
                deck.peekCurrent() == card &&
                card.suit == to.suit &&
                finalStack.get(to.suit) == card.rank
            from is Pos.Pile && to is Pos.Pile -> from.index != to.index &&
                from.index < N_PILES && to.index < N_PILES &&
                card.goAfterOrEmpty(piles[to.index].lastOrNull()) &&
                splitAtCard(piles[from.index], card) >= 0
            from is Pos.Pile && to is Pos.Stack -> from.index < N_PILES &&
                to.suit < N_SUITS &&
                piles[from.index].lastOrNull() == card &&
                card.suit == to.suit &&
                card.rank == finalStack.get(to.suit)
            from is Pos.Stack && to is Pos.Pile -> from.suit < N_SUITS &&
                to.index < N_PILES &&
                card.suit == from.suit &&
                card.rank + 1 == finalStack.get(from.suit) &&
                card.goAfterOrEmpty(piles[to.index].lastOrNull())
            else -> false
        }
    }

    /**
     * Executes the move. If the move is illegal it does nothing (the game state is preserved)
     * and returns false (`InvalidMove`).
     */
    fun doMove(m: StandardMove): Boolean {
        if (!validateMove(m)) return false
        val from = m.from
        val to = m.to
        when {
            from == Pos.Deck && to == Pos.Deck -> deck.dealOnce()
            from == Pos.Deck && to is Pos.Pile -> {
                checkNotNull(deck.drawCurrentCard())
                piles[to.index].add(m.card)
            }
            from == Pos.Deck && to is Pos.Stack -> {
                checkNotNull(deck.drawCurrentCard())
                finalStack = finalStack.push(to.suit)
            }
            from is Pos.Pile && to is Pos.Pile -> {
                val pile = piles[from.index]
                val at = splitAtCard(pile, m.card)
                val tmp = pile.subList(at, pile.size).toList()
                while (pile.size > at) pile.removeAt(pile.lastIndex)
                piles[to.index].addAll(tmp)
            }
            from is Pos.Pile && to is Pos.Stack -> {
                piles[from.index].removeAt(piles[from.index].lastIndex)
                finalStack = finalStack.push(to.suit)
            }
            from is Pos.Stack && to is Pos.Pile -> {
                finalStack = finalStack.pop(from.suit)
                piles[to.index].add(m.card)
            }
            else -> error("unreachable")
        }

        // revealing
        if (from is Pos.Pile) {
            if (piles[from.index].isEmpty()) {
                val hidden = hiddenPiles[from.index]
                if (hidden.isNotEmpty()) piles[from.index].add(hidden.removeAt(hidden.lastIndex))
            }
        }
        return true
    }

    fun copy(): StandardSolitaire = StandardSolitaire(
        finalStack,
        deck.copy(),
        hiddenPiles.map { it.toMutableList() },
        piles.map { it.toMutableList() },
    )

    companion object {
        fun new(cards: List<Card>, drawStep: Int): StandardSolitaire {
            require(cards.size == N_CARDS)
            val hidden = List(N_PILES) { i -> MutableList(i) { j -> cards[i * (i + 1) / 2 + j] } }
            return StandardSolitaire(
                Stack.EMPTY,
                Deck.new(cards.subList(N_PILE_CARDS, N_CARDS), drawStep),
                hidden,
                List(N_PILES) { i -> mutableListOf(cards[i * (i + 1) / 2 + i]) },
            )
        }

        /**
         * Builds a midgame position from tableau piles, foundation heights and the remaining
         * deck/waste. When [validate] is true, throws unless the piles, foundation and deck
         * together contain every card exactly once and all foundation heights are within range.
         * The deck itself must satisfy [Deck.fromMidgame].
         */
        fun fromMidgame(
            hiddenPiles: List<List<Card>>,
            openPiles: List<List<Card>>,
            stack: IntArray,
            deck: Deck,
            validate: Boolean,
        ): StandardSolitaire {
            require(hiddenPiles.size == N_PILES && openPiles.size == N_PILES && stack.size == N_SUITS)
            require(hiddenPiles.all { it.size <= N_HIDDEN_MAX } && openPiles.all { it.size <= N_OPEN_MAX })
            if (validate) {
                // check that the provided piles, stack, and deck contain all cards exactly once
                val cardCounts = Array(N_SUITS) { IntArray(N_RANKS) }
                val checkCard = { c: Card ->
                    require(c.suit < N_SUITS && c.rank < N_RANKS) { "Invalid card: $c" }
                    require(cardCounts[c.suit][c.rank] == 0) { "Duplicate card: $c" }
                    cardCounts[c.suit][c.rank] += 1
                }
                hiddenPiles.forEach { pile -> pile.forEach(checkCard) }
                openPiles.forEach { pile -> pile.forEach(checkCard) }
                deck.iterAll().forEach { checkCard(it.card) }
                stack.forEachIndexed { suit, rank ->
                    require(suit < N_SUITS && rank <= N_RANKS) { "Invalid stack: suit $suit, rank $rank" }
                    for (r in 0 until rank) checkCard(Card.of(r, suit))
                }
                cardCounts.forEachIndexed { suit, ranks ->
                    ranks.forEachIndexed { rank, count -> require(count == 1) { "Missing card: suit $suit, rank $rank" } }
                }
            }

            return StandardSolitaire(
                Stack.fromS(stack),
                deck,
                hiddenPiles.map { it.toMutableList() },
                openPiles.map { it.toMutableList() },
            )
        }

        /** `impl From<&Solitaire> for StandardSolitaire`. */
        fun from(game: Solitaire): StandardSolitaire = StandardSolitaire(
            game.getStack(),
            game.getDeck().copy(),
            game.getHidden().toPiles().map { it.toMutableList() },
            game.computeVisiblePiles().map { it.toMutableList() },
        )
    }
}
