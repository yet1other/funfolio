// Ported from https://github.com/vuonghy2442/lonelybot at commit 41023bcd7cd9ea90bfbe9540d0220289b564e3fb,
// file src/shuffler.rs (ks_shuffle and KSRandom only; a re-implementation of Klondike-Solver's
// MIT random, so that tests can use Klondike-Solver seed numbers).
// Licensed under the MIT License; see LICENSE and NOTICE in the main source set's lonelybot directory.
// Modified: translated from Rust to common Kotlin, package renamed, declarations made internal; test-only.

package ge.yet.game.solitaire.engine.lonelybot

private fun layerToPile(cards: List<Card>): List<Card> {
    val newCards = cards.toMutableList()
    var posFrom = 0
    for (i in 0 until N_PILES) {
        for (j in i until N_PILES) {
            val posTo = j * (j + 1) / 2 + i
            newCards[posTo] = cards[posFrom]
            posFrom += 1
        }
    }
    return newCards
}

internal fun ksShuffle(seed: Int): List<Card> {
    val m = intArrayOf(2, 1, 3, 0)
    val rng = KsRandom(seed)
    val cards = MutableList(N_CARDS) { i -> Card.of(i % N_RANKS, m[i / N_RANKS]) }
    repeat(269) {
        val k = rng.nextU32() % N_CARDS
        val j = rng.nextU32() % N_CARDS
        val t = cards[k]
        cards[k] = cards[j]
        cards[j] = t
    }
    // convert to standard form
    return layerToPile(cards)
}

/** Klondike-Solver's random over wrapping 32-bit arithmetic. */
internal class KsRandom(seed: Int) {
    private var value = seed
    private var mix = 51_651_237
    private var twist = 895_213_268

    init {
        repeat(50) { nextU32() }
        value = 0x9417_b3af.toInt() xor seed xor (seed shr 15)
        repeat(950) { nextU32() }
    }

    fun nextU32(): Int {
        var y = value xor (twist - mix) xor value
        y = y xor (twist xor value xor mix)
        mix = mix xor (twist xor value)
        value = value xor (twist - mix)
        twist = twist xor (value xor y)
        value = value xor ((twist shl 7) xor (mix shr 16) xor (y shl 8))
        return value and 0x7fff_ffff
    }
}
