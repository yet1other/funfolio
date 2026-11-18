package ge.yet.game.backgammon.component.game

import ge.yet.game.backgammon.domain.model.BackgammonDice
import ge.yet.game.backgammon.domain.model.BackgammonResult
import ge.yet.game.backgammon.domain.model.BackgammonSide
import ge.yet.game.backgammon.domain.model.CheckerMove

/** A place on the table a player can tap or drop on: a point (absolute numbering), the bar or the tray. */
internal sealed interface BackgammonTarget {
    data class Point(val point: Int) : BackgammonTarget {
        init {
            require(point in 1..24)
        }
    }

    /** The bar of the side to move. */
    data object Bar : BackgammonTarget

    /** The bear-off tray of the side to move. */
    data object Tray : BackgammonTarget

    companion object {
        fun from(move: CheckerMove): BackgammonTarget = move.fromPoint?.let(::Point) ?: Bar
        fun to(move: CheckerMove): BackgammonTarget = move.toPoint?.let(::Point) ?: Tray
    }
}

/**
 * A one-shot table event. The board plays its motion once per [id]; the store keeps
 * the id of the last event the screen played ([ge.yet.game.backgammon.component.game.store.BackgammonStore.State.playedEventId]),
 * so a recreated screen shows the settled position and never plays the last event again.
 */
internal sealed interface BackgammonVisualEvent {
    val id: Long

    /** Dice were rolled. */
    data class Rolled(override val id: Long, val side: BackgammonSide, val dice: BackgammonDice) : BackgammonVisualEvent

    /** A checker moved point to point. */
    data class Moved(override val id: Long, val move: CheckerMove) : BackgammonVisualEvent

    /** A checker hit a blot, which went to the bar. */
    data class Hit(override val id: Long, val move: CheckerMove) : BackgammonVisualEvent

    /** A checker entered from the bar ([CheckerMove.hit] tells whether it also hit). */
    data class Entered(override val id: Long, val move: CheckerMove) : BackgammonVisualEvent

    /** A checker was borne off into the tray. */
    data class BorneOff(override val id: Long, val move: CheckerMove) : BackgammonVisualEvent

    /** A drop or tap on [target] was refused; the checker from [from] returns. */
    data class Refused(override val id: Long, val from: BackgammonTarget?, val target: BackgammonTarget) : BackgammonVisualEvent

    /** [side] rolled and has no legal move; the turn passes. */
    data class NoLegalMove(override val id: Long, val side: BackgammonSide) : BackgammonVisualEvent

    /** The last checker move (null after a resignation) ended the game. */
    data class Won(override val id: Long, val result: BackgammonResult, val move: CheckerMove?) : BackgammonVisualEvent

    /** A checker move was taken back; nothing animates. */
    data class Undone(override val id: Long) : BackgammonVisualEvent

    companion object {
        /** The event that a played checker [move] produces. */
        fun of(id: Long, move: CheckerMove): BackgammonVisualEvent = when {
            move.bearsOff -> BorneOff(id, move)
            move.fromBar -> Entered(id, move)
            move.hit -> Hit(id, move)
            else -> Moved(id, move)
        }
    }
}
