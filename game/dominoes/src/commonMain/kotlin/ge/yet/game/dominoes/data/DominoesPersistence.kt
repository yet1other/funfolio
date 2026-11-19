package ge.yet.game.dominoes.data

import dev.zacsweers.metro.Inject
import ge.yet.game.dominoes.domain.model.DominoesRecord
import ge.yet.game.dominoes.domain.repository.DominoesRepository
import ge.yet.game.dominoes.domain.repository.DominoesRestored
import ge.yet.game.miniapp.api.MiniAppStorage
import kotlinx.coroutines.CancellationException

internal const val SNAPSHOT_KEY: String = "match_snapshot"
internal const val LEVELS_BEATEN_KEY: String = "levels_beaten"
internal const val TUTORIAL_SEEN_KEY: String = "tutorial_seen"

/** Dominoes persistence on the session's namespaced [MiniAppStorage]; every read and write is best effort. */
@Inject
internal class DominoesPersistence(
    private val storage: MiniAppStorage,
) : DominoesRepository {
    override suspend fun load(): DominoesRestored {
        var corrupt = false
        val record = try {
            storage.readSnapshot(SNAPSHOT_KEY, DominoesSnapshotSpec)?.let { payload ->
                DominoesSchemas.toDomain(payload).getOrElse {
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
        return DominoesRestored(
            record = record,
            corrupt = corrupt,
            levelsBeaten = safely(emptySet()) { decodeLevels(storage.getString(LEVELS_BEATEN_KEY, "")) },
            tutorialSeen = safely(false) { storage.getBoolean(TUTORIAL_SEEN_KEY, false) },
        )
    }

    override suspend fun saveMatch(record: DominoesRecord) {
        safely(Unit) { storage.writeSnapshot(SNAPSHOT_KEY, DominoesSnapshotV1.from(record), DominoesSnapshotSpec) }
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
