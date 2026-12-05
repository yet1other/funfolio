package ge.yet.game.poker.audio

import ge.yet.game.miniapp.audio.AudioControlName
import ge.yet.game.miniapp.audio.SfxName
import ge.yet.game.poker.domain.model.PokerSetup

/** Typed control and SFX names of [PokerProgram]; only the audio adapter uses them. */
internal object PokerAudio {
    /** The table's tension (0..1, see [PokerTension]): finger snaps, then the comp, then the muted horn come in. */
    val Tension = AudioControlName("tension")

    /** 1 while you act, 0 while an AI thinks: the snaps, comp and horn drop out and the vibraphone softens. */
    val Presence = AudioControlName("presence")

    /** 1 while you are not to act, 0 while you have to: the music drops 3 dB while you act. */
    val Backdrop = AudioControlName("backdrop")

    val Check = SfxName("poker_check")
    val AllIn = SfxName("poker_all_in")
    val PotToYou = SfxName("poker_pot_you")
    val PotToAi = SfxName("poker_pot_ai")
    val InvalidRaise = SfxName("poker_invalid_raise")
    val Bust = SfxName("poker_bust")
    val TableWon = SfxName("poker_table_won")

    /** One card flicked onto the felt: the most frequent sound (two cards a seat each hand). */
    val DealVariants: List<SfxName> = List(DEAL_VARIANTS) { SfxName("poker_deal_${it + 1}") }

    /** Cards slid face down: seeded siblings. */
    val FoldVariants: List<SfxName> = List(FOLD_VARIANTS) { SfxName("poker_fold_${it + 1}") }

    /** A community card turned over: seeded siblings. */
    val FlipVariants: List<SfxName> = List(FLIP_VARIANTS) { SfxName("poker_flip_${it + 1}") }

    /** A call or bet, by size (a few tokens, more, many), each with seeded siblings: `[size][variant]`. */
    val Chips: List<List<SfxName>> =
        List(CHIP_SIZES) { size -> List(CHIP_VARIANTS) { SfxName("poker_chips_${size + 1}_${it + 1}") } }

    /** A raise, by size: the same tokens, a little firmer, set down with the stack. `[size][variant]`. */
    val Raise: List<List<SfxName>> =
        List(CHIP_SIZES) { size -> List(CHIP_VARIANTS) { SfxName("poker_raise_${size + 1}_${it + 1}") } }

    /** The size class of [chips] put in: up to 3 big blinds, up to 15, more. */
    fun size(chips: Int): Int = when {
        chips <= PokerSetup.BIG_BLIND * 3 -> 0
        chips <= PokerSetup.BIG_BLIND * 15 -> 1
        else -> 2
    }

    /** The variant for the [play]th deal of the session (0-based); never the same twice in a row. */
    fun dealVariant(play: Int): SfxName = DealVariants[DEAL_ORDER[play.mod(DEAL_ORDER.size)]]

    /** The variant for the [play]th fold of the session (0-based); never the same twice in a row. */
    fun foldVariant(play: Int): SfxName = FoldVariants[FOLD_ORDER[play.mod(FOLD_ORDER.size)]]

    /** The variant for the [play]th card flip of the session (0-based); never the same twice in a row. */
    fun flipVariant(play: Int): SfxName = FlipVariants[FLIP_ORDER[play.mod(FLIP_ORDER.size)]]

    /** The call or bet of [chips] as the [play]th chip sound of the session (calls, bets and raises share one count). */
    fun chips(chips: Int, play: Int): SfxName = Chips[size(chips)][CHIP_ORDER[play.mod(CHIP_ORDER.size)]]

    /** The raise of [chips] as the [play]th chip sound of the session. */
    fun raise(chips: Int, play: Int): SfxName = Raise[size(chips)][CHIP_ORDER[play.mod(CHIP_ORDER.size)]]

    /** The SFX played in the music's key and voices. */
    val tonalSfx: List<SfxName> = listOf(PotToYou, Bust, TableWon)

    val allSfx: List<SfxName> =
        DealVariants + FoldVariants + FlipVariants + Chips.flatten() + Raise.flatten() +
            listOf(Check, AllIn, PotToAi, InvalidRaise) + tonalSfx

    const val CHIP_SIZES = 3
    const val DEAL_VARIANTS = 5
    const val FOLD_VARIANTS = 3
    const val FLIP_VARIANTS = 3
    const val CHIP_VARIANTS = 3

    /** The music's level while you act: 3 dB down. */
    const val ACTING_GAIN = 0.708f

    private val DEAL_ORDER: IntArray = seededOrder(seed = 0x9C3A_3A01L, choices = DEAL_VARIANTS, rounds = 4)
    private val FOLD_ORDER: IntArray = seededOrder(seed = 0x9C3A_3A02L, choices = FOLD_VARIANTS, rounds = 4)
    private val FLIP_ORDER: IntArray = seededOrder(seed = 0x9C3A_3A03L, choices = FLIP_VARIANTS, rounds = 4)
    private val CHIP_ORDER: IntArray = seededOrder(seed = 0x9C3A_3A04L, choices = CHIP_VARIANTS, rounds = 4)
}

/** A stable value in -1..1 for ([seed], [index]); declaration-time only, never per frame. */
internal fun pokerSeededUnit(seed: Long, index: Int): Float {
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
            val pick = ((pokerSeededUnit(seed, round * choices + index) + 1f) * 0.5f * (index + 1)).toInt().coerceIn(0, index)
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
