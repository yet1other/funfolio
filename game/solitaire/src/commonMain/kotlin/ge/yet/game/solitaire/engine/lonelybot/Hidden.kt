// Ported from https://github.com/vuonghy2442/lonelybot at commit 41023bcd7cd9ea90bfbe9540d0220289b564e3fb,
// file src/hidden.rs.
// Licensed under the MIT License; see LICENSE and NOTICE in this directory.
// Modified: translated from Rust to common Kotlin, package renamed, declarations made internal;
// shuffle, buried_cards and apply_buried (hidden-information players only) are not ported.

package ge.yet.game.solitaire.engine.lonelybot

/**
 * The face-down structure of the piles. Each pile's slots also hold its first face-up card
 * (the "top" card), so `len(pos)` counts it.
 */
internal class Hidden private constructor(
    private val hiddenPiles: IntArray,
    private val nHidden: IntArray,
    private val pileMap: IntArray,
    private var firstLayerMask: Long,
    private var lockedMask: Long,
) {
    fun copy(): Hidden = Hidden(hiddenPiles.copyOf(), nHidden.copyOf(), pileMap.copyOf(), firstLayerMask, lockedMask)

    fun getLockedMask(): Long = lockedMask

    private fun computeLockedMask(): Long {
        var locked = 0L
        for (pos in 0 until N_PILES) {
            val start = start(pos)
            for (k in start until start + nHidden[pos]) {
                // it's okay to lock invalid cards
                locked = locked or Card(hiddenPiles[k]).mask
            }
        }
        return locked
    }

    private fun initLockedMask(): Hidden {
        lockedMask = computeLockedMask()
        return this
    }

    /** The face-down cards of each pile (bottom first), without the top card. */
    fun toPiles(): List<List<Card>> = List(N_PILES) { pos ->
        val cards = get(pos)
        if (cards.isEmpty()) emptyList() else cards.dropLast(1)
    }

    private fun computeFirstLayerMask(): Long {
        var mask = 0L
        for (i in 0 until N_PILES) {
            if (nHidden[i] > 0) mask = mask or Card(hiddenPiles[start(i)]).mask
        }
        return mask
    }

    fun len(pos: Int): Int = nHidden[pos]

    private fun start(pos: Int): Int = pos * (pos + 1) / 2

    fun get(pos: Int): List<Card> {
        val start = start(pos)
        return (start until start + nHidden[pos]).map { Card(hiddenPiles[it]) }
    }

    /** The last card of `get(pos)`, or [Card.NONE]. */
    fun peek(pos: Int): Card = if (nHidden[pos] == 0) Card.NONE else Card(hiddenPiles[start(pos) + nHidden[pos] - 1])

    fun popCard(card: Card): Card {
        lockedMask = lockedMask and card.mask.inv()
        val pos = find(card)
        nHidden[pos] -= 1
        return peek(pos)
    }

    fun unpopCard(card: Card): Card {
        lockedMask = lockedMask or card.mask
        val pos = find(card)
        val topCard = peek(pos)
        nHidden[pos] += 1
        return topCard
    }

    fun find(c: Card): Int = pileMap[c.maskIndex]

    fun isAllUp(): Boolean = nHidden.all { it <= 1 }

    fun totalDownCards(): Int = nHidden.sumOf { maxOf(it - 1, 0) }

    fun encode(): Int {
        var res = 0
        for (i in N_PILES - 1 downTo 0) res = res * (i + 2) + nHidden[i]
        return res
    }

    fun decode(hiddenEncode: Int) {
        var enc = hiddenEncode
        for (i in 0 until N_PILES) {
            val nOptions = i + 2
            nHidden[i] = enc % nOptions
            enc /= nOptions
        }
        lockedMask = computeLockedMask()
    }

    private fun updateInvariant() {
        // updating map
        for (pos in 0 until N_PILES) {
            val start = start(pos)
            for (k in start until start + nHidden[pos]) pileMap[hiddenPiles[k]] = pos
        }
        // update first layer mask
        firstLayerMask = computeFirstLayerMask()
    }

    /** The strictly face-down cards (every pile's slots but the last). */
    fun mask(): Long {
        var mask = 0L
        for (pos in 0 until N_PILES) {
            val start = start(pos)
            for (k in start until start + nHidden[pos] - 1) mask = mask or Card(hiddenPiles[k]).mask
        }
        return mask
    }

    fun firstLayerMask(): Long = firstLayerMask

    /** Reset all hidden cards into lexicographic order. */
    fun clear() {
        var hiddenCards = mask()
        for (pos in 0 until N_PILES) {
            val start = start(pos)
            for (k in start until start + nHidden[pos] - 1) {
                check(hiddenCards != 0L)
                hiddenPiles[k] = hiddenCards.countTrailingZeroBits()
                hiddenCards = hiddenCards and (hiddenCards - 1)
            }
        }
        check(hiddenCards == 0L)
        updateInvariant()
    }

    fun isValid(): Boolean {
        if (computeLockedMask() != getLockedMask()) return false
        for (pos in 0 until N_PILES) {
            for (c in get(pos)) if (pileMap[c.maskIndex] != pos) return false
        }
        return true
    }

    fun normalize(): List<Int> = List(N_PILES) { pos ->
        val nHid = nHidden[pos]
        when {
            nHid >= 2 -> nHid
            nHid == 1 -> if (!get(pos)[0].isKing) 1 else 0
            else -> 0
        }
    }

    companion object {
        fun new(hiddenPiles: List<Card>): Hidden {
            require(hiddenPiles.size == N_PILE_CARDS)
            val pileMap = IntArray(N_CARDS)
            var firstLayerMask = 0L
            for (i in 0 until N_PILES) {
                val start = i * (i + 1) / 2
                val end = (i + 2) * (i + 1) / 2
                firstLayerMask = firstLayerMask or hiddenPiles[start].mask
                for (k in start until end) pileMap[hiddenPiles[k].maskIndex] = i
            }
            return Hidden(
                IntArray(N_PILE_CARDS) { hiddenPiles[it].value },
                IntArray(N_PILES) { it + 1 },
                pileMap,
                firstLayerMask,
                0,
            ).initLockedMask()
        }

        /** [piles]: the face-down cards of each pile (bottom first); [top]: each pile's first face-up card. */
        fun fromPiles(piles: List<List<Card>>, top: List<Card?>): Hidden {
            val hiddenPiles = IntArray(N_PILE_CARDS) { Card.INVALID.value }
            val pileMap = IntArray(N_CARDS)
            var firstLayerMask = 0L
            for (i in 0 until N_PILES) {
                require(piles[i].size <= N_PILES - 1)
                val cards = piles[i] + listOfNotNull(top[i])
                for ((j, c) in cards.withIndex()) {
                    if (j == 0) firstLayerMask = firstLayerMask or c.mask
                    hiddenPiles[i * (i + 1) / 2 + j] = c.value
                    pileMap[c.maskIndex] = i
                }
            }
            return Hidden(
                hiddenPiles,
                IntArray(N_PILES) { piles[it].size + if (top[it] != null) 1 else 0 },
                pileMap,
                firstLayerMask,
                0,
            ).initLockedMask()
        }
    }
}
