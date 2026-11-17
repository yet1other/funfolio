package ge.yet.game.chess.component.result

import ge.yet.game.chess.domain.model.ChessEnd
import ge.yet.game.chess.domain.model.ChessMode
import ge.yet.game.chess.domain.model.ChessPosition
import ge.yet.game.chess.domain.rules.ChessColor
import ge.yet.game.chess.domain.rules.ChessOutcome
import kotlinx.serialization.Serializable

/** Why the game ended, as the result panel names it. */
@Serializable
internal enum class ChessResultKind { CHECKMATE, STALEMATE, REPETITION, FIFTY_MOVES, INSUFFICIENT_MATERIAL, RESIGNED }

/** Everything the result panel shows; kept in the Decompose configuration. */
@Serializable
internal data class ChessResultSnapshot(
    val gameId: Long,
    val kind: ChessResultKind,
    /** True for White, false for Black, null for a draw. */
    val whiteWon: Boolean?,
    /** Full moves played (a move is a White ply and a Black ply). */
    val moves: Int,
    val vsAi: Boolean,
    /** In AI mode: did the player win. */
    val playerWon: Boolean,
    val aiLevel: Int,
    val hintsUsed: Int,
    /** The level beaten for the first time, for the new-best stamp. */
    val newBestLevel: Int?,
) {
    val isDraw: Boolean get() = whiteWon == null

    companion object {
        fun from(position: ChessPosition, newBestLevel: Int?): ChessResultSnapshot? {
            val end = position.end ?: return null
            val kind = when (end) {
                is ChessEnd.Resigned -> ChessResultKind.RESIGNED
                is ChessEnd.ByRule -> when (end.outcome) {
                    is ChessOutcome.Checkmate -> ChessResultKind.CHECKMATE
                    ChessOutcome.Stalemate -> ChessResultKind.STALEMATE
                    ChessOutcome.ThreefoldRepetition -> ChessResultKind.REPETITION
                    ChessOutcome.FiftyMoveRule -> ChessResultKind.FIFTY_MOVES
                    ChessOutcome.InsufficientMaterial -> ChessResultKind.INSUFFICIENT_MATERIAL
                }
            }
            val winner = end.winner
            val setup = position.setup
            return ChessResultSnapshot(
                gameId = position.record.gameId,
                kind = kind,
                whiteWon = winner?.let { it == ChessColor.WHITE },
                moves = (position.plies.size + 1) / 2,
                vsAi = setup.mode == ChessMode.AI,
                playerWon = setup.mode == ChessMode.AI && winner == setup.humanColor,
                aiLevel = setup.level.number,
                hintsUsed = position.record.hintsUsed,
                newBestLevel = newBestLevel,
            )
        }
    }
}
