package ge.yet.game.poker.audio

import ge.yet.game.miniapp.audio.AudioNote
import ge.yet.game.miniapp.audio.MidiNote
import ge.yet.game.miniapp.audio.audioProgram
import ge.yet.game.miniapp.audio.presets.AnalogBass
import ge.yet.game.miniapp.audio.presets.Explosion
import ge.yet.game.miniapp.audio.presets.GlassBell
import ge.yet.game.miniapp.audio.presets.PlacementClick
import ge.yet.game.miniapp.audio.presets.PowerUp
import ge.yet.game.miniapp.audio.presets.SoftPad
import ge.yet.game.miniapp.audio.presets.SuccessSweep
import ge.yet.game.miniapp.audio.presets.WoodenPlacementThock
import ge.yet.game.miniapp.audio.times
import ge.yet.game.pattern.degrade
import ge.yet.game.pattern.sequence

/**
 * The stage-3 stand-in for "Late lounge", built from the shared presets only: slow
 * `AnalogBass` steps on the beat and `SoftPad` chords in A minor at 70 BPM, with sparse
 * `GlassBell` accents that come in with the tension. The music sits at about 0.14 and drops
 * 3 dB while you have to act. The SFX are preset clicks, thocks and sweeps named for each
 * sound moment. The composer replaces this program; the names in [PokerAudio] stay.
 */
internal val PokerProgram = audioProgram {
    tempo(PokerScore.BPM)
    val tension = control(PokerAudio.Tension.value, default = PokerTension.BETWEEN_HANDS, range = 0f..1f)
    val presence = control(PokerAudio.Presence.value, default = 1f, range = 0f..1f)
    val backdrop = control(PokerAudio.Backdrop.value, default = 1f, range = 0f..1f)

    include(SoftPad(name = "poker_pad_voice", gain = 0.42f))
    include(AnalogBass(name = "poker_bass_voice", gain = 0.30f))
    include(GlassBell(name = "poker_bell_voice", gain = 0.24f))

    musicTrack("poker_pad") {
        instrument("poker_pad_voice")
        notes(PokerScore.PAD.map(MidiNote::of))
        gain(tension.map(0.12f, 0.14f) * backdrop.map(PokerAudio.ACTING_GAIN, 1f))
        pan(-0.10f)
        reverb(send = 0.22f)
    }
    musicTrack("poker_bass") {
        instrument("poker_bass_voice")
        notes(sequence(PokerScore.BASS.map { AudioNote.Pitched(MidiNote.of(it)) }))
        gain(tension.map(0.08f, 0.11f) * backdrop.map(PokerAudio.ACTING_GAIN, 1f))
        pan(0.04f)
    }
    musicTrack("poker_bell") {
        instrument("poker_bell_voice")
        notes(sequence(PokerScore.BELL.map { AudioNote.Pitched(MidiNote.of(it)) }).degrade(probability = 0.7f, seed = 0x0B0C_E701L))
        gain(tension.map(0f, 0.09f) * presence.map(0f, 1f) * backdrop.map(PokerAudio.ACTING_GAIN, 1f))
        pan(0.22f)
        reverb(send = 0.30f)
    }

    include(PlacementClick(name = PokerAudio.Deal.value, gain = 0.06f))
    include(WoodenPlacementThock(name = PokerAudio.Check.value, gain = 0.35f))
    PokerAudio.Chips.forEachIndexed { size, name -> include(PlacementClick(name = name.value, gain = 0.10f + 0.03f * size)) }
    PokerAudio.Raise.forEachIndexed { size, name -> include(PlacementClick(name = name.value, gain = 0.14f + 0.03f * size)) }
    include(WoodenPlacementThock(name = PokerAudio.AllIn.value, gain = 0.70f))
    include(WoodenPlacementThock(name = PokerAudio.Fold.value, gain = 0.22f))
    include(PlacementClick(name = PokerAudio.Flip.value, gain = 0.08f))
    include(SuccessSweep(name = PokerAudio.PotToYou.value, gain = 0.22f))
    include(PlacementClick(name = PokerAudio.PotToAi.value, gain = 0.12f))
    include(WoodenPlacementThock(name = PokerAudio.InvalidRaise.value, gain = 0.30f))
    include(Explosion(name = PokerAudio.Bust.value, seed = 0x0B0C_E702L, gain = 0.10f))
    include(PowerUp(name = PokerAudio.TableWon.value, gain = 0.28f))
}

/** The notes of [PokerProgram]: A minor (A B C D E F G). */
internal object PokerScore {
    const val BPM: Float = 70f

    /** Am, F, C, G chord tones, one held pad note each step. */
    val PAD: List<Int> = listOf(57, 60, 64, 53, 57, 60, 55, 59)

    /** Bass steps on the beat: A, E, C, E. */
    val BASS: List<Int> = listOf(33, 40, 36, 40)

    /** Glass accents, sparse. */
    val BELL: List<Int> = listOf(69, 76, 72, 81, 74, 67, 79, 71)

    /** Pitch classes of A minor. */
    val PITCH_CLASSES: Set<Int> = setOf(9, 11, 0, 2, 4, 5, 7)
}
