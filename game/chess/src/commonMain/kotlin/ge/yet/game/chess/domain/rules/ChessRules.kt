package ge.yet.game.chess.domain.rules

import ge.yet.game.chess.engine.chesslib.Board
import ge.yet.game.chess.engine.chesslib.Constants
import ge.yet.game.chess.engine.chesslib.Piece
import ge.yet.game.chess.engine.chesslib.PieceType
import ge.yet.game.chess.engine.chesslib.Side
import ge.yet.game.chess.engine.chesslib.Square
import ge.yet.game.chess.engine.chesslib.move.Move
import ge.yet.game.chess.engine.chesslib.move.MoveList

/**
 * The only door into the ported chesslib engine. Everything else in `:game:chess`
 * (store, UI, AI) talks to chess through this class and the plain types in
 * `ChessModel.kt`.
 *
 * A [ChessRules] is a mutable position with its history: [doMove] plays a legal
 * move and [undoMove] takes it back. It is not thread-safe; the AI searches on
 * its own [copy].
 *
 * Rules this adapter adds on top of the port (the port's algorithms are not changed):
 * - threefold repetition counts every earlier position of the game by its Zobrist
 *   key (pieces, side to move, castling rights and a capturable en-passant square);
 * - insufficient material is exactly the brief's list: K v K, K+B v K, K+N v K
 *   and K+B v K+B with bishops on one colour (the port also calls K+N v K+B,
 *   K+N v K+N and K+N+N v K dead, which FIDE does not);
 * - en-passant captures get their `x` in SAN (the port writes "d6" for "exd6").
 */
