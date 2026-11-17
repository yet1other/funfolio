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
    private val keys: LongList,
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

    /**
     * The port's Zobrist key of the current position, as the port keeps it up to
     * date move by move (pieces, side to move, castling rights and an en-passant
     * square only when a capture there is possible).
     */
    val zobristKey: Long get() = board.incrementalHashKey

    fun pieceAt(square: Int): ChessPiece? = board.getPiece(Square.squareAt(square)).toChessPiece()

    /**
     * Fills [into] (64 entries) with `ChessPiece.ordinal + 1` per square, 0 for empty.
     * A fast snapshot for evaluation.
     */
    fun pieceCodes(into: IntArray) {
        for (square in 0 until ChessSquare.COUNT) {
            into[square] = board.getPiece(squares[square]).toChessPiece()?.let { it.ordinal + 1 } ?: 0
        }
    }

    /** Every legal move for the side to move. */
    fun legalMoves(): List<ChessMove> = board.legalMoves().map { it.toChessMove() }

    fun legalMovesFrom(square: Int): List<ChessMove> = legalMoves().filter { it.from == square }

    /** Legal captures (including en passant and capturing promotions), for quiescence search. */
    fun legalCaptures(): List<ChessMove> = board.pseudoLegalCaptures()
        .filter { isCaptureRaw(it) && board.isMoveLegal(it, false) }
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
        keys.add(board.incrementalHashKey)
        played += move
    }

    /** Takes back the last move; null when nothing was played. */
    fun undoMove(): ChessMove? {
        if (played.isEmpty()) return null
        board.undoMove()
        keys.removeLast()
        return played.removeAt(played.lastIndex)
    }

    val isCheck: Boolean get() = board.isKingAttacked
    val isCheckmate: Boolean get() = board.isMated
    val isStalemate: Boolean get() = board.isStaleMate

    /** The current position occurred at least three times (same side, castling rights, en passant). */
    val isThreefoldRepetition: Boolean get() = repetitionCount() >= 3

    /** How many times the current position has occurred in this game, including now. */
    fun repetitionCount(): Int {
        // Only positions since the last capture or pawn move can repeat, with the same side to move.
        val last = keys.size - 1
        val current = keys[last]
        val earliest = (last - board.halfMoveCounter).coerceAtLeast(0)
        var count = 1
        var index = last - 2
        while (index >= earliest) {
            if (keys[index] == current) count++
            index -= 2
        }
        return count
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
    fun copy(): ChessRules = ChessRules(board.clone(), keys.copy(), played.toMutableList())

    private fun isCaptureRaw(move: Move): Boolean {
        if (board.getPiece(move.to) != Piece.NONE) return true
        val piece = board.getPiece(move.from)
        return piece.pieceType == PieceType.PAWN && move.from.file != move.to.file
    }

    private fun insufficientMaterial(): Boolean {
        val heavy = board.getBitboard(Piece.WHITE_PAWN) or board.getBitboard(Piece.BLACK_PAWN) or
            board.getBitboard(Piece.WHITE_ROOK) or board.getBitboard(Piece.BLACK_ROOK) or
            board.getBitboard(Piece.WHITE_QUEEN) or board.getBitboard(Piece.BLACK_QUEEN)
        if (heavy != 0L) return false
        val whiteBishops = board.getBitboard(Piece.WHITE_BISHOP)
        val blackBishops = board.getBitboard(Piece.BLACK_BISHOP)
        val knights = board.getBitboard(Piece.WHITE_KNIGHT) or board.getBitboard(Piece.BLACK_KNIGHT)
        val minors = (whiteBishops or blackBishops or knights).countOneBits()
        return when (minors) {
            0, 1 -> true // K v K, K+B v K, K+N v K
            2 -> knights == 0L &&
                whiteBishops.countOneBits() == 1 && blackBishops.countOneBits() == 1 &&
                ChessSquare.isLight(whiteBishops.countTrailingZeroBits()) ==
                ChessSquare.isLight(blackBishops.countTrailingZeroBits())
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
            return ChessRules(board, LongList().apply { add(board.incrementalHashKey) }, mutableListOf())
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

/** A growable list of primitive longs, so repetition keys are not boxed. */
internal class LongList(capacity: Int = 128) {
    private var data = LongArray(capacity)
    var size: Int = 0
        private set

    operator fun get(index: Int): Long = data[index]

    fun add(value: Long) {
        if (size == data.size) data = data.copyOf(data.size * 2)
        data[size++] = value
    }

    fun removeLast() {
        check(size > 0)
        size--
    }

    fun copy(): LongList = LongList(data.size).also { copy ->
        for (i in 0 until size) copy.add(data[i])
    }
}

private val squares: Array<Square> = Array(ChessSquare.COUNT) { Square.squareAt(it) }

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
    val toSquare = squares[to]
    val promo = promotion?.let { type ->
        // A pawn promotes on rank 8 for White and rank 1 for Black.
        val side = if (ChessSquare.rank(to) == 7) Side.WHITE else Side.BLACK
        Piece.make(side, type.toPortType())
    } ?: Piece.NONE
    return Move(squares[from], toSquare, promo)
}
