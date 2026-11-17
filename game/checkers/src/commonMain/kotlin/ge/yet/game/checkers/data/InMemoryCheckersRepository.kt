package ge.yet.game.checkers.data

import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import ge.yet.game.checkers.ai.CheckersAiLevel
import ge.yet.game.checkers.domain.model.CheckersRecord
import ge.yet.game.checkers.domain.repository.CheckersRepository
import ge.yet.game.checkers.domain.repository.CheckersRestored
import ge.yet.game.miniapp.metro.MiniAppSessionScope

/** Session-only storage until the persistent repository lands. */
@Inject
@SingleIn(MiniAppSessionScope::class)
internal class InMemoryCheckersRepository : CheckersRepository {
    private var record: CheckersRecord? = null
    private var level: CheckersAiLevel? = null
    private var beaten: Set<Int> = emptySet()
    private var tutorialSeen = false

    override suspend fun load() = CheckersRestored(record, corrupt = false, lastLevel = level, levelsBeaten = beaten, tutorialSeen = tutorialSeen)
    override suspend fun saveGame(record: CheckersRecord) { this.record = record }
    override suspend fun saveLastLevel(level: CheckersAiLevel) { this.level = level }
    override suspend fun saveLevelsBeaten(levels: Set<Int>) { beaten = levels }
    override suspend fun markTutorialSeen() { tutorialSeen = true }
}
