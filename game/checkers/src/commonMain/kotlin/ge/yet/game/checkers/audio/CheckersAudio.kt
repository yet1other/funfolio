package ge.yet.game.checkers.audio

import ge.yet.game.miniapp.audio.SfxName

/** Typed SFX names of the Checkers program; only the audio adapter uses them. */
internal object CheckersAudio {
    val Select = SfxName("select")
    val Step = SfxName("step")
    val Hop = SfxName("hop")
    val Blocked = SfxName("blocked")
    val King = SfxName("king")
    val Win = SfxName("win")
    val Loss = SfxName("loss")
    val Draw = SfxName("draw")
    val Stamp = SfxName("stamp")

    /** One plucked note per landing, two semitones higher each time (landing 1..[LANDING_NOTES]). */
    const val LANDING_NOTES = 8
    val Landings: List<SfxName> = List(LANDING_NOTES) { SfxName("landing_${it + 1}") }

    fun landing(count: Int): SfxName = Landings[(count - 1).coerceIn(0, LANDING_NOTES - 1)]

    val allSfx: List<SfxName> = listOf(Select, Step, Hop, Blocked, King, Win, Loss, Draw, Stamp) + Landings
}
