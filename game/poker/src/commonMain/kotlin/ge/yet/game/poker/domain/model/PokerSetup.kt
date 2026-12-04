package ge.yet.game.poker.domain.model

import ge.yet.game.poker.ai.PokerAiLevel

/** The new-table choice: [seats] in all (you and 1–5 AI players), every AI at one [level]. */
internal data class PokerSetup(val seats: Int, val level: PokerAiLevel) {
    init {
        require(seats in MIN_SEATS..MAX_SEATS) { "seats $seats" }
    }

    companion object {
        const val MIN_SEATS: Int = 2
        const val MAX_SEATS: Int = 6
        const val SMALL_BLIND: Int = 10
        const val BIG_BLIND: Int = 20
        const val STARTING_STACK: Int = 2_000
    }
}

/** How a table ended for you. */
internal enum class TableEnd {
    /** You have no chips. */
    BUST,

    /** You are the last seat with chips. */
    WON,

    /** You left the table. */
    LEFT,
}

/**
 * A table in play: its id in this install, the setup, the seed it was dealt from, the table, the
 * session stats and, once it is over, how it ended.
 */
internal data class PokerRecord(
    val tableId: Long,
    val setup: PokerSetup,
    val seed: Long,
    val table: PokerTable,
    /** Your largest stack at this table (it starts at the starting stack). */
    val bestStack: Int,
    /** Your all-time best stack when this table started (for the new-best sequence at its end). */
    val bestBefore: Int = 0,
    val end: TableEnd? = null,
) {
    val hand: PokerHand? get() = table.hand

    /** Your stack now (the chips behind while a hand runs). */
    val humanStack: Int get() = table.hand?.takeIf { !it.isComplete }?.player(HUMAN)?.stack ?: table.seats[HUMAN].stack

    companion object {
        /** Your seat. */
        const val HUMAN: Int = 0
    }
}
