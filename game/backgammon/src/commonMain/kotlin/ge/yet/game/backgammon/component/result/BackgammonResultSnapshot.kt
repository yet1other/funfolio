package ge.yet.game.backgammon.component.result

import ge.yet.game.backgammon.domain.model.BackgammonMode
import ge.yet.game.backgammon.domain.model.BackgammonRecord
import ge.yet.game.backgammon.domain.model.BackgammonSide
import ge.yet.game.backgammon.domain.model.BackgammonWinKind
import kotlinx.serialization.Serializable

/** Everything the result panel shows; kept in the Decompose configuration. */
@Serializable
internal data class BackgammonResultSnapshot(
    val gameId: Long,
    val whiteWon: Boolean,
    /** Single, gammon or backgammon. */
    val kind: BackgammonWinKind,
    val points: Int,
    val resigned: Boolean,
    val vsAi: Boolean,
    /** In AI mode: did the player win. */
    val playerWon: Boolean,
    val aiLevel: Int,
    /** The level beaten for the first time, for the stamp-only new-best sequence. */
    val newBestLevel: Int?,
) {
    companion object {
        fun from(record: BackgammonRecord, newBestLevel: Int?): BackgammonResultSnapshot? {
            val result = record.game.result ?: return null
            val vsAi = record.setup.mode == BackgammonMode.AI
            return BackgammonResultSnapshot(
                gameId = record.gameId,
                whiteWon = result.winner == BackgammonSide.WHITE,
                kind = result.kind,
                points = result.points,
                resigned = result.resigned,
                vsAi = vsAi,
                playerWon = vsAi && result.winner == record.setup.humanSide,
                aiLevel = record.setup.level.number,
                newBestLevel = newBestLevel,
            )
        }
    }
}
