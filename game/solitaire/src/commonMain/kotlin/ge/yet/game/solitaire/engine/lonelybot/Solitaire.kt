// Ported from https://github.com/vuonghy2442/lonelybot at commit 41023bcd7cd9ea90bfbe9540d0220289b564e3fb,
// file src/state.rs.
// Licensed under the MIT License; see LICENSE and NOTICE in this directory.
// Modified: translated from Rust to common Kotlin, package renamed, declarations made internal;
// do_move returns the packed undo and extra info (reverse_move is asked before the move), and
// hidden_shuffle and apply_buried are not ported.

package ge.yet.game.solitaire.engine.lonelybot

internal typealias Encode = Long

private fun swapPair(a: Long): Long {
    val half = (a and HALF_MASK) shl 2
    return ((a ushr 2) and HALF_MASK) or half
}

/**
 * `ExtraInfo` packed in an Int: [EXTRA_NONE], [EXTRA_REVEAL_EMPTY], or the revealed card's
 * value (0..51).
 */
internal const val EXTRA_NONE: Int = -2
internal const val EXTRA_REVEAL_EMPTY: Int = -1

/** The packed `(UndoInfo, ExtraInfo)` that [Solitaire.doMove] returns. */
internal fun undoInfoOf(packed: Int): Int = packed and 0xFF

internal fun extraInfoOf(packed: Int): Int = (packed shr 8) - 2

private fun pack(undo: Int, extra: Int): Int = undo or ((extra + 2) shl 8)

