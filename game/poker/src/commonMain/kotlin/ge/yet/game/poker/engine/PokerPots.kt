package ge.yet.game.poker.engine

import ge.yet.game.poker.domain.model.HandPlayer

/** A pot before it is awarded: its chips and the seats that can win it. */
internal data class Pot(val amount: Int, val eligible: List<Int>)

/**
 * The main pot and the side pots (brief "Side pots"): a seat that is all-in can win only what
 * it matched from each other seat; the rest goes into side pots in order of all-in size.
 */
internal object PokerPots {
    /**
     * The pots from what every seat put in ([HandPlayer.committed]). Each distinct amount put in
     * by a live seat closes one pot: it holds, from every seat (folded ones too), the chips
     * between the previous level and this one, and the live seats that reached this level can
     * win it. The main pot comes first.
     */
    fun build(players: List<HandPlayer>): List<Pot> {
        val levels = players.filter { it.live && it.committed > 0 }.map { it.committed }.distinct().sorted()
        val pots = ArrayList<Pot>(levels.size)
        var previous = 0
        for (level in levels) {
            val amount = players.sumOf { (it.committed - previous).coerceIn(0, level - previous) }
            val eligible = players.filter { it.live && it.committed >= level }.map { it.seat }
            pots += Pot(amount, eligible)
            previous = level
        }
        // Chips above every live seat's level (only possible from a folded seat) join the last pot.
        val rest = players.sumOf { (it.committed - previous).coerceAtLeast(0) }
        if (rest > 0) {
            if (pots.isEmpty()) {
                pots += Pot(rest, players.filter { it.live }.map { it.seat })
            } else {
                val last = pots.removeAt(pots.lastIndex)
                pots += last.copy(amount = last.amount + rest)
            }
        }
        return pots
    }

    /**
     * Splits [amount] among [winners] (seat indices) equally; each odd chip goes to the next
     * winner clockwise from the seat left of [button]. The shares are in the order of [winners].
     */
    fun split(amount: Int, winners: List<Int>, button: Int, seatCount: Int): List<Int> {
        require(winners.isNotEmpty())
        val base = amount / winners.size
        var odd = amount - base * winners.size
        val shares = IntArray(winners.size) { base }
        val byPosition = winners.indices.sortedBy { (winners[it] - button - 1).mod(seatCount) }
        for (index in byPosition) {
            if (odd == 0) break
            shares[index]++
            odd--
        }
        return shares.toList()
    }
}
