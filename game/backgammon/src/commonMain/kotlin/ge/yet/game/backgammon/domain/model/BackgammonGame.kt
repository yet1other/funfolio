package ge.yet.game.backgammon.domain.model

/**
 * One game in progress or finished. Immutable; [ge.yet.game.backgammon.engine.BackgammonRules]
 * produces every change.
 *
 * A turn runs Roll → one checker move per die → Done. [dice] is null while the
 * side to move has not rolled yet. [turnMoves] are this turn's moves (for Undo);
 * [turnStart] is the board when the dice were rolled. [rngState] is the seeded
 * dice generator's state after the last roll, so a resumed game rolls the same dice.
 */
internal data class BackgammonGame(
    val board: BackgammonBoard,
    val sideToMove: BackgammonSide,
    val dice: BackgammonDice?,
    val turnMoves: List<CheckerMove>,
    val turnStart: BackgammonBoard,
    val rngState: Long,
    /** The two opening dice when the current turn is the first one; that turn plays both. */
    val opening: Boolean = false,
    val result: BackgammonResult? = null,
) {
    val isOver: Boolean get() = result != null

    val rolled: Boolean get() = dice != null

    /** The die values already played this turn, in order. */
    val usedDice: List<Int> get() = turnMoves.map { it.die }

    /** The die values still unplayed this turn (a double starts with four). */
    val remainingDice: List<Int>
        get() {
            val left = dice?.values?.toMutableList() ?: return emptyList()
            for (die in usedDice) left.remove(die)
            return left
        }
}
