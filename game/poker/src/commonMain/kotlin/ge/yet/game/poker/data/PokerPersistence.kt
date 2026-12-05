package ge.yet.game.poker.data

import dev.zacsweers.metro.Inject
import ge.yet.game.miniapp.api.MiniAppStorage
import ge.yet.game.poker.ai.PokerAiLevel
import ge.yet.game.poker.domain.model.PokerRecord
import ge.yet.game.poker.domain.repository.PokerRepository
import ge.yet.game.poker.domain.repository.PokerRestored
import kotlinx.coroutines.CancellationException

internal const val SNAPSHOT_KEY: String = "table_snapshot"
internal const val BEST_STACK_KEY: String = "best_stack"
internal const val LEVELS_BEATEN_KEY: String = "levels_beaten"
internal const val TUTORIAL_SEEN_KEY: String = "tutorial_seen"
internal const val FOUR_COLOUR_KEY: String = "four_colour"

/** Poker persistence on the session's namespaced [MiniAppStorage]; every read and write is best effort. */
@Inject
internal class PokerPersistence(
    private val storage: MiniAppStorage,
) : PokerRepository {
    override suspend fun load(): PokerRestored {
        var corrupt = false
        val record = try {
            storage.readSnapshot(SNAPSHOT_KEY, PokerSnapshotSpec)?.let { payload ->
                PokerSchemas.toDomain(payload).getOrElse {
                    corrupt = true
                    null
                }
            }
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            corrupt = true
            null
        }
        return PokerRestored(
            record = record,
            corrupt = corrupt,
            bestStack = safely(0) { storage.getInt(BEST_STACK_KEY, 0).coerceAtLeast(0) },
            levelsBeaten = safely(emptySet()) { decodeLevels(storage.getString(LEVELS_BEATEN_KEY, "")) },
            tutorialSeen = safely(false) { storage.getBoolean(TUTORIAL_SEEN_KEY, false) },
            fourColour = safely(false) { storage.getBoolean(FOUR_COLOUR_KEY, false) },
        )
    }

    override suspend fun saveTable(record: PokerRecord) {
        safely(Unit) { storage.writeSnapshot(SNAPSHOT_KEY, PokerSnapshotV1.from(record), PokerSnapshotSpec) }
    }

    override suspend fun saveBestStack(stack: Int) {
        safely(Unit) { storage.putInt(BEST_STACK_KEY, stack) }
    }

    override suspend fun saveLevelsBeaten(levels: Set<Int>) {
        safely(Unit) { storage.putString(LEVELS_BEATEN_KEY, encodeLevels(levels)) }
    }

    override suspend fun markTutorialSeen() {
        safely(Unit) { storage.putBoolean(TUTORIAL_SEEN_KEY, true) }
    }

    override suspend fun saveFourColour(enabled: Boolean) {
        safely(Unit) { storage.putBoolean(FOUR_COLOUR_KEY, enabled) }
    }

    private suspend fun <T> safely(fallback: T, block: suspend () -> T): T = try {
        block()
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (_: Exception) {
        fallback
    }

    companion object {
        private val LEVELS = PokerAiLevel.entries.map { it.number }

        /** `levels_beaten` is a sorted comma list of level numbers, for example "1,3". */
        fun encodeLevels(levels: Set<Int>): String = levels.filter { it in LEVELS }.sorted().joinToString(",")

        fun decodeLevels(text: String): Set<Int> =
            text.split(',').mapNotNull { it.trim().toIntOrNull() }.filter { it in LEVELS }.toSet()
    }
}
