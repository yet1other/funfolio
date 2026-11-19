package ge.yet.game.dominoes.data

import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import ge.yet.game.dominoes.domain.model.DominoesRecord
import ge.yet.game.dominoes.domain.repository.DominoesRepository
import ge.yet.game.dominoes.domain.repository.DominoesRestored
import ge.yet.game.miniapp.metro.MiniAppSessionScope

/** Keeps the match for the session only, until the storage-backed repository replaces it. */
@Inject
@SingleIn(MiniAppSessionScope::class)
internal class InMemoryDominoesRepository : DominoesRepository {
    private var record: DominoesRecord? = null
    private var levels: Set<Int> = emptySet()
    private var tutorial = false

    override suspend fun load() = DominoesRestored(record, corrupt = false, levelsBeaten = levels, tutorialSeen = tutorial)
    override suspend fun saveMatch(record: DominoesRecord) { this.record = record }
    override suspend fun saveLevelsBeaten(levels: Set<Int>) { this.levels = levels }
    override suspend fun markTutorialSeen() { tutorial = true }
}
