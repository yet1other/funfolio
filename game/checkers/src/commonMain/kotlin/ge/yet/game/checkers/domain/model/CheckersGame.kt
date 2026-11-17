package ge.yet.game.checkers.domain.model

import ge.yet.game.checkers.ai.CheckersAiLevel
import ge.yet.game.checkers.domain.rules.CheckersColor
import ge.yet.game.checkers.domain.rules.CheckersMove
import ge.yet.game.checkers.domain.rules.CheckersOutcome
import ge.yet.game.checkers.domain.rules.CheckersPiece
import ge.yet.game.checkers.domain.rules.CheckersRules

internal enum class CheckersMode { AI, TWO_PLAYERS }

internal enum class CheckersSideChoice { WHITE, BLACK, RANDOM }

internal data class CheckersSetup(
    val mode: CheckersMode = CheckersMode.AI,
    val level: CheckersAiLevel = CheckersAiLevel.CASUAL,
    val humanColor: CheckersColor = CheckersColor.WHITE,
) {
    fun isHuman(color: CheckersColor): Boolean = mode == CheckersMode.TWO_PLAYERS || color == humanColor
    val aiColor: CheckersColor? get() = if (mode == CheckersMode.AI) humanColor.opposite else null
}

/** How a game ended: the rules' outcome or a resignation (AI mode only). */
internal sealed interface CheckersEnd {
    data class ByRule(val outcome: CheckersOutcome) : CheckersEnd
    data class Resigned(val loser: CheckersColor) : CheckersEnd

    val winner: CheckersColor?
        get() = when (this) {
            is ByRule -> (outcome as? CheckersOutcome.Win)?.winner
            is Resigned -> loser.opposite
        }
}

/** The persistent record of one game; positions are replayed from [moves] (algebraic notation). */
internal data class CheckersRecord(
    val gameId: Long,
    val setup: CheckersSetup,
    val startFen: String = CheckersRules.START_FEN,
    val moves: List<String> = emptyList(),
    val hintsUsed: Int = 0,
    val resignedBy: CheckersColor? = null,
)

/** One ply (a step or a whole capture sequence) as shown in the move list. */
internal data class CheckersPly(
    val index: Int,
    val move: CheckersMove,
    val color: CheckersColor,
    val piece: CheckersPiece,
    /** The jumped pieces, in jump order, as they stood before the move. */
    val jumped: List<CheckersPiece>,
)

/** An immutable view of the game, rebuilt after every change. */
internal data class CheckersPosition(
    val record: CheckersRecord,
    val pieces: List<CheckersPiece?>,
    val sideToMove: CheckersColor,
    val plies: List<CheckersPly>,
    val end: CheckersEnd?,
    /** Pieces that must capture now (empty when no capture is possible or the game is over). */
    val mustCapture: Set<Int>,
) {
    val setup: CheckersSetup get() = record.setup
    val isOver: Boolean get() = end != null
    val lastPly: CheckersPly? get() = plies.lastOrNull()
    val humanToMove: Boolean get() = !isOver && setup.isHuman(sideToMove)

    fun count(color: CheckersColor): Int = pieces.count { it?.color == color }

    companion object {
        fun of(record: CheckersRecord, rules: CheckersRules): CheckersPosition {
            val replay = CheckersRules.fromFen(record.startFen)
            val plies = rules.moves.mapIndexed { index, move ->
                val piece = requireNotNull(replay.pieceAt(move.from))
                val jumped = move.captured.mapNotNull { replay.pieceAt(it) }
                replay.doMove(move)
                CheckersPly(index, move, piece.color, piece, jumped)
            }
            val end = record.resignedBy?.let { CheckersEnd.Resigned(it) } ?: rules.outcome()?.let { CheckersEnd.ByRule(it) }
            return CheckersPosition(
                record = record,
                pieces = List(64) { rules.pieceAt(it) },
                sideToMove = rules.sideToMove,
                plies = plies,
                end = end,
                mustCapture = if (end == null) rules.capturingPieces() else emptySet(),
            )
        }
    }
}
