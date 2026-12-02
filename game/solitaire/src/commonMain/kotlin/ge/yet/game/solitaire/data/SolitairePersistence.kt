package ge.yet.game.solitaire.data

import dev.zacsweers.metro.Inject
import ge.yet.game.miniapp.api.MiniAppStorage
import ge.yet.game.solitaire.domain.model.DrawMode
import ge.yet.game.solitaire.domain.model.SolitaireState
import ge.yet.game.solitaire.domain.repository.SolitaireRepository
import ge.yet.game.solitaire.domain.repository.SolitaireRestored
import kotlinx.coroutines.CancellationException

internal const val SNAPSHOT_KEY: String = "deal_snapshot"
internal const val BEST_DRAW1_KEY: String = "best_score_draw1"
internal const val BEST_DRAW3_KEY: String = "best_score_draw3"
internal const val CURSOR_DRAW1_KEY: String = "used_seed_cursor_draw1"
internal const val CURSOR_DRAW3_KEY: String = "used_seed_cursor_draw3"
internal const val FOUR_COLOUR_KEY: String = "four_colour"
internal const val TUTORIAL_SEEN_KEY: String = "tutorial_seen"

/** No best score yet: a best score is never negative. */
private const val NO_BEST = -1

/** Solitaire persistence on the session's namespaced [MiniAppStorage]; every read and write is best effort. */
@Inject
internal class SolitairePersistence(
    private val storage: MiniAppStorage,
) : SolitaireRepository {
    override suspend fun load(): SolitaireRestored {
        var corrupt = false
        val game = try {
            storage.readSnapshot(SNAPSHOT_KEY, SolitaireSnapshotSpec)?.let { payload ->
                SolitaireSchemas.toDomain(payload).getOrElse {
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
        return SolitaireRestored(
            game = game,
            corrupt = corrupt,
            bestDraw1 = safely(null) { storage.getInt(BEST_DRAW1_KEY, NO_BEST).takeIf { it >= 0 } },
            bestDraw3 = safely(null) { storage.getInt(BEST_DRAW3_KEY, NO_BEST).takeIf { it >= 0 } },
            cursorDraw1 = safely(0) { storage.getInt(CURSOR_DRAW1_KEY, 0).coerceAtLeast(0) },
            cursorDraw3 = safely(0) { storage.getInt(CURSOR_DRAW3_KEY, 0).coerceAtLeast(0) },
            fourColour = safely(false) { storage.getBoolean(FOUR_COLOUR_KEY, false) },
            tutorialSeen = safely(false) { storage.getBoolean(TUTORIAL_SEEN_KEY, false) },
        )
    }

    override suspend fun saveGame(game: SolitaireState) {
        safely(Unit) { storage.writeSnapshot(SNAPSHOT_KEY, SolitaireSnapshotV1.from(game), SolitaireSnapshotSpec) }
    }

    override suspend fun saveBest(mode: DrawMode, score: Int) {
        safely(Unit) { storage.putInt(if (mode == DrawMode.DRAW_1) BEST_DRAW1_KEY else BEST_DRAW3_KEY, score) }
    }

    override suspend fun saveCursor(mode: DrawMode, cursor: Int) {
        safely(Unit) { storage.putInt(if (mode == DrawMode.DRAW_1) CURSOR_DRAW1_KEY else CURSOR_DRAW3_KEY, cursor) }
    }

    override suspend fun saveFourColour(enabled: Boolean) {
        safely(Unit) { storage.putBoolean(FOUR_COLOUR_KEY, enabled) }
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
}
