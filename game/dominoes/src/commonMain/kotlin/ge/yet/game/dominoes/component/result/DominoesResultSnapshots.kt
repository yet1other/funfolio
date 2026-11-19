package ge.yet.game.dominoes.component.result

import ge.yet.game.dominoes.domain.model.DominoesRecord
import ge.yet.game.dominoes.domain.model.RoundEndKind
import kotlinx.serialization.Serializable

/**
 * Everything the round result panel shows; kept in the Decompose configuration. Seats are in
 * seat order (0 is the player). "Kip 12 · Mo 4 · Ada 7 → +23" is [pipsLeft] of the losers and
 * [points].
 */
@Serializable
internal data class DominoesRoundSnapshot(
    val matchId: Long,
    val round: Int,
    /** True for a domino, false for a block. */
    val domino: Boolean,
    /** Null after a tied block (no score). */
    val winner: Int?,
    val points: Int,
    val pipsLeft: List<Int>,
    /** The match scores after this round. */
    val scores: List<Int>,
) {
    val playerWon: Boolean get() = winner == DominoesRecord.HUMAN

    companion object {
        fun from(record: DominoesRecord): DominoesRoundSnapshot? {
            val result = record.round.result ?: return null
            return DominoesRoundSnapshot(
                matchId = record.matchId,
                round = record.round.number,
                domino = result.kind == RoundEndKind.DOMINO,
                winner = result.winner,
                points = result.points,
                pipsLeft = result.pipsLeft,
                scores = record.match.scores,
            )
        }
    }
}

/** Everything the match result panel shows; kept in the Decompose configuration. */
@Serializable
internal data class DominoesMatchSnapshot(
    val matchId: Long,
    val winner: Int,
    val scores: List<Int>,
    val level: Int,
    /** The level beaten for the first time, for the stamp-only new-best sequence. */
    val newBestLevel: Int?,
) {
    val playerWon: Boolean get() = winner == DominoesRecord.HUMAN

    companion object {
        fun from(record: DominoesRecord, newBestLevel: Int?): DominoesMatchSnapshot? {
            val result = record.match.result ?: return null
            return DominoesMatchSnapshot(
                matchId = record.matchId,
                winner = result.winner,
                scores = result.scores,
                level = record.setup.level.number,
                newBestLevel = newBestLevel,
            )
        }
    }
}
