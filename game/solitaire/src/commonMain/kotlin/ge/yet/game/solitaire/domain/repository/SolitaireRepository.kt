package ge.yet.game.solitaire.domain.repository

import ge.yet.game.solitaire.domain.model.DrawMode
import ge.yet.game.solitaire.domain.model.SolitaireState

/** What the session finds in storage at launch. */
internal data class SolitaireRestored(
    /** The saved deal, or null when there is none or it could not be read. */
    val game: SolitaireState?,
    /** True when a saved deal existed but was corrupt. */
    val corrupt: Boolean = false,
    val bestDraw1: Int? = null,
    val bestDraw3: Int? = null,
    val cursorDraw1: Int = 0,
    val cursorDraw3: Int = 0,
    val fourColour: Boolean = false,
    val tutorialSeen: Boolean = false,
)

/** Solitaire persistence through `MiniAppSessionContext.storage`. Every call is best effort. */
internal interface SolitaireRepository {
    suspend fun load(): SolitaireRestored
    suspend fun saveGame(game: SolitaireState)
    suspend fun saveBest(mode: DrawMode, score: Int)
    suspend fun saveCursor(mode: DrawMode, cursor: Int)
    suspend fun saveFourColour(enabled: Boolean)
    suspend fun markTutorialSeen()
}
