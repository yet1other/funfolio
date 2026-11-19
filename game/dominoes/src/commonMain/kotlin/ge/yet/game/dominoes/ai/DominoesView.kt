package ge.yet.game.dominoes.ai

import ge.yet.game.dominoes.domain.model.DominoesMove
import ge.yet.game.dominoes.domain.model.DominoesRound
import ge.yet.game.dominoes.domain.model.LineOfPlay
import ge.yet.game.dominoes.domain.model.Tile
import ge.yet.game.dominoes.engine.DominoesRules

/**
 * What a player at the table sees on its turn, and nothing more: its own [hand], the [line],
 * every seat's hand count, the boneyard count and the suits each seat showed it could not play.
 * The AI receives only this, so it cannot read hidden tiles.
 */
internal data class DominoesView(
    val seat: Int,
    val hand: List<Tile>,
    val line: LineOfPlay,
    val handCounts: List<Int>,
    val boneyardCount: Int,
    val voids: List<Set<Int>>,
    val requiredLead: Tile?,
) {
    val playerCount: Int get() = handCounts.size

    val legalPlays: List<DominoesMove.Play> get() = DominoesRules.legalPlays(hand, line, requiredLead)

    /** The tiles this seat cannot see: the other hands and the boneyard together. */
    fun unseenTiles(): List<Tile> = Tile.DoubleSix.filter { it !in hand && !line.contains(it) }

    companion object {
        fun of(round: DominoesRound, seat: Int = round.toAct): DominoesView = DominoesView(
            seat = seat,
            hand = round.hands[seat],
            line = round.line,
            handCounts = round.handCounts(),
            boneyardCount = round.boneyard.size,
            voids = round.voids,
            requiredLead = round.requiredLead.takeIf { seat == round.toAct },
        )
    }
}