internal class ChessRules private constructor(
    private val board: Board,
    /** Zobrist keys of every position of the game so far, the current one last. */
    private val keys: MutableList<Long>,
    private val played: MutableList<ChessMove>,
) {
    val sideToMove: ChessColor get() = board.sideToMove.toColor()

    /** Plies played since this object was created or loaded. */
    val plyCount: Int get() = played.size

    val moves: List<ChessMove> get() = played

    /** Plies since the last capture or pawn move (FEN half-move clock). */
    val halfMoveClock: Int get() = board.halfMoveCounter

    /** FEN full-move number. */
    val fullMoveNumber: Int get() = board.moveCounter

    /** The port's Zobrist key of the current position. */
    val zobristKey: Long get() = board.zobristKey

    fun pieceAt(square: Int): ChessPiece? = board.getPiece(Square.squareAt(square)).toChessPiece()

    /** Every legal move for the side to move. */
    fun legalMoves(): List<ChessMove> = board.legalMoves().map { it.toChessMove() }

    fun legalMovesFrom(square: Int): List<ChessMove> = legalMoves().filter { it.from == square }

    /** Legal captures (including en passant and capturing promotions), for quiescence search. */
    fun legalCaptures(): List<ChessMove> = board.legalMoves()
        .filter { isCaptureRaw(it) }
        .map { it.toChessMove() }

    fun isLegal(move: ChessMove): Boolean = legalMoves().contains(move)

    fun isCapture(move: ChessMove): Boolean = isCaptureRaw(move.toRaw())

    /** The piece [move] would capture, or null; the pawn for en passant. */
    fun capturedBy(move: ChessMove): ChessPiece? {
        val target = pieceAt(move.to)
        if (target != null) return target
        return if (isEnPassant(move)) ChessPiece.of(sideToMove.opposite, ChessPieceType.PAWN) else null
    }

    fun isEnPassant(move: ChessMove): Boolean {
        val piece = pieceAt(move.from) ?: return false
        return piece.type == ChessPieceType.PAWN &&
            ChessSquare.file(move.from) != ChessSquare.file(move.to) &&
            pieceAt(move.to) == null
    }

    fun isCastle(move: ChessMove): Boolean =
        pieceAt(move.from)?.type == ChessPieceType.KING &&
            kotlin.math.abs(ChessSquare.file(move.to) - ChessSquare.file(move.from)) == 2

    /** Plays [move] if it is legal; returns false and changes nothing otherwise. */
    fun doMove(move: ChessMove): Boolean {
        if (!isLegal(move)) return false
        playUnchecked(move)
        return true
    }

    /**
     * Plays a move taken from [legalMoves] of this exact position without
     * checking it again. For the AI search only.
     */
    fun playUnchecked(move: ChessMove) {
        board.doMove(move.toRaw(), false)
        keys += board.zobristKey
        played += move
    }

    /** Takes back the last move; null when nothing was played. */
    fun undoMove(): ChessMove? {
        if (played.isEmpty()) return null
        board.undoMove()
        keys.removeAt(keys.lastIndex)
        return played.removeAt(played.lastIndex)
    }

    val isCheck: Boolean get() = board.isKingAttacked
    val isCheckmate: Boolean get() = board.isMated
    val isStalemate: Boolean get() = board.isStaleMate

    /** The current position occurred at least three times (same side, castling rights, en passant). */
    val isThreefoldRepetition: Boolean get() = repetitionCount() >= 3

    /** How many times the current position has occurred in this game, including now. */
    fun repetitionCount(): Int {
        val current = keys.last()
        return keys.count { it == current }
    }

    /** 100 plies without a capture or a pawn move. */
    val isFiftyMoveRule: Boolean get() = board.halfMoveCounter >= 100

    val isInsufficientMaterial: Boolean get() = insufficientMaterial()

    /** The result, or null while the game goes on. Checkmate wins over the 50-move rule. */
    fun outcome(): ChessOutcome? = when {
        isCheckmate -> ChessOutcome.Checkmate(sideToMove.opposite)
        isStalemate -> ChessOutcome.Stalemate
        isInsufficientMaterial -> ChessOutcome.InsufficientMaterial
        isThreefoldRepetition -> ChessOutcome.ThreefoldRepetition
        isFiftyMoveRule -> ChessOutcome.FiftyMoveRule
        else -> null
    }

    /** FEN with counters. */
    fun fen(): String = board.fen

    /** SAN of [move] in the current position, with `+` or `#`. [move] must be legal. */
    fun toSan(move: ChessMove): String {
        require(isLegal(move)) { "illegal move $move in ${fen()}" }
        if (isEnPassant(move)) {
            val base = "${'a' + ChessSquare.file(move.from)}x${ChessSquare.name(move.to)}"
            playUnchecked(move)
            val suffix = when {
                isCheckmate -> "#"
                isCheck -> "+"
                else -> ""
            }
            undoMove()
            return base + suffix
        }
        val list = MoveList(board.fen)
        list.add(move.toRaw())
        return requireNotNull(list.toSanArray()?.firstOrNull()) { "no SAN for $move" }
    }

    /** The legal move written as [san] in the current position, or null. */
    fun parseSan(san: String): ChessMove? {
        val text = san.trim()
        if (text.isEmpty()) return null
        val legal = legalMoves()
        val decoded = try {
            val list = MoveList(board.fen)
            list.addSanMove(text, replay = false, fullValidation = true)
            list.lastOrNull()?.toChessMove()
        } catch (_: Exception) {
            null
        }
        if (decoded != null && decoded in legal) return decoded
        // The port cannot read every SAN this adapter writes (en passant, some checks):
        // match by writing, ignoring the check suffix.
        val bare = text.trimEnd('+', '#', '!', '?')
        return legal.firstOrNull { toSan(it).trimEnd('+', '#') == bare }
    }

    /** An independent copy with the same position and repetition history. */
    fun copy(): ChessRules = ChessRules(board.clone(), keys.toMutableList(), played.toMutableList())

    private fun isCaptureRaw(move: Move): Boolean {
        if (board.getPiece(move.to) != Piece.NONE) return true
        val piece = board.getPiece(move.from)
        return piece.pieceType == PieceType.PAWN && move.from.file != move.to.file
    }

    private fun insufficientMaterial(): Boolean {
        val minors = ArrayList<Pair<ChessPiece, Int>>(4)
        for (square in 0 until ChessSquare.COUNT) {
            val piece = pieceAt(square) ?: continue
            when (piece.type) {
                ChessPieceType.KING -> Unit
                ChessPieceType.BISHOP, ChessPieceType.KNIGHT -> {
                    minors += piece to square
                    if (minors.size > 2) return false
                }
                else -> return false
            }
        }
        return when (minors.size) {
            0 -> true
            1 -> true
            2 -> {
                val (a, sa) = minors[0]
                val (b, sb) = minors[1]
                a.type == ChessPieceType.BISHOP && b.type == ChessPieceType.BISHOP &&
                    a.color != b.color && ChessSquare.isLight(sa) == ChessSquare.isLight(sb)
            }
            else -> false
        }
    }

    companion object {
        const val START_FEN: String = Constants.startStandardFENPosition

        fun standard(): ChessRules = fromFen(START_FEN)

        /** Loads a position; throws [IllegalArgumentException] for a FEN the port cannot read. */
        fun fromFen(fen: String): ChessRules {
            val board = Board()
            try {
                board.loadFromFen(fen.trim())
            } catch (e: Exception) {
                throw IllegalArgumentException("bad FEN: $fen", e)
            }
            require(board.getBitboard(Piece.WHITE_KING).countOneBits() == 1 &&
                board.getBitboard(Piece.BLACK_KING).countOneBits() == 1) { "bad FEN: $fen" }
            return ChessRules(board, mutableListOf(board.zobristKey), mutableListOf())
        }

        /**
         * Replays [sans] from [startFen]. Throws [IllegalArgumentException] when the
         * FEN is unreadable or a move is not legal at its ply.
         */
        fun fromSan(startFen: String, sans: List<String>): ChessRules {
            val rules = fromFen(startFen)
            sans.forEachIndexed { index, san ->
                val move = rules.parseSan(san)
                    ?: throw IllegalArgumentException("illegal SAN '$san' at ply ${index + 1}")
                rules.playUnchecked(move)
            }
            return rules
        }
    }
}

