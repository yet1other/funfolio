package ge.yet.game.checkers.component.result

import ge.yet.game.checkers.domain.model.CheckersEnd
import ge.yet.game.checkers.domain.model.CheckersMode
import ge.yet.game.checkers.domain.model.CheckersPosition
import ge.yet.game.checkers.domain.rules.CheckersColor
import ge.yet.game.checkers.domain.rules.CheckersOutcome
import kotlinx.serialization.Serializable

/** Why the game ended, as the result panel names it. */
@Serializable
internal enum class CheckersResultKind { NO_PIECES, NO_MOVES, REPETITION, KING_MOVES, RESIGNED }

/** Everything the result panel shows; kept in the Decompose configuration. */
@Serializable
internal data class CheckersResultSnapshot(
    val gameId: Long,
    val kind: CheckersResultKind,
    /** True for White, false for Black, null for a draw. */
    val whiteWon: Boolean?,
    /** Moves played (a White ply and a Black ply are one move). */
    val moves: Int,
    val vsAi: Boolean,
    /** In AI mode: the player won. */
    val playerWon: Boolean,
    val aiLevel: Int,
    val hintsUsed: Int,
    val newBestLevel: Int?,
) {
    val isDraw: Boolean get() = whiteWon == null

    companion object {
        fun from(position: CheckersPosition, newBestLevel: Int?): CheckersResultSnapshot? {
            val end = position.end ?: return null
            val kind = when (end) {
                is CheckersEnd.Resigned -> CheckersResultKind.RESIGNED
                is CheckersEnd.ByRule -> when (val outcome = end.outcome) {
                    is CheckersOutcome.Win -> if (outcome.noPieces) CheckersResultKind.NO_PIECES else CheckersResultKind.NO_MOVES
                    is CheckersOutcome.Draw -> if (outcome.repetition) CheckersResultKind.REPETITION else CheckersResultKind.KING_MOVES
                }
            }
            val winner = end.winner
            val setup = position.setup
            return CheckersResultSnapshot(
                gameId = position.record.gameId,
                kind = kind,
                whiteWon = winner?.let { it == CheckersColor.WHITE },
                moves = (position.plies.size + 1) / 2,
                vsAi = setup.mode == CheckersMode.AI,
                playerWon = setup.mode == CheckersMode.AI && winner == setup.humanColor,
                aiLevel = setup.level.number,
                hintsUsed = position.record.hintsUsed,
                newBestLevel = newBestLevel,
            )
        }
    }
}
