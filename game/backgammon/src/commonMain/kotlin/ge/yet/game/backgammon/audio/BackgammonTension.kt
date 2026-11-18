package ge.yet.game.backgammon.audio

import ge.yet.game.backgammon.domain.model.BackgammonBoard
import ge.yet.game.backgammon.domain.model.BackgammonGame
import ge.yet.game.backgammon.domain.model.BackgammonSide
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Maps a position to the music's `tension` control: low in the opening, higher while a
 * checker is on the bar, when blots are within direct reach of the opponent, and in a close
 * race. Quantized to steps of 0.05, so only a meaningful change reaches the audio engine.
 */
internal object BackgammonTension {
    const val OPENING = 0.10f
    const val FINISHED = 0.05f

    fun of(game: BackgammonGame): Float {
        if (game.isOver) return FINISHED
        val board = game.board
        val onBar = (board.bar(BackgammonSide.WHITE) + board.bar(BackgammonSide.BLACK)).coerceAtMost(2)
        val blots = BackgammonSide.entries.sumOf { blotsInReach(board, it) }.coerceAtMost(4)
        val race = if (isRace(board)) closeRace(board) else 0f
        return quantize(OPENING + BAR_LIFT * onBar + BLOT_LIFT * blots + RACE_LIFT * race)
    }

    /** [side]'s blots with an opponent checker (or the opponent's bar) 1..6 pips behind them. */
    private fun blotsInReach(board: BackgammonBoard, side: BackgammonSide): Int {
        val own = board.slots(side)
        val opponent = board.slots(side.opponent)
        fun opponentAt(point: Int): Int = if (point == 0) opponent[BackgammonBoard.BAR] else opponent[25 - point]
        return (1..24).count { blot ->
            own[blot] == 1 && (maxOf(0, blot - 6) until blot).any { opponentAt(it) > 0 }
        }
    }

    private fun isRace(board: BackgammonBoard): Boolean {
        // Each side's rearmost checker in its own numbering (0 when all are off). White's is the absolute
        // point rearWhite; Black's own n is the absolute 25 - n. They have passed when rearWhite < 25 - rearBlack.
        val rearWhite = (25 downTo 0).first { it == 0 || board.white[it] > 0 }
        val rearBlack = (25 downTo 0).first { it == 0 || board.black[it] > 0 }
        return rearWhite + rearBlack < 25
    }

    /** 1 when the pip counts are level, falling to 0 at a 30-pip gap. */
    private fun closeRace(board: BackgammonBoard): Float {
        fun pips(slots: List<Int>) = (1..25).sumOf { it * slots[it] }
        val gap = abs(pips(board.white) - pips(board.black))
        return (1f - gap / 30f).coerceIn(0f, 1f)
    }

    private fun quantize(value: Float): Float = (value.coerceIn(0f, 1f) * STEPS).roundToInt() / STEPS

    private const val BAR_LIFT = 0.15f
    private const val BLOT_LIFT = 0.08f
    private const val RACE_LIFT = 0.35f
    private const val STEPS = 20f
}
