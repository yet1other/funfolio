package ge.yet.game.chess.data

import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import ge.yet.game.chess.ai.ChessAiLevel
import ge.yet.game.chess.domain.model.ChessRecord
import ge.yet.game.chess.domain.repository.ChessRepository
import ge.yet.game.chess.domain.repository.ChessRestored
import ge.yet.game.miniapp.metro.MiniAppSessionScope

/** Session-only storage until the persistent repository lands. */
@SingleIn(MiniAppSessionScope::class)
internal class InMemoryChessRepository @Inject constructor() : ChessRepository {
    private var record: ChessRecord? = null
    private var level: ChessAiLevel? = null
    private var beaten: Set<Int> = emptySet()
    private var tutorialSeen = false

    override suspend fun load() = ChessRestored(record, corrupt = false, lastLevel = level, levelsBeaten = beaten, tutorialSeen = tutorialSeen)
    override suspend fun saveGame(record: ChessRecord) { this.record = record }
    override suspend fun saveLastLevel(level: ChessAiLevel) { this.level = level }
    override suspend fun saveLevelsBeaten(levels: Set<Int>) { beaten = levels }
    override suspend fun markTutorialSeen() { tutorialSeen = true }
}