private val pieceTable: Array<ChessPiece?> = Piece.entries.map { piece ->
    val side = piece.pieceSide
    val type = piece.pieceType
    if (side == null || type == null || type == PieceType.NONE) {
        null
    } else {
        ChessPiece.of(side.toColor(), type.toChessType())
    }
}.toTypedArray()

private fun Piece.toChessPiece(): ChessPiece? = pieceTable[ordinal]

private fun Side.toColor(): ChessColor = if (this == Side.WHITE) ChessColor.WHITE else ChessColor.BLACK

private fun PieceType.toChessType(): ChessPieceType = when (this) {
    PieceType.PAWN -> ChessPieceType.PAWN
    PieceType.KNIGHT -> ChessPieceType.KNIGHT
    PieceType.BISHOP -> ChessPieceType.BISHOP
    PieceType.ROOK -> ChessPieceType.ROOK
    PieceType.QUEEN -> ChessPieceType.QUEEN
    PieceType.KING -> ChessPieceType.KING
    PieceType.NONE -> error("no piece type")
}

private fun ChessPieceType.toPortType(): PieceType = when (this) {
    ChessPieceType.PAWN -> PieceType.PAWN
    ChessPieceType.KNIGHT -> PieceType.KNIGHT
    ChessPieceType.BISHOP -> PieceType.BISHOP
    ChessPieceType.ROOK -> PieceType.ROOK
    ChessPieceType.QUEEN -> PieceType.QUEEN
    ChessPieceType.KING -> PieceType.KING
}

private fun Move.toChessMove(): ChessMove = ChessMove(
    from = from.ordinal,
    to = to.ordinal,
    promotion = promotion.takeIf { it != Piece.NONE }?.pieceType?.toChessType(),
)

private fun ChessMove.toRaw(): Move {
    val toSquare = Square.squareAt(to)
    val promo = promotion?.let { type ->
        // A pawn promotes on rank 8 for White and rank 1 for Black.
        val side = if (ChessSquare.rank(to) == 7) Side.WHITE else Side.BLACK
        Piece.make(side, type.toPortType())
    } ?: Piece.NONE
    return Move(Square.squareAt(from), toSquare, promo)
}
