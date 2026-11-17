package ge.yet.game.checkers.audio

import ge.yet.game.miniapp.audio.AudioControlName
import ge.yet.game.miniapp.audio.SfxName

/** Typed control and SFX names of the Checkers program; only the audio adapter uses them. */
internal object CheckersAudio {
    /** The adaptive music layer: 0 is a calm full board, 1 is a capture chain with few pieces left. */
    val Intensity = AudioControlName("intensity")

    val Select = SfxName("select")
    val Step = SfxName("step")
    val Hop = SfxName("hop")
    val Blocked = SfxName("blocked")
    val King = SfxName("king")
    val Win = SfxName("win")
    val Loss = SfxName("loss")
    val Draw = SfxName("draw")
    val Stamp = SfxName("stamp")

    /** One mallet note per landing, two semitones higher each time (landing 1..[LANDING_NOTES]). */
    const val LANDING_NOTES = 8
    val Landings: List<SfxName> = List(LANDING_NOTES) { SfxName("landing_${it + 1}") }

    fun landing(count: Int): SfxName = Landings[(count - 1).coerceIn(0, LANDING_NOTES - 1)]

    /** The disc set down: [Step] plus seeded siblings with a small pitch and level offset each. */
    val StepVariants: List<SfxName> = listOf(Step) + List(STEP_VARIANTS - 1) { SfxName("step_${it + 2}") }

    /** The variant for the [play]th step of the session (0-based); never the same twice in a row. */
    fun stepVariant(play: Int): SfxName = StepVariants[STEP_ORDER[play.mod(STEP_ORDER.size)]]

    val allSfx: List<SfxName> =
        listOf(Select) + StepVariants + listOf(Hop, Blocked, King, Win, Loss, Draw, Stamp) + Landings

    const val STEP_VARIANTS = 5
    private val STEP_ORDER: IntArray = seededWalk(seed = 0xD4A6_3A01L, choices = STEP_VARIANTS, length = 12)
}

/** A stable value in -1..1 for ([seed], [index]); declaration-time only, never per frame. */
internal fun checkersSeededUnit(seed: Long, index: Int): Float {
    var value = seed xor (index.toLong() * -7046029254386353131L)
    value = (value xor (value ushr 30)) * -4658895280553007687L
    value = (value xor (value ushr 27)) * -7723592293110705685L
    value = value xor (value ushr 31)
    return ((value ushr 40).toDouble() / 16_777_215.0 * 2.0 - 1.0).toFloat()
}

/** A deterministic index walk over [choices] that never stays on the same index. */
private fun seededWalk(seed: Long, choices: Int, length: Int): IntArray {
    val walk = IntArray(length)
    for (index in 1 until length) {
        val step = 1 + ((checkersSeededUnit(seed, index) + 1f) * 0.5f * (choices - 1)).toInt().coerceIn(0, choices - 2)
        walk[index] = (walk[index - 1] + step) % choices
    }
    return walk
}
