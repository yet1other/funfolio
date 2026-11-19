package ge.yet.game.dominoes.audio

import ge.yet.game.miniapp.audio.AudioControlName
import ge.yet.game.miniapp.audio.SfxName

/** Typed control and SFX names of [DominoesProgram]; only the audio adapter uses them. */
internal object DominoesAudio {
    /** The table's tension (0..1, see [DominoesTension]): the music's one adaptive control. */
    val Tension = AudioControlName("tension")

    /** 1 while the player acts, 0 while an AI thinks: brushes, chords and the reed drop out; the tine softens. */
    val Presence = AudioControlName("presence")

    val Select = SfxName("dominoes_select")
    val Pass = SfxName("dominoes_pass")
    val Illegal = SfxName("dominoes_illegal")
    val Domino = SfxName("dominoes_domino")
    val PointsToYou = SfxName("dominoes_points_you")
    val PointsToAi = SfxName("dominoes_points_ai")
    val Block = SfxName("dominoes_block")
    val MatchWin = SfxName("dominoes_match_win")
    val MatchLoss = SfxName("dominoes_match_loss")
    val NewBest = SfxName("dominoes_new_best")

    /** A tile set down: seeded siblings, so no two plays in a row sound the same. */
    val PlayVariants: List<SfxName> = List(PLAY_VARIANTS) { SfxName("dominoes_play_${it + 1}") }

    /** A tile slid from the boneyard: seeded siblings. */
    val DrawVariants: List<SfxName> = List(DRAW_VARIANTS) { SfxName("dominoes_draw_${it + 1}") }

    /** The variant for the [play]th play of the session (0-based); never the same twice in a row. */
    fun playVariant(play: Int): SfxName = PlayVariants[PLAY_ORDER[play.mod(PLAY_ORDER.size)]]

    /** The variant for the [draw]th draw of the session (0-based); never the same twice in a row. */
    fun drawVariant(draw: Int): SfxName = DrawVariants[DRAW_ORDER[draw.mod(DRAW_ORDER.size)]]

    val tonalSfx: List<SfxName> = listOf(PointsToYou, PointsToAi, MatchWin, MatchLoss)

    val allSfx: List<SfxName> =
        PlayVariants + DrawVariants + listOf(Select, Pass, Illegal, Domino, Block) + tonalSfx + NewBest

    const val PLAY_VARIANTS = 5
    const val DRAW_VARIANTS = 3
    private val PLAY_ORDER: IntArray = seededOrder(seed = 0xD011_3A01L, choices = PLAY_VARIANTS, rounds = 3)
    private val DRAW_ORDER: IntArray = seededOrder(seed = 0xD011_3A02L, choices = DRAW_VARIANTS, rounds = 4)
}

/** A stable value in -1..1 for ([seed], [index]); declaration-time only, never per frame. */
internal fun dominoesSeededUnit(seed: Long, index: Int): Float {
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
            val pick = ((dominoesSeededUnit(seed, round * choices + index) + 1f) * 0.5f * (index + 1)).toInt().coerceIn(0, index)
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
