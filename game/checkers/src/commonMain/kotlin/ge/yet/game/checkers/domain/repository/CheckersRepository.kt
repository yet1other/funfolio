package ge.yet.game.checkers.domain.repository

import ge.yet.game.checkers.ai.CheckersAiLevel
import ge.yet.game.checkers.domain.model.CheckersRecord

internal data class CheckersRestored(
    val record: CheckersRecord?,
    /** A saved game existed but could not be read; the one-line note is shown. */
    val corrupt: Boolean,
    val lastLevel: CheckersAiLevel?,
    val levelsBeaten: Set<Int>,
    val tutorialSeen: Boolean,
)

/** Checkers persistence through `MiniAppSessionContext.storage`; every call is best effort. */
internal interface CheckersRepository {
    suspend fun load(): CheckersRestored
    suspend fun saveGame(record: CheckersRecord)
    suspend fun saveLastLevel(level: CheckersAiLevel)
    suspend fun saveLevelsBeaten(levels: Set<Int>)
    suspend fun markTutorialSeen()
}
