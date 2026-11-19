package ge.yet.game.dominoes.domain.repository

import ge.yet.game.dominoes.domain.model.DominoesRecord

/** What the session finds in storage at launch. */
internal data class DominoesRestored(
    /** The saved match, or null when there is none or it could not be read. */
    val record: DominoesRecord?,
    /** True when a saved match existed but was corrupt. */
    val corrupt: Boolean,
    val levelsBeaten: Set<Int>,
    val tutorialSeen: Boolean,
)

/** Dominoes persistence through `MiniAppSessionContext.storage`. Every call is best effort. */
internal interface DominoesRepository {
    suspend fun load(): DominoesRestored
    suspend fun saveMatch(record: DominoesRecord)
    suspend fun saveLevelsBeaten(levels: Set<Int>)
    suspend fun markTutorialSeen()
}
