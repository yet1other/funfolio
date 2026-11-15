package ge.yet.game.blockblast.audio

import ge.yet.game.miniapp.audio.NoiseColor
import ge.yet.game.miniapp.audio.OscillatorShape
import ge.yet.game.miniapp.audio.audioProgramFragment
import ge.yet.game.miniapp.audio.hz
import ge.yet.game.miniapp.audio.ms

/**
 * Original game-owned voices. Five ascending two-tone chimes replace the
 * legacy bundled `voice_*.mp3` files tier by tier: higher tiers sweep higher
 * with slightly longer tails, mirroring the old GOOD → UNBELIEVABLE
 * progression with synthesis instead of samples. Kept deliberately warm:
 * a single soft octave partial, no shimmer tails, low filter resonance —
 * spectral centroids still rise tier by tier, without glassy ringing.
 *
 * Plus two game-owned UI roles that no preset expresses: `clear_pop`
 * (pitched blip plus a seeded-noise transient, short release, safe under
 * rapid repetition) and `game_over` (single descending motif, ~300ms).
 */
internal object BlockBlastSfx {
    /** A plucked major chord on [root] Hz (root, third, fifth), with an optional octave voice. */
    private fun ge.yet.game.miniapp.audio.AudioProgramFragmentBuilder.clearChord(
        name: String,
        root: Int,
        secondVoice: Float,
        seed: Long,
    ) {
        sfx(name) {
            oscillator(OscillatorShape.TRIANGLE, gain = 0.11f)
            partial(ratio = 1.25f, gain = 0.06f)
            partial(ratio = 1.5f, gain = 0.06f)
            if (secondVoice > 0f) partial(ratio = 2.0f, gain = secondVoice)
            noise(NoiseColor.WHITE, gain = 0.012f, seed = seed)
            pitch(from = root.hz, to = root.hz, duration = 10.ms)
            envelope(attack = 1.ms, decay = 140.ms, sustain = 0.08f, release = 120.ms)
            lowPass(cutoff = 2_600.hz, resonance = 0.06f)
        }
    }