internal class Solitaire private constructor(
    private val hidden: Hidden,
    private var finalStack: Stack,
    private val deck: Deck,
    private var visibleMask: Long,
) {
    fun copy(): Solitaire = Solitaire(hidden.copy(), finalStack, deck.copy(), visibleMask)

    fun getDeck(): Deck = deck

    fun getStack(): Stack = finalStack

    fun getHidden(): Hidden = hidden

    fun hiddenClear() {
        hidden.clear()
    }

    private fun getVisibleMask(): Long = visibleMask

    private fun getLockedMask(): Long = hidden.getLockedMask()

    // also consider the kings to be the top cards
    private fun getExtendedTopMask(): Long = visibleMask and (getLockedMask() or KING_MASK)

    private fun getBottomMask(): Long {
        val vis = getVisibleMask()
        val free = vis and getLockedMask().inv() // maybe no need to & TODO: check later
        val xorAll = run {
            val xorFree = free xor (free ushr 1)
            val xorVis = vis xor (vis ushr 1)
            xorVis xor (xorFree shl 4)
        }

        val bottomMask = run {
            val orFree = free or (free ushr 1)
            val orVis = vis or (vis ushr 1)
            (xorAll or (orFree shl 4).inv()) and orVis and ALT_MASK
        }

        // shared rank
        return bottomMask * 0b11
    }

    private var deckMaskDominant = false

    /** `get_deck_mask`: the mask; the dominance flag goes to [deckMaskDominant]. */
    private fun getDeckMask(domStackable: Long): Long {
        if (deck.drawStep == 1) {
            val mask = deck.computeMask(false)
            val maskDom = mask and domStackable
            return if (maskDom != 0L) {
                deckMaskDominant = true
                isolateLowestOne(maskDom)
            } else {
                deckMaskDominant = false
                mask
            }
        } else {
            val lastCard = deck.peekLast()
            if (lastCard == Card.NONE) {
                deckMaskDominant = false
                return 0
            }

            val filter = domStackable and lastCard.mask != 0L

            return if (filter && deck.isPure()) {
                deckMaskDominant = true
                lastCard.mask
            } else {
                deckMaskDominant = false
                deck.computeMask(filter)
            }
        }
    }

    fun genMoves(dominance: Boolean): MoveMask {
        val vis = getVisibleMask()
        val locked = getLockedMask()

        // this mask represent the rank & even^red type to be movable
        val bm = getBottomMask()

        val sm = finalStack.mask()
        val domSm = if (dominance) finalStack.dominanceMask() else 0L

        // moving pile to stack can result in revealing the hidden card
        val pileStack = bm and vis and sm // remove mask
        val pileStackDom = pileStack and domSm

        if (pileStackDom != 0L) {
            // if there is some card that is guarantee to be fine to stack do it
            return MoveMask(pileStack = isolateLowestOne(pileStackDom))
        }
        // getting the stackable cards without revealing
        // since revealing won't be undoable unless in the rare case that the card is stackable to that hidden card
        val redundantStack = pileStack and locked.inv()
        val leastStack = isolateLowestOne(redundantStack)

        if (dominance && redundantStack.countOneBits() >= 3) {
            return MoveMask(pileStack = leastStack)
        }

        // computing which card can be accessible from the deck (K+ representation) and if the last card can stack dominantly
        val deckMask = getDeckMask(domSm and sm)
        // no dominance for draw_step = 1 yet
        if (deckMaskDominant) {
            // not very useful as dominance
            return MoveMask(deckStack = deckMask)
        }

        // free slot will compute the empty position that a card can be put into (can be king)
        val freeSlot0 = run {
            // counting how many piles are occupied (having a top card/being a king card)
            val freePile = getExtendedTopMask().countOneBits() < N_PILES
            val kingMask = if (freePile) KING_MASK else 0L
            (bm ushr 4) or kingMask
        }

        // compute which card can be move to pile from stack (without being immediately move back ``!dom_sm``)
        val stackPile0 = swapPair(sm ushr 4) and freeSlot0 and domSm.inv()

        // moving directly from deck to stack
        val deckStack0 = deckMask and sm

        val pairedStack = pileStack and (pileStack ushr 1) and ALT_MASK

        // map the card mask of lowest rank to its card
        // from mask will take the lowest bit
        // this will disallow having 2 move-to-stack-able suits of same color
        // only return the least lexicographically card (stack_pile)
        val stackPile: Long
        val pileStackOut: Long
        val deckStack: Long
        val freeSlot: Long
        if (!dominance || leastStack == 0L) {
            stackPile = stackPile0
            pileStackOut = pileStack
            deckStack = deckStack0
            freeSlot = freeSlot0
        } else if (pairedStack != 0L) {
            // is same check when the two stackable card of same color and same rank exists
            // if there is a pair of same card you can only move the card up or reveal something
            // unnecessarily stackable pair of same-colored cards with lowest value
            // only stack to the least lexicographically card (or 2 cards if same color)
            // do not use the deck stack when have unnecessary stackable cards
            val rm = pairedStack * 0b11
            stackPile = 0
            pileStackOut = rm
            deckStack = 0
            freeSlot = rm ushr 4
        } else {
            // getting the stackable stuff when unstack the lowest one :)
            val least = ((leastStack or (leastStack ushr 1)) and ALT_MASK) * 0b11
            val extra = redundantStack or (vis and sm and (least shl 4))
            // check if unstackable by suit
            val suitUnstack = BooleanArray(4) { extra and SUIT_MASK[it] == 0L }

            if ((suitUnstack[0] || suitUnstack[1]) && (suitUnstack[2] || suitUnstack[3])) {
                // this filter is to prevent making a double same color, inturn make 3 unnecessary stackable card
                // though it can make triple stackable cards in some case but in those case it will be revert immediately
                // i.e. the last card stack is the smallest one

                val tripleStackable = run {
                    // finding card that can potentially become stackable in the next move
                    var potStack = locked.inv() and vis and sm
                    potStack = potStack or (potStack ushr 1)

                    // if one of them is a top card then, the next turn will be not reversible

                    // due to both of the card should be stackable and not being a top card
                    // they would have both color of their parents hence (their parent surely not stackable)
                    // the only way they are stackable is the same rank (and larger color)
                    val stackRank = (least ushr 2) and RANK_MASK

                    (potStack and stackRank) * 0b11
                }

                val suitFilter = (if (suitUnstack[0]) SUIT_MASK[1] else 0L) or
                    (if (suitUnstack[1]) SUIT_MASK[0] else 0L) or
                    (if (suitUnstack[2]) SUIT_MASK[3] else 0L) or
                    (if (suitUnstack[3]) SUIT_MASK[2] else 0L)

                // the new stacked card should be decreasing :)
                stackPile = stackPile0 and suitFilter and (leastStack - 1) and tripleStackable.inv()
                pileStackOut = leastStack
                deckStack = 0
                // only unlocking new stuff when doesn't have both color in the same rank
                freeSlot = if ((least shl 2) and redundantStack != 0L) 0L else least ushr 4
            } else {
                // double card color
                stackPile = 0
                pileStackOut = leastStack
                deckStack = 0
                freeSlot = 0
            }
        }

        // moving from deck to pile without immediately to to stack ``!(dom_sm & sm)``
        val deckPile = deckMask and freeSlot and (domSm and sm).inv()

        // revealing a card by moving the top card to another pile (not to stack)
        // do not reveal king cards
        val reveal = vis and locked and freeSlot and (hidden.firstLayerMask() and KING_MASK).inv()

        return MoveMask(
            pileStack = pileStackOut,
            deckStack = deckStack,
            stackPile = stackPile,
            deckPile = deckPile,
            reveal = reveal,
        )
    }

    /** Check if the move is legal (present in the raw move list) in the current state. */
    fun isValidMove(m: Move): Boolean = MoveMask.from(m).filter(genMoves(false)).isEmpty()

    // check if this move can be undo using a legal move in the game
    fun reverseMove(m: Move): Move = when (m.kind) {
        Move.PILE_STACK -> if (getLockedMask() and m.card.mask == 0L) Move.stackPile(m.card) else Move.NONE
        Move.STACK_PILE -> Move.pileStack(m.card)
        else -> Move.NONE
    }

    // It doesn't check if the card is drawable
    private fun makeStack(deckMove: Boolean, card: Card): Int {
        val mask = card.mask
        finalStack = finalStack.push(card.suit)

        return if (deckMove) {
            val found = deck.findCard(card)
            check(found and Deck.FOUND_BIT != 0)
            val oldOffset = deck.getOffset()
            deck.draw(found and 0xFF)
            pack(oldOffset, EXTRA_NONE)
        } else {
            val locked = (getLockedMask() and mask) != 0L
            visibleMask = visibleMask xor mask
            val extra = if (locked) makeReveal(card) else EXTRA_NONE
            pack(if (locked) 1 else 0, extra)
        }
    }

    private fun unmakeStack(deckMove: Boolean, card: Card, info: Int) {
        val mask = card.mask
        finalStack = finalStack.pop(card.suit)

        if (deckMove) {
            deck.push(card)
            deck.setOffset(info)
        } else {
            visibleMask = visibleMask or mask
            if (info > 0) unmakeReveal(card)
        }
    }

    private fun makePile(deckMove: Boolean, card: Card): Int {
        val mask = card.mask
        visibleMask = visibleMask or mask
        return if (deckMove) {
            val found = deck.findCard(card)
            check(found and Deck.FOUND_BIT != 0)
            val oldOffset = deck.getOffset()
            deck.draw(found and 0xFF)
            pack(oldOffset, EXTRA_NONE)
        } else {
            finalStack = finalStack.pop(card.suit)
            pack(0, EXTRA_NONE)
        }
    }

    private fun unmakePile(deckMove: Boolean, card: Card, info: Int) {
        visibleMask = visibleMask and card.mask.inv()

        if (deckMove) {
            deck.push(card)
            deck.setOffset(info)
        } else {
            finalStack = finalStack.push(card.suit)
        }
    }

    private fun makeReveal(card: Card): Int {
        val newCard = hidden.popCard(card)
        return if (newCard != Card.NONE) {
            visibleMask = visibleMask or newCard.mask
            newCard.value
        } else {
            EXTRA_REVEAL_EMPTY
        }
    }

    private fun unmakeReveal(card: Card) {
        val newCard = hidden.unpopCard(card)
        if (newCard != Card.NONE) visibleMask = visibleMask and newCard.mask.inv()
    }

    /**
     * Does the move without checking it; returns the packed `(UndoInfo, ExtraInfo)` (read them
     * with [undoInfoOf] and [extraInfoOf]). Ask [reverseMove] before calling this.
     */
    fun doMove(m: Move): Int = when (m.kind) {
        Move.DECK_STACK -> makeStack(true, m.card)
        Move.PILE_STACK -> makeStack(false, m.card)
        Move.DECK_PILE -> makePile(true, m.card)
        Move.STACK_PILE -> makePile(false, m.card)
        else -> pack(0, makeReveal(m.card))
    }

    /** It may leave the game in an invalid state with illegal move or wrong undo info. */
    fun undoMove(m: Move, undo: Int) {
        when (m.kind) {
            Move.DECK_STACK -> unmakeStack(true, m.card, undo)
            Move.PILE_STACK -> unmakeStack(false, m.card, undo)
            Move.DECK_PILE -> unmakePile(true, m.card, undo)
            Move.STACK_PILE -> unmakePile(false, m.card, undo)
            else -> unmakeReveal(m.card)
        }
    }

    fun isWin(): Boolean = finalStack.isFull()

    fun isSureWin(): Boolean = deck.len() <= 1 && hidden.isAllUp()

    fun encode(): Encode {
        val stackEncode = finalStack.encode().toLong() // 16 bits (can be reduce to 15)
        val hiddenEncode = hidden.encode().toLong() // 16 bits
        val deckEncode = deck.encode().toLong() // 29 bits (can be reduced to 25)
        return stackEncode or (hiddenEncode shl 16) or (deckEncode shl (16 + 16))
    }

    private fun computeVisibleMask(): Long {
        var nonvisMask = 0L
        // final stack
        for (suit in 0 until N_SUITS) {
            for (rank in 0 until finalStack.get(suit)) nonvisMask = nonvisMask or Card.of(rank, suit).mask
        }
        // hidden
        nonvisMask = nonvisMask or hidden.mask()
        for (c in deck.cards()) nonvisMask = nonvisMask or c.mask
        return fullMask(N_CARDS) xor nonvisMask
    }

    fun decode(encode: Encode) {
        val stackEncode = (encode and 0xFFFF).toInt()
        val hiddenEncode = ((encode ushr 16) and 0xFFFF).toInt()
        val deckEncode = (encode ushr 32).toInt()
        // decode stack
        finalStack = Stack.decode(stackEncode)
        // decode hidden
        hidden.decode(hiddenEncode)
        // decode visible
        deck.decode(deckEncode)

        visibleMask = computeVisibleMask()
    }

    fun computeVisiblePiles(): List<List<Card>> {
        // TODO: should add more comprehensive test for this
        val nonTop = getLockedMask().inv() and getVisibleMask()
        var kingSuit = 0
        return List(N_PILES) { pos ->
            var startCard = hidden.peek(pos)
            if (startCard == Card.NONE) {
                while (kingSuit < N_SUITS && nonTop and Card.of(KING_RANK, kingSuit).mask == 0L) kingSuit += 1
                if (kingSuit >= N_SUITS) return@List emptyList()
                kingSuit += 1
                startCard = Card.of(KING_RANK, kingSuit - 1)
            }

            val cards = ArrayList<Card>()
            while (true) {
                // push start card
                cards.add(startCard)

                if (startCard.rank == 0) break

                val hasBoth = startCard.swapSuit().mask and visibleMask != 0L
                val nextCard = startCard.reduceRankSwapColor()

                startCard = if (!hasBoth && nonTop and nextCard.mask == 0L) {
                    // not a possible cards => switch suit
                    nextCard.swapSuit()
                } else {
                    nextCard
                }

                if (nonTop and startCard.mask == 0L) {
                    // if it's not good then break
                    break
                }
            }
            cards
        }
    }

    fun isValid(): Boolean {
        // TODO: test for if visible mask and free mask make sense to build bottom mask
        if (getExtendedTopMask().countOneBits() > N_PILES) return false
        if (!hidden.isValid() || !finalStack.isValid()) return false

        val totalCards = visibleMask.countOneBits() + finalStack.len() + deck.len() + hidden.totalDownCards()
        if (totalCards != N_CARDS) return false
        if (computeVisibleMask() != visibleMask) return false
        return true
    }

    // check equivalent states
    fun equivalentTo(other: Solitaire): Boolean =
        deck.equivalentTo(other.deck) &&
            finalStack == other.finalStack &&
            getExtendedTopMask() == other.getExtendedTopMask() &&
            visibleMask == other.visibleMask &&
            hidden.normalize() == other.hidden.normalize()

    companion object {
        /** [cards]: pile i holds `cards[i(i+1)/2 .. (i+1)(i+2)/2)`, top last; the rest is the deck. */
        fun new(cards: List<Card>, drawStep: Int): Solitaire {
            require(cards.size == N_CARDS)
            val hiddenPiles = cards.subList(0, N_PILE_CARDS)

            var visibleMask = 0L
            for (i in 0 until N_PILES) {
                val pos = (i + 2) * (i + 1) / 2 - 1
                visibleMask = visibleMask or hiddenPiles[pos].mask
            }

            val deck = Deck.new(cards.subList(N_PILE_CARDS, N_CARDS), drawStep)
            val hidden = Hidden.new(hiddenPiles)
            return Solitaire(hidden, Stack.EMPTY, deck, visibleMask)
        }

        /** `impl From<&StandardSolitaire> for Solitaire`. */
        fun from(game: StandardSolitaire): Solitaire {
            var visibleMask = 0L
            for (i in 0 until N_PILES) for (c in game.getPiles()[i]) visibleMask = visibleMask or c.mask

            val hidden = Hidden.fromPiles(game.getHidden(), List(N_PILES) { game.getPiles()[it].firstOrNull() })
            return Solitaire(hidden, game.getStack(), game.getDeck().copy(), visibleMask)
        }
    }
}
