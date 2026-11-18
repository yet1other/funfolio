package ge.yet.game.backgammon.data

import dev.zacsweers.metro.Inject
import ge.yet.game.backgammon.ai.BackgammonAiLevel
import ge.yet.game.backgammon.domain.model.BackgammonRecord
import ge.yet.game.backgammon.domain.repository.BackgammonRepository
import ge.yet.game.backgammon.domain.repository.BackgammonRestored
import ge.yet.game.miniapp.api.MiniAppStorage
import kotlinx.coroutines.CancellationException

internal const val SNAPSHOT_KEY: String = "game_snapshot"
internal const val AI_LEVEL_LAST_KEY: String = "ai_level_last"
internal const val LEVELS_BEATEN_KEY: String = "levels_beaten"
internal const val TUTORIAL_SEEN_KEY: String = "tutorial_seen"

/** Backgammon persistence on the session's namespaced [MiniAppStorage]; every read and write is best effort. */
@Inject
internal class BackgammonPersistence(
    private val storage: MiniAppStorage,
) : BackgammonRepository {
    override suspend fun load(): BackgammonRestored {
        var corrupt = false
        val record = try {
            storage.readSnapshot(SNAPSHOT_KEY, BackgammonSnapshotSpec)?.let { payload ->
                BackgammonSchemas.toDomain(payload).getOrElse {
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
        return BackgammonRestored(
            record = record,
            corrupt = corrupt,
            lastLevel = safely(null) { BackgammonAiLevel.ofNumber(storage.getInt(AI_LEVEL_LAST_KEY, 0)) },
            levelsBeaten = safely(emptySet()) { decodeLevels(storage.getString(LEVELS_BEATEN_KEY, "")) },
            tutorialSeen = safely(false) { storage.getBoolean(TUTORIAL_SEEN_KEY, false) },
        )
    }

    override suspend fun saveGame(record: BackgammonRecord) {
        safely(Unit) { storage.writeSnapshot(SNAPSHOT_KEY, BackgammonSnapshotV1.from(record), BackgammonSnapshotSpec) }
    }

    override suspend fun saveLastLevel(level: BackgammonAiLevel) {
        safely(Unit) { storage.putInt(AI_LEVEL_LAST_KEY, level.number) }
    }

    override suspend fun saveLevelsBeaten(levels: Set<Int>) {
        safely(Unit) { storage.putString(LEVELS_BEATEN_KEY, encodeLevels(levels)) }
    }

    override suspend fun markTutorialSeen() {
        safely(Unit) { storage.putBoolean(TUTORIAL_SEEN_KEY, true) }
    }

    private suspend fun <T> safely(fallback: T, block: suspend () -> T): T = try {
        block()
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (_: Exception) {
        fallback
    }

    companion object {
        /** `levels_beaten` is a sorted comma list of level numbers, for example "1,3". */
        fun encodeLevels(levels: Set<Int>): String = levels.filter { it in 1..5 }.sorted().joinToString(",")

        fun decodeLevels(text: String): Set<Int> =
            text.split(',').mapNotNull { it.trim().toIntOrNull() }.filter { it in 1..5 }.toSet()
    }
}