    val fragment = audioProgramFragment {
        sfx(BlockBlastAudio.VoiceGood.value) {
            oscillator(OscillatorShape.SINE, gain = 0.16f)
            oscillator(OscillatorShape.TRIANGLE, gain = 0.06f, detuneCents = 5f)
            partial(ratio = 2.01f, gain = 0.015f)
            pitch(from = 330.hz, to = 494.hz, duration = 150.ms)
            envelope(attack = 2.ms, decay = 30.ms, sustain = 0.26f, release = 90.ms)
            lowPass(cutoff = 1_600.hz, resonance = 0.08f)
        }
        sfx(BlockBlastAudio.VoiceGreat.value) {
            oscillator(OscillatorShape.SINE, gain = 0.16f)
            oscillator(OscillatorShape.TRIANGLE, gain = 0.07f, detuneCents = 6f)
            partial(ratio = 2.01f, gain = 0.018f)
            pitch(from = 392.hz, to = 587.hz, duration = 170.ms)
            envelope(attack = 2.ms, decay = 36.ms, sustain = 0.27f, release = 110.ms)
            lowPass(cutoff = 1_900.hz, resonance = 0.08f)
        }
        sfx(BlockBlastAudio.VoiceAmazing.value) {
            oscillator(OscillatorShape.SINE, gain = 0.16f)
            oscillator(OscillatorShape.TRIANGLE, gain = 0.07f, detuneCents = 7f)
            partial(ratio = 2.01f, gain = 0.020f)
            pitch(from = 440.hz, to = 659.hz, duration = 200.ms)
            envelope(attack = 3.ms, decay = 44.ms, sustain = 0.28f, release = 130.ms)
            lowPass(cutoff = 2_300.hz, resonance = 0.09f)
        }
        sfx(BlockBlastAudio.VoiceExcellent.value) {
            oscillator(OscillatorShape.SINE, gain = 0.17f)
            oscillator(OscillatorShape.TRIANGLE, gain = 0.08f, detuneCents = 8f)
            partial(ratio = 2.01f, gain = 0.022f)
            pitch(from = 523.hz, to = 784.hz, duration = 240.ms)
            envelope(attack = 3.ms, decay = 55.ms, sustain = 0.30f, release = 160.ms)
            lowPass(cutoff = 2_600.hz, resonance = 0.09f)
        }
        sfx(BlockBlastAudio.VoiceUnbelievable.value) {
            oscillator(OscillatorShape.SINE, gain = 0.17f)
            oscillator(OscillatorShape.TRIANGLE, gain = 0.08f, detuneCents = 10f)
            partial(ratio = 2.01f, gain = 0.025f)
            partial(ratio = 3.02f, gain = 0.012f)
            pitch(from = 523.hz, to = 1_046.hz, duration = 340.ms)
            envelope(attack = 4.ms, decay = 70.ms, sustain = 0.32f, release = 240.ms)
            lowPass(cutoff = 3_200.hz, resonance = 0.10f)
        }
        // Line clears: one plucked major chord, a scale step higher (and with a
        // second voice) for each extra line, so the reward rises with the event.
        clearChord(BlockBlastAudio.ClearOne.value, root = 392, secondVoice = 0f, seed = 8_048_411L)
        clearChord(BlockBlastAudio.ClearTwo.value, root = 440, secondVoice = 0.035f, seed = 8_048_412L)
        clearChord(BlockBlastAudio.ClearThree.value, root = 494, secondVoice = 0.05f, seed = 8_048_413L)
        // Pick up: a soft paper lift, a short filtered-noise rise.
        sfx(BlockBlastAudio.PickUp.value) {
            noise(NoiseColor.PINK, gain = 0.05f, seed = 5_120_771L)
            oscillator(OscillatorShape.SINE, gain = 0.03f)
            pitch(from = 300.hz, to = 520.hz, duration = 90.ms)
            envelope(attack = 18.ms, decay = 40.ms, sustain = 0f, release = 40.ms)
            bandPass(center = 1_400.hz, resonance = 0.12f)
        }
        // Ruler fills: a dry glass-like ping, one per newly lit line.
        sfx(BlockBlastAudio.RulerLit.value) {
            oscillator(OscillatorShape.SINE, gain = 0.09f)
            partial(ratio = 2.76f, gain = 0.02f)
            pitch(from = 1_568.hz, to = 1_568.hz, duration = 10.ms)
            envelope(attack = 1.ms, decay = 70.ms, sustain = 0f, release = 50.ms)
            highPass(cutoff = 500.hz)
        }
        // Invalid drop: a soft two-note downward slide.
        sfx(BlockBlastAudio.InvalidDrop.value) {
            oscillator(OscillatorShape.TRIANGLE, gain = 0.10f)
            pitch(from = 440.hz, to = 330.hz, duration = 160.ms)
            envelope(attack = 3.ms, decay = 60.ms, sustain = 0.2f, release = 80.ms)
            lowPass(cutoff = 1_400.hz, resonance = 0.06f)
        }
        // Board clear: a sustained major pad swell of about 900 ms.
        sfx(BlockBlastAudio.BoardClear.value) {
            oscillator(OscillatorShape.TRIANGLE, gain = 0.09f)
            oscillator(OscillatorShape.SAW, gain = 0.025f, detuneCents = 6f)
            partial(ratio = 1.25f, gain = 0.05f)
            partial(ratio = 1.5f, gain = 0.05f)
            partial(ratio = 2.0f, gain = 0.02f)
            pitch(from = 262.hz, to = 262.hz, duration = 10.ms)
            envelope(attack = 380.ms, decay = 180.ms, sustain = 0.5f, release = 340.ms)
            lowPass(cutoff = 2_000.hz, resonance = 0.08f)
        }
        sfx(BlockBlastAudio.GameOver.value) {
            oscillator(OscillatorShape.SINE, gain = 0.16f)
            oscillator(OscillatorShape.TRIANGLE, gain = 0.06f, detuneCents = -8f)
            pitch(from = 330.hz, to = 131.hz, duration = 300.ms)
            envelope(attack = 4.ms, decay = 80.ms, sustain = 0.40f, release = 240.ms)
            lowPass(cutoff = 1_200.hz, resonance = 0.10f)
        }
    }
}
