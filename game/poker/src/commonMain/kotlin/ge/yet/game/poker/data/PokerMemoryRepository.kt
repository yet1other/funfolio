package ge.yet.game.poker.data

import dev.zacsweers.metro.Inject
import ge.yet.game.poker.domain.model.PokerRecord
import ge.yet.game.poker.domain.repository.PokerRepository
import ge.yet.game.poker.domain.repository.PokerRestored

/** Keeps the table for this session only, until the storage-backed persistence lands. */
@Inject
internal class PokerMemoryRepository : PokerRepository {
    private var record: PokerRecord? = null
    private var bestStack = 0
    private var levels = emptySet<Int>()
    private var tutorialSeen = false
    private var fourColour = false

    override suspend fun load() = PokerRestored(record, corrupt = false, bestStack, levels, tutorialSeen, fourColour)
    override suspend fun saveTable(record: PokerRecord) { this.record = record }
    override suspend fun saveBestStack(stack: Int) { bestStack = stack }
    override suspend fun saveLevelsBeaten(levels: Set<Int>) { this.levels = levels }
    override suspend fun markTutorialSeen() { tutorialSeen = true }
    override suspend fun saveFourColour(enabled: Boolean) { fourColour = enabled }
}
