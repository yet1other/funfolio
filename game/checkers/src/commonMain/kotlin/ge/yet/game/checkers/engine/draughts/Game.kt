// Ported to Kotlin from https://github.com/czlonkowski/polish-draughts-java at commit
// fa18e8c5132a2abdc71a620e5647af5aa4a142c9, file src/main/java/pl/aiadvisors/draughts/Game.java.
// Licensed under the MIT License; see LICENSE in this directory.
// Modified: translated one to one from Java to common Kotlin, package renamed, declarations made internal.
package ge.yet.game.checkers.engine.draughts


/**
 * A game in progress: the current position, the moves played so far and the result. Moves are
 * validated against the [Rules]. Not thread-safe.
 */
internal class Game(private val rules: Rules, start: Position) {
    private val positions: MutableList<Position> = ArrayList()
    private val moves: MutableList<Move> = ArrayList()

    init {
        positions.add(start)
    }

    /** A Polish (Brazilian) game from the starting position. */
    constructor() : this(Rules.POLISH)

    constructor(rules: Rules) : this(rules, Position.start())

    fun rules(): Rules {
        return rules
    }

    fun position(): Position {
        return positions[positions.size - 1]
    }

    fun sideToMove(): Color {
        return position().sideToMove()
    }

    fun legalMoves(): List<Move> {
        return rules.legalMoves(position())
    }

    /** Moves played so far. */
    fun moves(): List<Move> {
        return moves
    }

    /** Positions from the start up to and including the current one. */
    fun positions(): List<Position> {
        return positions
    }

    /** Plays a legal move. @throws IllegalArgumentException if it is not legal or the game is over */
    fun play(move: Move): Position {
        if (result().isOver()) throw IllegalStateException("game is over: " + result())
        if (!rules.isLegal(position(), move)) throw IllegalArgumentException("illegal move $move")
        moves.add(move)
        positions.add(position().play(move))
        return position()
    }

    /** Plays a move written as text; see [Rules.parseMove]. Returns the move played. */
    fun play(move: String): Move {
        if (result().isOver()) throw IllegalStateException("game is over: " + result())
        val m = rules.parseMove(position(), move)
        play(m)
        return m
    }

    /** Takes back the last move. Returns false at the start of the game. */
    fun undo(): Boolean {
        if (moves.isEmpty()) return false
        moves.removeAt(moves.size - 1)
        positions.removeAt(positions.size - 1)
        return true
    }

    /** Win when the side to move has no move, otherwise a draw by the king-move limit or by threefold repetition. */
    fun result(): GameResult {
        val p = position()
        if (rules.hasNoMoves(p)) {
            val winner = p.sideToMove().opposite()
            return GameResult.win(winner, if (p.count(p.sideToMove()) == 0) GameResult.Reason.NO_PIECES else GameResult.Reason.NO_MOVES)
        }
        if (p.quietPlies() >= 2 * rules.kingMovesDrawLimit()) return GameResult.draw(GameResult.Reason.KING_MOVES_LIMIT)
        var same = 0
        for (q in positions) if (q == p) same++
        return if (same >= 3) GameResult.draw(GameResult.Reason.THREEFOLD_REPETITION) else GameResult.ONGOING
    }
}
