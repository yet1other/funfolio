package ge.yet.game.checkers.audio

import ge.yet.game.miniapp.audio.NoiseColor
import ge.yet.game.miniapp.audio.OscillatorShape
import ge.yet.game.miniapp.audio.audioProgram
import ge.yet.game.miniapp.audio.hz
import ge.yet.game.miniapp.audio.ms
import ge.yet.game.miniapp.audio.presets.PlacementClick
import ge.yet.game.miniapp.audio.presets.PowerUp
import ge.yet.game.miniapp.audio.presets.SoftRain
import ge.yet.game.miniapp.audio.presets.SuccessSweep
import kotlin.math.pow

/** Pitch of the first landing note (G4); each further landing is two semitones higher. */
internal const val LANDING_BASE_HZ = 392.0

internal fun landingHz(count: Int): Double = LANDING_BASE_HZ * 2.0.pow(2.0 * (count - 1) / 12.0)

/**
 * Checkers' original program, presets first per the brief's sound table: SoftRain
 * at low density as the ambience (distinct from Chess's ForestNight), PlacementClick
 * for select, PowerUp for the king, SuccessSweep for a win. Game declarations only
 * where no preset fits: the step (a disc tap, higher and shorter than Chess's
 * thock), the plucked landing notes, the hop, the blocked tone (Chess's family, a
 * different contour), the loss and draw tones and the new-best stamp.
 */
internal val CheckersProgram = audioProgram {
    tempo(76f)
    include(SoftRain(name = "checkers_rain", seed = 0xD4A6L, gain = 0.22f, density = 0.12f, stereo = 0.6f))

    include(PlacementClick(name = CheckersAudio.Select.value, gain = 0.22f))
    include(PowerUp(name = CheckersAudio.King.value, gain = 0.30f))
    include(SuccessSweep(name = CheckersAudio.Win.value, gain = 0.34f))

    sfx(CheckersAudio.Step.value) {
        oscillator(OscillatorShape.SINE, gain = 0.20f)
        noise(NoiseColor.PINK, seed = 0xD15CL, gain = 0.05f)
        pitch(260.hz, 150.hz, 45.ms)
        envelope(attack = 1.ms, decay = 26.ms, sustain = 0.06f, release = 36.ms)
        lowPass(1_400.hz, resonance = 0.08f)
    }
    CheckersAudio.Landings.forEachIndexed { index, name ->
        sfx(name.value) {
            oscillator(OscillatorShape.TRIANGLE, gain = 0.16f)
            oscillator(OscillatorShape.SAW, gain = 0.05f, detuneCents = 4f)
            val f = landingHz(index + 1)
            pitch(f.hz, f.hz, 1.ms)
            envelope(attack = 1.ms, decay = 140.ms, sustain = 0.05f, release = 160.ms)
            lowPass(2_600.hz, resonance = 0.12f)
        }
    }
    sfx(CheckersAudio.Hop.value) {
        oscillator(OscillatorShape.SINE, gain = 0.18f)
        noise(NoiseColor.BROWN, seed = 0xD40FL, gain = 0.04f)
        pitch(200.hz, 120.hz, 40.ms)
        envelope(attack = 1.ms, decay = 22.ms, sustain = 0.05f, release = 30.ms)
    }
    sfx(CheckersAudio.Blocked.value) {
        oscillator(OscillatorShape.TRIANGLE, gain = 0.16f)
        oscillator(OscillatorShape.SQUARE, gain = 0.035f)
        pitch(165.hz, 110.hz, 130.ms)
        envelope(attack = 2.ms, decay = 80.ms, sustain = 0.2f, release = 90.ms)
        lowPass(560.hz, resonance = 0.10f)
    }
    sfx(CheckersAudio.Loss.value) {
        oscillator(OscillatorShape.TRIANGLE, gain = 0.14f)
        oscillator(OscillatorShape.SINE, gain = 0.08f, detuneCents = 316f)
        pitch(294.hz, 196.hz, 420.ms)
        envelope(attack = 20.ms, decay = 220.ms, sustain = 0.35f, release = 380.ms)
        lowPass(1_500.hz, resonance = 0.08f)
    }
    sfx(CheckersAudio.Draw.value) {
        oscillator(OscillatorShape.TRIANGLE, gain = 0.12f)
        oscillator(OscillatorShape.SINE, gain = 0.07f, detuneCents = 498f)
        pitch(247.hz, 262.hz, 300.ms)
        envelope(attack = 40.ms, decay = 220.ms, sustain = 0.4f, release = 420.ms)
        lowPass(1_700.hz, resonance = 0.08f)
    }
    sfx(CheckersAudio.Stamp.value) {
        oscillator(OscillatorShape.SINE, gain = 0.24f)
        noise(NoiseColor.PINK, seed = 0xD45EL, gain = 0.08f)
        pitch(130.hz, 65.hz, 90.ms)
        envelope(attack = 1.ms, decay = 70.ms, sustain = 0.1f, release = 90.ms)
        lowPass(1_400.hz, resonance = 0.12f)
    }

    musicBus {
        compressor(threshold = 0.6f, ratio = 2f, attack = 10.ms, release = 120.ms, makeupGain = 1f)
        limiter(ceiling = 0.85f, release = 80.ms)
    }
    sfxBus {
        limiter(ceiling = 0.95f, release = 55.ms)
    }
}
