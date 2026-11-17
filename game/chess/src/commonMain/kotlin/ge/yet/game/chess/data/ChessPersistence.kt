package ge.yet.game.chess.data

import dev.zacsweers.metro.Inject
import ge.yet.game.chess.ai.ChessAiLevel
import ge.yet.game.chess.domain.model.ChessRecord
import ge.yet.game.chess.domain.repository.ChessRepository
import ge.yet.game.chess.domain.repository.ChessRestored
import ge.yet.game.miniapp.api.MiniAppStorage
import kotlinx.coroutines.CancellationException

internal const val SNAPSHOT_KEY: String = "game_snapshot"
internal const val AI_LEVEL_LAST_KEY: String = "ai_level_last"
internal const val LEVELS_BEATEN_KEY: String = "levels_beaten"
internal const val TUTORIAL_SEEN_KEY: String = "tutorial_seen"

/** Chess persistence on the session's namespaced [MiniAppStorage]; every read and write is best effort. */
@Inject
internal class ChessPersistence(
    private val storage: MiniAppStorage,
) : ChessRepository {
    override suspend fun load(): ChessRestored {
        var corrupt = false
        val record = try {
            storage.readSnapshot(SNAPSHOT_KEY, ChessSnapshotSpec)?.let { payload ->
                ChessSchemas.toDomain(payload).getOrElse {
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
        return ChessRestored(
            record = record,
            corrupt = corrupt,
            lastLevel = safely(null) { ChessAiLevel.ofNumber(storage.getInt(AI_LEVEL_LAST_KEY, 0)) },
            levelsBeaten = safely(emptySet()) { decodeLevels(storage.getString(LEVELS_BEATEN_KEY, "")) },
            tutorialSeen = safely(false) { storage.getBoolean(TUTORIAL_SEEN_KEY, false) },
        )
    }

    override suspend fun saveGame(record: ChessRecord) {
        safely(Unit) { storage.writeSnapshot(SNAPSHOT_KEY, ChessSnapshotV1.from(record), ChessSnapshotSpec) }
    }

    override suspend fun saveLastLevel(level: ChessAiLevel) {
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
