package ge.yet.game.poker.domain.repository

import ge.yet.game.poker.domain.model.PokerRecord

/** What the session finds in storage at launch. */
internal data class PokerRestored(
    /** The saved table, or null when there is none or it could not be read. */
    val record: PokerRecord?,
    /** True when a saved table existed but was corrupt. */
    val corrupt: Boolean,
    /** Your best stack at any table. */
    val bestStack: Int,
    /** The AI levels you won a table against. */
    val levelsBeaten: Set<Int>,
    val tutorialSeen: Boolean,
    val fourColour: Boolean,
)

/** Poker persistence through `MiniAppSessionContext.storage`. Every call is best effort. */
internal interface PokerRepository {
    suspend fun load(): PokerRestored
    suspend fun saveTable(record: PokerRecord)
    suspend fun saveBestStack(stack: Int)
    suspend fun saveLevelsBeaten(levels: Set<Int>)
    suspend fun markTutorialSeen()
    suspend fun saveFourColour(enabled: Boolean)
}
