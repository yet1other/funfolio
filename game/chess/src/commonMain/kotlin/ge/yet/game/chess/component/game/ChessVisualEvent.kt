package ge.yet.game.chess.component.game

import ge.yet.game.chess.domain.model.ChessEnd
import ge.yet.game.chess.domain.model.ChessPly

/** A one-shot board event; the board plays its motion once per [id]. */
internal sealed interface ChessVisualEvent {
    val id: Long

    /** A ply was played: slide, capture, castle, promotion, then check or the end. */
    data class Moved(
        override val id: Long,
        val ply: ChessPly,
        val check: Boolean,
        val checkedKing: Int?,
        val end: ChessEnd?,
        /** Material change for the mover's tray popup ("+3"), 0 when nothing was taken. */
        val materialGain: Int,
    ) : ChessVisualEvent

    /** An illegal drop or tap on the cell [from]: snap back and shake once. */
    data class Blocked(override val id: Long, val from: Int) : ChessVisualEvent

    /** Plies were taken back; nothing animates. */
    data class Undone(override val id: Long) : ChessVisualEvent

    /** A game ended by resignation. */
    data class Resigned(override val id: Long, val end: ChessEnd) : ChessVisualEvent
}
