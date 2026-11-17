package ge.yet.game.checkers.component.game

import ge.yet.game.checkers.domain.model.CheckersEnd
import ge.yet.game.checkers.domain.model.CheckersPly

/** One-shot board events; the board plays each [id] once. */
internal sealed interface CheckersVisualEvent {
    val id: Long

    /** A step or a whole capture: for a capture the thread tightens, then one jump per 180 ms. */
    data class Moved(override val id: Long, val ply: CheckersPly, val end: CheckersEnd?) : CheckersVisualEvent

    /** An illegal step: the disc nudges toward [toward] and back; with [mustCapture] the rings pulse. */
    data class Blocked(override val id: Long, val from: Int, val toward: Int?, val mustCapture: Boolean) : CheckersVisualEvent

    /** A landing was added to the thread (the knot fills). */
    data class Landing(override val id: Long, val square: Int, val count: Int) : CheckersVisualEvent

    data class Undone(override val id: Long) : CheckersVisualEvent
    data class Resigned(override val id: Long, val end: CheckersEnd) : CheckersVisualEvent
}
