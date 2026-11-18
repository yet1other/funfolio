package ge.yet.game.backgammon.data

import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import ge.yet.game.backgammon.ai.BackgammonAiLevel
import ge.yet.game.backgammon.domain.model.BackgammonRecord
import ge.yet.game.backgammon.domain.repository.BackgammonRepository
import ge.yet.game.backgammon.domain.repository.BackgammonRestored
import ge.yet.game.miniapp.metro.MiniAppSessionScope

/** Session-only storage until the persistent repository lands. */
@Inject
@SingleIn(MiniAppSessionScope::class)
internal class InMemoryBackgammonRepository : BackgammonRepository {
    private var restored = BackgammonRestored(null, corrupt = false, lastLevel = null, levelsBeaten = emptySet(), tutorialSeen = false)

    override suspend fun load(): BackgammonRestored = restored
    override suspend fun saveGame(record: BackgammonRecord) { restored = restored.copy(record = record) }
    override suspend fun saveLastLevel(level: BackgammonAiLevel) { restored = restored.copy(lastLevel = level) }
    override suspend fun saveLevelsBeaten(levels: Set<Int>) { restored = restored.copy(levelsBeaten = levels) }
    override suspend fun markTutorialSeen() { restored = restored.copy(tutorialSeen = true) }
}
