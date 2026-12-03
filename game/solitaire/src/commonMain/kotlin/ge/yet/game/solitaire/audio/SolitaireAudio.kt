package ge.yet.game.solitaire.audio

import ge.yet.game.miniapp.audio.AudioControlName
import ge.yet.game.miniapp.audio.SfxName

/** Typed control and SFX names of [SolitaireProgram]; only the audio adapter uses them. */
internal object SolitaireAudio {
    /** The table's tension (0..1, [SolitaireTension]): the music's one adaptive control. */
    val Tension = AudioControlName("tension")

    /** A new deal: the riffle; the adapter plays [DealFlicks] as it ends. */
    val NewDeal = SfxName("solitaire_new_deal")
    val DealFlicks = SfxName("solitaire_deal_flicks")
    val Foundation = SfxName("solitaire_foundation")
    val Reveal = SfxName("solitaire_reveal")
    val Recycle = SfxName("solitaire_recycle")
    val Refused = SfxName("solitaire_refused")
    val SuitComplete = SfxName("solitaire_suit_complete")
    val Win = SfxName("solitaire_win")

    /** A dry card flick from the stock: seeded siblings, so no two turns in a row sound the same. */
    val StockTurnVariants: List<SfxName> = List(STOCK_TURN_VARIANTS) { SfxName("solitaire_stock_turn_${it + 1}") }

    /** A card sliding on a card: seeded siblings. */
    val MoveVariants: List<SfxName> = List(MOVE_VARIANTS) { SfxName("solitaire_move_${it + 1}") }

    /** The automatic finish: a card flick [index] semitones above E♭5, from 0 to [FINISH_STEP_CAP]. */
    val FinishSteps: List<SfxName> = List(FINISH_STEP_CAP + 1) { SfxName("solitaire_finish_step_$it") }

    /** The variant for the [turn]th stock turn of the session (0-based); never the same twice in a row. */
    fun stockTurnVariant(turn: Int): SfxName = StockTurnVariants[STOCK_TURN_ORDER[turn.mod(STOCK_TURN_ORDER.size)]]

    /** The variant for the [move]th move of the session (0-based); never the same twice in a row. */
    fun moveVariant(move: Int): SfxName = MoveVariants[MOVE_ORDER[move.mod(MOVE_ORDER.size)]]

    /** Step [index] (0-based) of the automatic finish: +1 semitone a step, capped at [FINISH_STEP_CAP]. */
    fun finishStep(index: Int): SfxName = FinishSteps[index.coerceIn(0, FINISH_STEP_CAP)]

    val tonalSfx: List<SfxName> = listOf(SuitComplete, Win)

    val allSfx: List<SfxName> =
        listOf(NewDeal, DealFlicks) + StockTurnVariants + MoveVariants + listOf(Foundation, Reveal, Recycle, Refused) + tonalSfx + FinishSteps

    const val STOCK_TURN_VARIANTS = 4
    const val MOVE_VARIANTS = 4
    const val FINISH_STEP_CAP = 12
    private val STOCK_TURN_ORDER: IntArray = seededOrder(seed = 0x5011_3A01L, choices = STOCK_TURN_VARIANTS, rounds = 4)
    private val MOVE_ORDER: IntArray = seededOrder(seed = 0x5011_3A02L, choices = MOVE_VARIANTS, rounds = 4)
}

/** A stable value in -1..1 for ([seed], [index]); declaration-time only, never per frame. */
internal fun solitaireSeededUnit(seed: Long, index: Int): Float {
    var value = seed xor (index.toLong() * -7046029254386353131L)
    value = (value xor (value ushr 30)) * -4658895280553007687L
    value = (value xor (value ushr 27)) * -7723592293110705685L
    value = value xor (value ushr 31)
    return ((value ushr 40).toDouble() / 16_777_215.0 * 2.0 - 1.0).toFloat()
}

/**
 * A deterministic play order over [choices] (at least 3) made of [rounds] seeded shuffles:
 * every index appears once a round, and no index follows itself, including across the
 * joins between rounds and the wrap from the last entry back to the first.
 */
private fun seededOrder(seed: Long, choices: Int, rounds: Int): IntArray {
    val order = mutableListOf<Int>()
    repeat(rounds) { round ->
        val shuffle = MutableList(choices) { it }
        for (index in choices - 1 downTo 1) {
            val pick = ((solitaireSeededUnit(seed, round * choices + index) + 1f) * 0.5f * (index + 1)).toInt().coerceIn(0, index)
            shuffle[index] = shuffle[pick].also { shuffle[pick] = shuffle[index] }
        }
        if (order.isNotEmpty() && shuffle[0] == order.last()) shuffle[0] = shuffle[1].also { shuffle[1] = shuffle[0] }
        order += shuffle
    }
    if (order.last() == order.first()) {
        val last = order.lastIndex
        order[last] = order[last - 1].also { order[last - 1] = order[last] }
    }
    return order.toIntArray()
}
