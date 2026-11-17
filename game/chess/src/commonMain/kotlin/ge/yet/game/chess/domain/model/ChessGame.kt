package ge.yet.game.chess.domain.model

import ge.yet.game.chess.ai.ChessAiLevel
import ge.yet.game.chess.domain.rules.ChessColor
import ge.yet.game.chess.domain.rules.ChessMove
import ge.yet.game.chess.domain.rules.ChessOutcome
import ge.yet.game.chess.domain.rules.ChessPiece
import ge.yet.game.chess.domain.rules.ChessPieceType
import ge.yet.game.chess.domain.rules.ChessRules
import ge.yet.game.chess.domain.rules.ChessSquare

/** AI or two players on one device. Nothing rotates in two-player mode. */
internal enum class ChessMode { AI, TWO_PLAYERS }

/** The colour choice on the new-game sheet; [RANDOM] is resolved when the game starts. */
internal enum class ChessSideChoice { WHITE, BLACK, RANDOM }

/** How a game is set up. [humanColor] matters only in [ChessMode.AI]. */
internal data class ChessSetup(
    val mode: ChessMode = ChessMode.AI,
    val level: ChessAiLevel = ChessAiLevel.CASUAL,
    val humanColor: ChessColor = ChessColor.WHITE,
) {
    fun isHuman(color: ChessColor): Boolean = mode == ChessMode.TWO_PLAYERS || color == humanColor
    val aiColor: ChessColor? get() = if (mode == ChessMode.AI) humanColor.opposite else null
}

/** How a game ended: a rules outcome or a resignation (AI mode only). */
internal sealed interface ChessEnd {
    data class ByRule(val outcome: ChessOutcome) : ChessEnd
    data class Resigned(val loser: ChessColor) : ChessEnd

    val winner: ChessColor?
        get() = when (this) {
            is ByRule -> (outcome as? ChessOutcome.Checkmate)?.winner
            is Resigned -> loser.opposite
        }
}

/**
 * The persistent record of one game: everything needed to rebuild it.
 * Positions are always derived by replaying [sans] from [startFen].
 */
internal data class ChessRecord(
    val gameId: Long,
    val setup: ChessSetup,
    val startFen: String = ChessRules.START_FEN,
    val sans: List<String> = emptyList(),
    val hintsUsed: Int = 0,
    val resignedBy: ChessColor? = null,
)

/** One ply as shown in the move list. */
internal data class ChessPly(
    val index: Int,
    val move: ChessMove,
    val san: String,
    val color: ChessColor,
    val piece: ChessPiece,
    val captured: ChessPiece?,
    /** The rook's own move when this ply is a castle. */
    val castleRook: ChessMove?,
    val enPassant: Boolean = false,
)

/** An immutable view of the current game, built from [ChessRules] after every change. */
internal data class ChessPosition(
    val record: ChessRecord,
    val pieces: List<ChessPiece?>,
    val sideToMove: ChessColor,
    val inCheck: Boolean,
    val checkedKing: Int?,
    val plies: List<ChessPly>,
    val end: ChessEnd?,
    /** Pieces each side has captured, in capture order. */
    val capturedByWhite: List<ChessPiece>,
    val capturedByBlack: List<ChessPiece>,
) {
    val setup: ChessSetup get() = record.setup
    val isOver: Boolean get() = end != null
    val lastPly: ChessPly? get() = plies.lastOrNull()

    /** Material balance from White's side, in pawns (P1 N3 B3 R5 Q9). */
    val materialBalance: Int
        get() = capturedByWhite.sumOf { pawns(it.type) } - capturedByBlack.sumOf { pawns(it.type) }

    /** The side whose move it is a human's turn. */
    val humanToMove: Boolean get() = !isOver && setup.isHuman(sideToMove)

    companion object {
        fun pawns(type: ChessPieceType): Int = when (type) {
            ChessPieceType.PAWN -> 1
            ChessPieceType.KNIGHT, ChessPieceType.BISHOP -> 3
            ChessPieceType.ROOK -> 5
            ChessPieceType.QUEEN -> 9
            ChessPieceType.KING -> 0
        }

        /** Rebuilds the view from a replayed [rules] and its [record]. */
        fun of(record: ChessRecord, rules: ChessRules): ChessPosition {
            val replay = ChessRules.fromFen(record.startFen)
            val plies = ArrayList<ChessPly>(rules.moves.size)
            val byWhite = ArrayList<ChessPiece>()
            val byBlack = ArrayList<ChessPiece>()
            rules.moves.forEachIndexed { index, move ->
                val piece = requireNotNull(replay.pieceAt(move.from)) { "no piece on ${ChessSquare.name(move.from)}" }
                val captured = replay.capturedBy(move)
                val rook = if (replay.isCastle(move)) castleRook(move) else null
                val san = record.sans.getOrNull(index) ?: replay.toSan(move)
                plies += ChessPly(index, move, san, piece.color, piece, captured, rook, replay.isEnPassant(move))
                if (captured != null) {
                    if (piece.color == ChessColor.WHITE) byWhite += captured else byBlack += captured
                }
                replay.playUnchecked(move)
            }
            val pieces = List(64) { rules.pieceAt(it) }
            val inCheck = rules.isCheck
            val king = if (inCheck) {
                pieces.indexOfFirst { it == ChessPiece.of(rules.sideToMove, ChessPieceType.KING) }.takeIf { it >= 0 }
            } else {
                null
            }
            val end = record.resignedBy?.let { ChessEnd.Resigned(it) }
                ?: rules.outcome()?.let { ChessEnd.ByRule(it) }
            return ChessPosition(
                record = record,
                pieces = pieces,
                sideToMove = rules.sideToMove,
                inCheck = inCheck,
                checkedKing = king,
                plies = plies,
                end = end,
                capturedByWhite = byWhite,
                capturedByBlack = byBlack,
            )
        }

        /** The rook's move for a castling king move. */
        fun castleRook(king: ChessMove): ChessMove {
            val rank = ChessSquare.rank(king.from)
            return if (ChessSquare.file(king.to) == 6) {
                ChessMove(ChessSquare.of(7, rank), ChessSquare.of(5, rank))
            } else {
                ChessMove(ChessSquare.of(0, rank), ChessSquare.of(3, rank))
            }
        }
    }
}
