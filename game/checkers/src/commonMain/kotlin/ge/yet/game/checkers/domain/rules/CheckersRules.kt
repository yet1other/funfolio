package ge.yet.game.checkers.domain.rules

import ge.yet.game.checkers.engine.draughts.Color
import ge.yet.game.checkers.engine.draughts.Game
import ge.yet.game.checkers.engine.draughts.GameResult
import ge.yet.game.checkers.engine.draughts.Move
import ge.yet.game.checkers.engine.draughts.Piece
import ge.yet.game.checkers.engine.draughts.Position
import ge.yet.game.checkers.engine.draughts.Rules

/**
 * The only door into the ported polish-draughts engine. Everything else in
 * `:game:checkers` (store, UI, AI runner) uses this class and the plain types in
 * `CheckersModel.kt`. It always plays [Rules.RUSSIAN] (the Brazilian rule set
 * stays in the port and is never offered).
 *
 * A [CheckersRules] wraps the port's [Game]: [doMove] validates, [undoMove] takes
 * one ply back, [outcome] is the port's result (no moves or no pieces loses;
 * threefold repetition and the king-move limit draw). Not thread-safe.
 */
internal class CheckersRules private constructor(private val game: Game) {
    private val rules: Rules get() = game.rules()

    val sideToMove: CheckersColor get() = game.sideToMove().toColor()
    val plyCount: Int get() = game.moves().size
    val moves: List<CheckersMove> get() = replayedMoves()

    /** The port's immutable current position; for the AI runner only. */
    internal val position: Position get() = game.position()

    fun pieceAt(square: Int): CheckersPiece? = game.position().pieceAt(square)?.toPiece()

    fun legalMoves(): List<CheckersMove> = game.legalMoves().map { it.toMove() }

    fun legalMovesFrom(square: Int): List<CheckersMove> = legalMoves().filter { it.from == square }

    /** True when the side to move must capture (the port returns only captures then). */
    val mustCapture: Boolean get() = game.legalMoves().firstOrNull()?.isCapture() == true

    /** Squares of the pieces that can (and so must) capture now; empty when no capture exists. */
    fun capturingPieces(): Set<Int> =
        if (mustCapture) game.legalMoves().mapTo(LinkedHashSet()) { it.from() } else emptySet()

    /**
     * The legal captures from [prefix]'s first square whose path starts with [prefix]
     * (start square, then the landings chosen so far).
     */
    fun completions(prefix: List<Int>): List<CheckersMove> {
        if (prefix.isEmpty()) return emptyList()
        return legalMoves().filter { it.path.size >= prefix.size && it.path.subList(0, prefix.size) == prefix }
    }

    /** The landings that may follow [prefix], in board order. */
    fun nextLandings(prefix: List<Int>): List<Int> =
        completions(prefix).filter { it.path.size > prefix.size }.map { it.path[prefix.size] }.distinct().sorted()

    fun isLegal(move: CheckersMove): Boolean = legalMoves().any { it.path == move.path && it.captured.toSet() == move.captured.toSet() }

    /** Plays [move] if it is legal; returns false and changes nothing otherwise. */
    fun doMove(move: CheckersMove): Boolean {
        if (game.result().isOver()) return false
        val raw = game.legalMoves().firstOrNull { it.path().toList() == move.path } ?: return false
        game.play(raw)
        return true
    }

    fun undoMove(): Boolean = game.undo()

    /** The result, or null while the game goes on. */
    fun outcome(): CheckersOutcome? {
        val result = game.result()
        if (!result.isOver()) return null
        val winner = result.winner()
        return if (winner != null) {
            CheckersOutcome.Win(winner.toColor(), result.reason() == GameResult.Reason.NO_PIECES)
        } else {
            CheckersOutcome.Draw(repetition = result.reason() == GameResult.Reason.THREEFOLD_REPETITION)
        }
    }

    /** Pydraughts/lidraughts FEN of the current position. */
    fun fen(): String = game.position().toFen()

    /** Consecutive plies with only kings moving and nothing captured. */
    val quietPlies: Int get() = game.position().quietPlies()

    /** The legal move written as [notation] (algebraic or numeric), or null. */
    fun parseMove(notation: String): CheckersMove? = try {
        rules.parseMove(game.position(), notation).toMove()
    } catch (_: IllegalArgumentException) {
        null
    }

    /** A copy with the same history, for searching or previews. */
    fun copy(): CheckersRules {
        val copy = Game(rules, game.positions().first())
        for (m in game.moves()) copy.play(m)
        return CheckersRules(copy)
    }

    private fun replayedMoves(): List<CheckersMove> = game.moves().map { it.toMove() }

    companion object {
        const val START_FEN: String = "W:Wa1,c1,e1,g1,b2,d2,f2,h2,a3,c3,e3,g3:Bb6,d6,f6,h6,a7,c7,e7,g7,b8,d8,f8,h8"

        fun standard(): CheckersRules = CheckersRules(Game(Rules.RUSSIAN, Position.start()))

        /** Loads a FEN (or the port's short notation); throws [IllegalArgumentException] if unreadable. */
        fun fromFen(fen: String): CheckersRules = CheckersRules(Game(Rules.RUSSIAN, Position.parse(fen)))

        /**
         * Replays [notations] from [startFen], restoring [quietPlies] at the start.
         * Throws [IllegalArgumentException] for an unreadable FEN or an illegal move.
         */
        fun fromMoves(startFen: String, notations: List<String>, quietPlies: Int = 0): CheckersRules {
            val start = Position.parse(startFen).withQuietPlies(quietPlies)
            val game = Game(Rules.RUSSIAN, start)
            notations.forEachIndexed { index, text ->
                try {
                    game.play(text)
                } catch (e: IllegalStateException) {
                    throw IllegalArgumentException("move ${index + 1} '$text' after the game ended", e)
                }
            }
            return CheckersRules(game)
        }
    }
}

private fun Color.toColor(): CheckersColor = if (this == Color.WHITE) CheckersColor.WHITE else CheckersColor.BLACK

private fun Piece.toPiece(): CheckersPiece = when (this) {
    Piece.WHITE_MAN -> CheckersPiece.WHITE_MAN
    Piece.WHITE_KING -> CheckersPiece.WHITE_KING
    Piece.BLACK_MAN -> CheckersPiece.BLACK_MAN
    Piece.BLACK_KING -> CheckersPiece.BLACK_KING
}

private fun Move.toMove(): CheckersMove = CheckersMove(
    path = path().toList(),
    captured = captured().toList(),
    promotes = promotes(),
    notation = toString(),
)
