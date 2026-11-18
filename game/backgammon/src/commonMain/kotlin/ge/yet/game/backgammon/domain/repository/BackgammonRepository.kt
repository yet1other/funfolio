package ge.yet.game.backgammon.domain.repository

import ge.yet.game.backgammon.ai.BackgammonAiLevel
import ge.yet.game.backgammon.domain.model.BackgammonRecord

/** What the session finds in storage at launch. */
internal data class BackgammonRestored(
    /** The saved game, or null when there is none or it could not be read. */
    val record: BackgammonRecord?,
    /** True when a saved game existed but was corrupt. */
    val corrupt: Boolean,
    val lastLevel: BackgammonAiLevel?,
    val levelsBeaten: Set<Int>,
    val tutorialSeen: Boolean,
)

/** Backgammon persistence through `MiniAppSessionContext.storage`. Every call is best effort. */
internal interface BackgammonRepository {
    suspend fun load(): BackgammonRestored
    suspend fun saveGame(record: BackgammonRecord)
    suspend fun saveLastLevel(level: BackgammonAiLevel)
    suspend fun saveLevelsBeaten(levels: Set<Int>)
    suspend fun markTutorialSeen()
}
