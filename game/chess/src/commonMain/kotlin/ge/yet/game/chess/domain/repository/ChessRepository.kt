package ge.yet.game.chess.domain.repository

import ge.yet.game.chess.ai.ChessAiLevel
import ge.yet.game.chess.domain.model.ChessRecord

/** What the session finds in storage at launch. */
internal data class ChessRestored(
    /** The saved game, or null when there is none or it could not be read. */
    val record: ChessRecord?,
    /** True when a saved game existed but was corrupt; the brief's one-line note is shown. */
    val corrupt: Boolean,
    val lastLevel: ChessAiLevel?,
    val levelsBeaten: Set<Int>,
    val tutorialSeen: Boolean,
)

/** Chess persistence through `MiniAppSessionContext.storage`. Every call is best effort. */
internal interface ChessRepository {
    suspend fun load(): ChessRestored
    suspend fun saveGame(record: ChessRecord)
    suspend fun saveLastLevel(level: ChessAiLevel)
    suspend fun saveLevelsBeaten(levels: Set<Int>)
    suspend fun markTutorialSeen()
}
