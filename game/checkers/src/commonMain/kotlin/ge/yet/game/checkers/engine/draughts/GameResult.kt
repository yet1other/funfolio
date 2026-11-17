// Ported to Kotlin from https://github.com/czlonkowski/polish-draughts-java at commit
// fa18e8c5132a2abdc71a620e5647af5aa4a142c9, file src/main/java/pl/aiadvisors/draughts/GameResult.java.
// Licensed under the MIT License; see LICENSE in this directory.
// Modified: translated one to one from Java to common Kotlin, package renamed, declarations made internal.
package ge.yet.game.checkers.engine.draughts


/** State of a game: still going, won (with the reason) or drawn (with the reason). */
internal class GameResult private constructor(private val winner: Color?, private val reason: Reason) {
    enum class Reason {
        /** The game is not over. */
        NONE,

        /** The loser has no pieces left. */
        NO_PIECES,

        /** The loser has pieces but no legal move. */
        NO_MOVES,

        /** The same position occurred three times with the same side to move. */
        THREEFOLD_REPETITION,

        /** Only kings moved without a capture for [Rules.kingMovesDrawLimit] moves each. */
        KING_MOVES_LIMIT,
    }

    fun isOver(): Boolean {
        return reason != Reason.NONE
    }

    fun isDraw(): Boolean {
        return isOver() && winner == null
    }

    /** The winning side, or null for a draw or an unfinished game. */
    fun winner(): Color? {
        return winner
    }

    fun reason(): Reason {
        return reason
    }

    override fun equals(other: Any?): Boolean {
        return other is GameResult && other.winner == winner && other.reason == reason
    }

    override fun hashCode(): Int {
        return reason.hashCode() * 3 + (if (winner == null) 0 else winner.ordinal + 1)
    }

    override fun toString(): String {
        if (!isOver()) return "ongoing"
        return (if (winner == null) "draw" else winner.name.lowercase() + " wins") + " (" + reason.name.lowercase() + ")"
    }

    companion object {
        val ONGOING: GameResult = GameResult(null, Reason.NONE)

        internal fun win(winner: Color, reason: Reason): GameResult {
            return GameResult(winner, reason)
        }

        internal fun draw(reason: Reason): GameResult {
            return GameResult(null, reason)
        }
    }
}
