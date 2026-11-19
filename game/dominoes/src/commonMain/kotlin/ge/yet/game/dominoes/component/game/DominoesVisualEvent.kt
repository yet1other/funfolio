package ge.yet.game.dominoes.component.game

import ge.yet.game.dominoes.domain.model.LineEnd
import ge.yet.game.dominoes.domain.model.Placement
import ge.yet.game.dominoes.domain.model.Tile

/**
 * A one-shot table event. The screen plays its motion once per [id]; the store keeps the id of
 * the last event the screen played
 * ([ge.yet.game.dominoes.component.game.store.DominoesStore.State.playedEventId]), so a
 * recreated screen shows the settled table and never plays the last event again.
 */
internal sealed interface DominoesVisualEvent {
    val id: Long

    /** A tile went to the table ([Placement.seat] played it, [Placement.end] is where). */
    data class Played(override val id: Long, val placement: Placement) : DominoesVisualEvent

    /** [seat] drew one tile; [tile] is shown only for the player's own draws. */
    data class Drew(override val id: Long, val seat: Int, val tile: Tile?) : DominoesVisualEvent

    /** [seat] passed: its plate shows "Pass" while [ge.yet.game.dominoes.component.game.store.DominoesStore.State.passSeat] is set. */
    data class Passed(override val id: Long, val seat: Int) : DominoesVisualEvent

    /** A tap or drop of [tile] was refused: on [end], or (null) because the tile fits no end. */
    data class Refused(override val id: Long, val tile: Tile, val end: LineEnd?) : DominoesVisualEvent

    /** [seat] emptied its hand. */
    data class Domino(override val id: Long, val seat: Int) : DominoesVisualEvent

    /** No seat could play; [winner] (null after a tie) scores [points]. All hands turn face up. */
    data class Blocked(override val id: Long, val winner: Int?, val points: Int) : DominoesVisualEvent

    /** [seat]'s rail marker moves by [points]. */
    data class RoundPoints(override val id: Long, val seat: Int, val points: Int) : DominoesVisualEvent

    /** [winner] reached 100 first. */
    data class MatchWon(override val id: Long, val winner: Int) : DominoesVisualEvent
}
