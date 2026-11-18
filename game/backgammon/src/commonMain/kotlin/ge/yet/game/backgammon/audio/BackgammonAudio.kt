package ge.yet.game.backgammon.audio

import ge.yet.game.backgammon.domain.model.BackgammonWinKind
import ge.yet.game.miniapp.audio.AudioControlName
import ge.yet.game.miniapp.audio.SfxName

/** Typed control and SFX names of [BackgammonProgram]; only the audio adapter uses them. */
internal object BackgammonAudio {
    /** The table's tension (0..1, see [BackgammonTension]): the music's one adaptive control. */
    val Tension = AudioControlName("tension")

    /** 1 while the player acts, 0 while the AI thinks: the drum and dulcimer drop out and the pluck softens. */
    val Presence = AudioControlName("presence")

    val Select = SfxName("backgammon_select")
    val Hit = SfxName("backgammon_hit")
    val Enter = SfxName("backgammon_enter")
    val BearOff = SfxName("backgammon_bear_off")
    val Illegal = SfxName("backgammon_illegal")
    val NoMove = SfxName("backgammon_no_move")
    val Win = SfxName("backgammon_win")
    val WinGammon = SfxName("backgammon_win_gammon")
    val WinBackgammon = SfxName("backgammon_win_backgammon")
    val Bell = SfxName("backgammon_bell")
    val BellLarge = SfxName("backgammon_bell_large")
    val Loss = SfxName("backgammon_loss")
    val NewBest = SfxName("backgammon_new_best")

    /** Two dice shaken and thrown: seeded siblings, so no two rolls in a row sound the same. */
    val RollVariants: List<SfxName> = List(ROLL_VARIANTS) { SfxName("backgammon_roll_${it + 1}") }

    /** A checker set down: seeded siblings with a small pitch and level offset each. */
    val MoveVariants: List<SfxName> = List(MOVE_VARIANTS) { SfxName("backgammon_move_${it + 1}") }

    /** The variant for the [play]th roll of the session (0-based); never the same twice in a row. */
    fun rollVariant(play: Int): SfxName = RollVariants[ROLL_ORDER[play.mod(ROLL_ORDER.size)]]

    /** The variant for the [play]th move of the session (0-based); never the same twice in a row. */
    fun moveVariant(play: Int): SfxName = MoveVariants[MOVE_ORDER[play.mod(MOVE_ORDER.size)]]

    /** The cadence, then (for a gammon or a backgammon) the bell that crowns it. */
    fun win(kind: BackgammonWinKind): List<SfxName> = when (kind) {
        BackgammonWinKind.SINGLE -> listOf(Win)
        BackgammonWinKind.GAMMON -> listOf(WinGammon, Bell)
        BackgammonWinKind.BACKGAMMON -> listOf(WinBackgammon, BellLarge)
    }

    val tonalSfx: List<SfxName> = listOf(Win, WinGammon, WinBackgammon, Bell, BellLarge, Loss)

    val allSfx: List<SfxName> =
        RollVariants + MoveVariants + listOf(Select, Hit, Enter, BearOff, Illegal, NoMove) + tonalSfx + NewBest

    const val ROLL_VARIANTS = 8
    const val MOVE_VARIANTS = 5
    private val ROLL_ORDER: IntArray = seededOrder(seed = 0xB6A6_3A01L, choices = ROLL_VARIANTS, rounds = 3)
    private val MOVE_ORDER: IntArray = seededOrder(seed = 0xB6A6_3A02L, choices = MOVE_VARIANTS, rounds = 3)
}

/** A stable value in -1..1 for ([seed], [index]); declaration-time only, never per frame. */
internal fun backgammonSeededUnit(seed: Long, index: Int): Float {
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
            val pick = ((backgammonSeededUnit(seed, round * choices + index) + 1f) * 0.5f * (index + 1)).toInt().coerceIn(0, index)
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
