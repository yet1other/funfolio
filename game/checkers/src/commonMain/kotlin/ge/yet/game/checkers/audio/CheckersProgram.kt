package ge.yet.game.checkers.audio

import ge.yet.game.miniapp.audio.AudioNote
import ge.yet.game.miniapp.audio.AudioProgramBuilder
import ge.yet.game.miniapp.audio.MidiNote
import ge.yet.game.miniapp.audio.NoiseColor
import ge.yet.game.miniapp.audio.OscillatorShape
import ge.yet.game.miniapp.audio.SoundEffectBuilder
import ge.yet.game.miniapp.audio.audioProgram
import ge.yet.game.miniapp.audio.hz
import ge.yet.game.miniapp.audio.ms
import ge.yet.game.miniapp.audio.noteFrequency
import ge.yet.game.miniapp.audio.smoothNoise
import ge.yet.game.miniapp.audio.times
import ge.yet.game.pattern.CycleTime
import ge.yet.game.pattern.Pattern
import ge.yet.game.pattern.degrade
import ge.yet.game.pattern.humanize
import ge.yet.game.pattern.sequence
import ge.yet.game.pattern.shift
import ge.yet.game.pattern.slow
import ge.yet.game.pattern.stack
import ge.yet.game.pattern.swing
import kotlin.math.pow

/** Pitch of the first landing note (F4); each further landing is two semitones higher. */
internal const val LANDING_BASE_HZ = 349.23

internal fun landingHz(count: Int): Double = LANDING_BASE_HZ * 2.0.pow(2.0 * (count - 1) / 12.0)

/**
 * Checkers' original program: "a summer porch".
 *
 * Music is in G Mixolydian at 88 BPM: a wooden marimba plays two original 8-bar
 * tunes over a walking upright-style bass (G | F | C | G | C | Dm | F | G), with
 * a gently swung eighth feel and no kick drum. The marimba arrangement runs 48
 * bars (tune A, tune B, sparse A, fragments, A an octave down, sparse B) against
 * the bass's 32-bar walk/two-feel cycle. The `intensity` control fades in
 * off-beat plucked chord stabs and then a soft wood tick.
 *
 * Every voice is game-owned and decays to silence inside its slot, because the
 * engine ends music notes without a release. The SFX are discs on wood: flatter
 * and brighter than Chess. The tonal ones (landings, king, win, loss, draw) use
 * G Mixolydian notes; landings 1–4 (F, G, A, B) are in key, and the rare fifth
 * and sixth landings pass through C♯ and D♯ to keep the two-semitone rise.
 */
internal val CheckersProgram = audioProgram {
    tempo(CheckersScore.BPM)
    val intensity = control(CheckersAudio.Intensity.value, default = CheckersTension.OPENING, range = 0f..1f)

    instrument(MARIMBA) {
        oscillator(OscillatorShape.SINE, gain = 0.40f)
        partial(3.93f, gain = 0.12f) { envelope(attack = 1.ms, decay = 70.ms, sustain = 0f, release = 5.ms) }
        partial(9.6f, gain = 0.03f) { envelope(attack = 0.ms, decay = 18.ms, sustain = 0f, release = 3.ms) }
        envelope(attack = 1.ms, decay = 300.ms, sustain = 0f, release = 10.ms)
        lowPass(noteFrequency(ratio = 8f, offsetHz = 400f))
    }
    instrument(BASS) {
        oscillator(OscillatorShape.SINE, gain = 0.45f)
        oscillator(OscillatorShape.TRIANGLE, gain = 0.12f)
        partial(2f, gain = 0.15f) { envelope(attack = 1.ms, decay = 120.ms, sustain = 0f, release = 5.ms) }
        envelope(attack = 2.ms, decay = 640.ms, sustain = 0f, release = 10.ms)
        lowPass(700.hz)
    }
    instrument(PLUCK) {
        oscillator(OscillatorShape.TRIANGLE, gain = 0.18f)
        partial(2f, gain = 0.10f) { envelope(attack = 1.ms, decay = 120.ms, sustain = 0f, release = 5.ms) }
        partial(3f, gain = 0.05f) { envelope(attack = 1.ms, decay = 60.ms, sustain = 0f, release = 5.ms) }
        envelope(attack = 1.ms, decay = 280.ms, sustain = 0f, release = 10.ms)
        lowPass(noteFrequency(ratio = 5f, offsetHz = 300f))
    }
    instrument(TICK) {
        oscillator(OscillatorShape.SINE, gain = 0.20f)
        partial(2.4f, gain = 0.10f) { envelope(attack = 0.ms, decay = 12.ms, sustain = 0f, release = 3.ms) }
        envelope(attack = 0.ms, decay = 28.ms, sustain = 0f, release = 5.ms)
        lowPass(3_500.hz)
    }

    musicTrack("checkers_marimba") {
        instrument(MARIMBA)
        gain(intensity.map(0.24f, 0.29f))
        pan(smoothNoise(seed = 0xD4A6_0A11L, rate = 0.09.hz, range = -0.2f..0.2f))
        reverb(send = 0.18f)
        arrangement {
            section(cycles = 8, notes = CheckersScore.marimba(CheckersScore.TuneA))
            section(cycles = 8, notes = CheckersScore.marimba(CheckersScore.TuneB))
            section(cycles = 8, notes = CheckersScore.marimba(CheckersScore.TuneA, degrade = 0.3f, seed = 0xD4A6_0A21L))
            section(cycles = 8, notes = CheckersScore.marimba(CheckersScore.TuneA, degrade = 0.6f, seed = 0xD4A6_0A22L))
            section(cycles = 8, notes = CheckersScore.marimba(CheckersScore.TuneA, degrade = 0.2f, seed = 0xD4A6_0A23L), transposeSemitones = -12)
            section(cycles = 8, notes = CheckersScore.marimba(CheckersScore.TuneB, degrade = 0.25f, seed = 0xD4A6_0A24L))
        }
    }
    musicTrack("checkers_bass") {
        instrument(BASS)
        gain(intensity.map(0.28f, 0.32f))
        arrangement {
            section(cycles = 8, notes = CheckersScore.bass(CheckersScore.Walk, seed = 0xD4A6_0B01L))
            section(cycles = 8, notes = CheckersScore.bass(CheckersScore.Walk, seed = 0xD4A6_0B02L))
            section(cycles = 8, notes = CheckersScore.bass(CheckersScore.TwoFeel, seed = 0xD4A6_0B03L))
            section(cycles = 8, notes = CheckersScore.bass(CheckersScore.Walk, seed = 0xD4A6_0B04L).degrade(probability = 0.08f, seed = 0xD4A6_0B05L))
        }
    }
    musicTrack("checkers_comp") {
        instrument(PLUCK)
        // Off-beat chord stabs: barely there on a full board, clear when the board thins or a capture waits.
        gain(intensity.map(0f, 0.16f))
        pan(0.15f)
        reverb(send = 0.12f)
        notes(CheckersScore.comp().degrade(probability = 0.15f, seed = 0xD4A6_0C01L))
    }
    musicTrack("checkers_tick") {
        instrument(TICK)
        gain(intensity.map(0f, 1f) * intensity.map(0f, 0.13f))
        pan(-0.2f)
        notes(CheckersScore.tick().degrade(probability = 0.25f, seed = 0xD4A6_0D01L))
    }

    // ---- SFX: discs on a wooden board ----

    CheckersAudio.StepVariants.forEachIndexed { index, name ->
        val pitch = 1f + 0.035f * checkersSeededUnit(STEP_PITCH_SEED, index)
        val level = 1f + 0.09f * checkersSeededUnit(STEP_LEVEL_SEED, index)
        woodenDisc(name.value, bodyHz = 205f * pitch, endHz = 168f * pitch, level = 1.15f * level, holdMs = 40)
    }
    // A jumped disc: lighter and higher, quick enough for a long chain.
    woodenDisc(CheckersAudio.Hop.value, bodyHz = 262f, endHz = 232f, level = 0.8f, holdMs = 30)

    // Landings: a wooden mallet note per knot, F4 then up in whole tones.
    CheckersAudio.Landings.forEachIndexed { index, name ->
        sfx(name.value) {
            mallet(gain = 0.20f)
            val frequency = landingHz(index + 1)
            pitch(frequency.hz, frequency.hz, 380.ms)
            envelope(attack = 1.ms, decay = 420.ms, sustain = 0f, release = 40.ms)
            lowPass(4_000.hz)
        }
    }
    // A dull, very short muted knock with a falling contour, quieter than a step.
    sfx(CheckersAudio.Blocked.value) {
        oscillator(OscillatorShape.SINE, gain = 0.14f)
        partial(3.4f, gain = 0.025f) { envelope(attack = 0.ms, decay = 12.ms, sustain = 0f, release = 4.ms) }
        noise(NoiseColor.BROWN, seed = 0xD4B1L, gain = 0.025f)
        pitch(140.hz, 100.hz, 30.ms)
        envelope(attack = 1.ms, decay = 50.ms, sustain = 0f, release = 15.ms)
        lowPass(650.hz)
    }
    // Crowned: G4 struck, then D5 blooming in above it.
    sfx(CheckersAudio.King.value) {
        partial(1f, gain = 0.20f) { envelope(attack = 1.ms, decay = 240.ms, sustain = 0f, release = 20.ms) }
        partial(3.93f, gain = 0.05f) { envelope(attack = 0.ms, decay = 50.ms, sustain = 0f, release = 5.ms) }
        partial(FIFTH, gain = 0.22f) { envelope(attack = 70.ms, decay = 460.ms, sustain = 0f, release = 30.ms) }
        partial(FIFTH * 3.93f, gain = 0.04f) { envelope(attack = 70.ms, decay = 90.ms, sustain = 0f, release = 5.ms) }
        pitch(G4_HZ.hz, G4_HZ.hz, 600.ms)
        envelope(attack = 1.ms, sustain = 1f, release = 80.ms)
        lowPass(4_000.hz)
    }
    // A win: G4, A4, B4, D5, G5 rolling up on the mallet.
    sfx(CheckersAudio.Win.value) {
        rolledMallet(listOf(1f, 1.1225f, 1.2599f, 1.4983f, 2f), spacingMs = 150, decayMs = 480, gain = 0.13f)
        pitch(G4_HZ.hz, G4_HZ.hz, 1_150.ms)
        envelope(attack = 1.ms, sustain = 1f, release = 120.ms)
        lowPass(4_500.hz)
    }
    // A loss: D5, C5, A4, G4 stepping down, calm.
    sfx(CheckersAudio.Loss.value) {
        rolledMallet(listOf(1.4983f, 1.3348f, 1.1225f, 1f), spacingMs = 190, decayMs = 560, gain = 0.13f)
        pitch(G4_HZ.hz, G4_HZ.hz, 1_200.ms)
        envelope(attack = 1.ms, sustain = 1f, release = 120.ms)
        lowPass(3_000.hz)
    }
    // A draw: F-G-C, then G-A-D. Two suspended chords with no third.
    sfx(CheckersAudio.Draw.value) {
        listOf(0.8909f, 1f, 1.3348f).forEach { ratio ->
            partial(ratio, gain = 0.07f) { envelope(attack = 25.ms, decay = 650.ms, sustain = 0f, release = 30.ms) }
        }
        listOf(1f, 1.1225f, 1.4983f).forEach { ratio ->
            partial(ratio, gain = 0.07f) { envelope(attack = 420.ms, decay = 850.ms, sustain = 0f, release = 40.ms) }
        }
        pitch(G3_HZ.hz, G3_HZ.hz, 1_300.ms)
        envelope(attack = 1.ms, sustain = 1f, release = 120.ms)
        lowPass(2_200.hz)
    }
    // A paper stamp on a desk: a felt thump and a papery top, a little brighter than Chess's.
    sfx(CheckersAudio.Stamp.value) {
        oscillator(OscillatorShape.SINE, gain = 0.25f)
        partial(2.6f, gain = 0.05f) { envelope(attack = 0.ms, decay = 22.ms, sustain = 0f, release = 5.ms) }
        noise(NoiseColor.PINK, seed = 0xD45EL, gain = 0.06f)
        pitch(110.hz, 68.hz, 65.ms)
        envelope(attack = 1.ms, decay = 110.ms, sustain = 0f, release = 30.ms)
        lowPass(6_000.hz)
    }
    // A barely audible touch on a disc's rim.
    sfx(CheckersAudio.Select.value) {
        oscillator(OscillatorShape.SINE, gain = 0.06f)
        partial(3.1f, gain = 0.02f) { envelope(attack = 0.ms, decay = 10.ms, sustain = 0f, release = 4.ms) }
        noise(NoiseColor.PINK, seed = 0xD45CL, gain = 0.012f)
        pitch(420.hz, 390.hz, 25.ms)
        envelope(attack = 2.ms, decay = 25.ms, sustain = 0f, release = 12.ms)
        lowPass(2_400.hz)
    }

    musicBus {
        compressor(threshold = 0.5f, ratio = 2f, attack = 12.ms, release = 160.ms, makeupGain = 1f)
        limiter(ceiling = 0.8f, release = 100.ms)
    }
    sfxBus {
        limiter(ceiling = 0.9f, release = 60.ms)
    }
}

/** A flat wooden disc set down: a short body, a bright tock and a crisp edge click. */
private fun AudioProgramBuilder.woodenDisc(name: String, bodyHz: Float, endHz: Float, level: Float, holdMs: Int) {
    sfx(name) {
        oscillator(OscillatorShape.SINE, gain = 0.24f * level)
        partial(5.3f, gain = 0.09f * level) { envelope(attack = 1.ms, decay = 28.ms, sustain = 0f, release = 4.ms) }
        partial(12.6f, gain = 0.04f * level) { envelope(attack = 0.ms, decay = 6.ms, sustain = 0f, release = 3.ms) }
        partial(21f, gain = 0.015f * level) { envelope(attack = 0.ms, decay = 3.ms, sustain = 0f, release = 2.ms) }
        noise(NoiseColor.PINK, seed = 0xD15CL, gain = 0.03f * level)
        pitch(bodyHz.toDouble().hz, endHz.toDouble().hz, holdMs.ms)
        envelope(attack = 1.ms, decay = 70.ms, sustain = 0f, release = 30.ms)
        lowPass(6_000.hz)
    }
}

/** The wooden mallet bar: a fundamental, a tuned fourth-partial bloom and a short strike click. */
private fun SoundEffectBuilder.mallet(gain: Float) {
    oscillator(OscillatorShape.SINE, gain = gain)
    partial(3.93f, gain = gain * 0.35f) { envelope(attack = 1.ms, decay = 80.ms, sustain = 0f, release = 5.ms) }
    partial(9.6f, gain = gain * 0.1f) { envelope(attack = 0.ms, decay = 15.ms, sustain = 0f, release = 3.ms) }
}

/** Mallet notes at [ratios] rolled in one after another through longer attacks inside one SFX voice. */
private fun SoundEffectBuilder.rolledMallet(ratios: List<Float>, spacingMs: Int, decayMs: Int, gain: Float) {
    ratios.forEachIndexed { index, ratio ->
        val attack = if (index == 0) 1 else spacingMs * index
        partial(ratio, gain = gain) { envelope(attack = attack.ms, decay = decayMs.ms, sustain = 0f, release = 30.ms) }
        partial(ratio * 3.93f, gain = gain * 0.2f) { envelope(attack = attack.ms, decay = 60.ms, sustain = 0f, release = 5.ms) }
    }
}

private const val MARIMBA = "checkers_marimba"
private const val BASS = "checkers_bass"
private const val PLUCK = "checkers_pluck"
private const val TICK = "checkers_tick"
private const val STEP_PITCH_SEED = 0xD4A6_1001L
private const val STEP_LEVEL_SEED = 0xD4A6_1002L
private const val G3_HZ = 196.0
private const val G4_HZ = 392.0
private const val FIFTH = 1.4983f

/** The original score of the Checkers music, in G Mixolydian. */
internal object CheckersScore {
    const val BPM = 88f

    /** A note at [step] of an eighth-note grid. */
    class Hit(val step: Int, val midi: Int, val velocity: Float)

    private fun h(step: Int, midi: Int, velocity: Float = 0.7f) = Hit(step, midi, velocity)

    // Two 8-bar marimba tunes on an eighth grid (64 steps).
    val TuneA = listOf(
        h(0, 74, 0.82f), h(2, 71), h(4, 67), h(6, 69, 0.6f), h(7, 71, 0.62f),
        h(8, 72, 0.8f), h(12, 69), h(14, 65, 0.6f),
        h(16, 67, 0.78f), h(18, 72), h(20, 76, 0.74f), h(22, 74, 0.62f), h(23, 72, 0.58f),
        h(24, 71, 0.8f), h(28, 67, 0.66f),
        h(32, 76, 0.82f), h(34, 79, 0.72f), h(36, 76), h(38, 72, 0.62f),
        h(40, 74, 0.8f), h(44, 77, 0.7f), h(46, 76, 0.6f),
        h(48, 72, 0.78f), h(50, 69), h(52, 72, 0.66f),
        h(56, 71, 0.8f), h(58, 74, 0.66f), h(60, 67, 0.72f),
    )
    val TuneB = listOf(
        h(2, 67, 0.66f), h(3, 69, 0.6f), h(4, 71, 0.78f),
        h(8, 69, 0.74f), h(10, 72), h(11, 69, 0.58f), h(12, 65, 0.68f),
        h(18, 64, 0.66f), h(19, 67, 0.6f), h(20, 72, 0.78f),
        h(26, 74, 0.7f), h(27, 71, 0.6f), h(28, 67, 0.74f),
        h(32, 67, 0.76f), h(34, 72), h(35, 76, 0.62f), h(36, 79, 0.78f),
        h(42, 77, 0.7f), h(43, 76, 0.6f), h(44, 74, 0.74f),
        h(48, 69, 0.74f), h(50, 72), h(52, 77, 0.72f), h(54, 76, 0.6f),
        h(56, 74, 0.76f), h(58, 71, 0.66f), h(60, 67, 0.74f),
    )

    // The walking bass, one quarter note a beat: G | F | C | G | C | Dm | F | G.
    val Walk = listOf(
        43, 47, 50, 52, 41, 45, 48, 45, 48, 52, 43, 45, 43, 50, 47, 38,
        36, 40, 43, 45, 38, 41, 45, 48, 41, 45, 48, 50, 43, 50, 47, 41,
    )
    // The same harmony in half notes, for a lighter section.
    val TwoFeel = listOf(43, 50, 41, 48, 48, 43, 43, 50, 36, 43, 38, 45, 41, 48, 43, 47)

    // Off-beat stab dyads (beats 2 and 4) for each of the eight bars.
    val CompDyads = listOf(59 to 62, 57 to 60, 60 to 64, 59 to 62, 60 to 64, 62 to 65, 57 to 60, 59 to 62)

    val allMidi: List<Int>
        get() = TuneA.map { it.midi } + TuneB.map { it.midi } + Walk + TwoFeel +
            CompDyads.flatMap { listOf(it.first, it.second) } + listOf(TICK_MIDI)

    private const val TICK_MIDI = 91
    private val HUMANIZE = CycleTime.of(1, 192)
    private val SWING = CycleTime.of(1, 48)

    fun marimba(tune: List<Hit>, degrade: Float = 0f, seed: Long = 0L): Pattern<AudioNote> {
        val line = grid(64, tune.associate { it.step to AudioNote.Pitched(MidiNote.of(it.midi), it.velocity) }).slow(8)
        val varied = if (degrade > 0f) line.degrade(probability = degrade, seed = seed) else line
        // Humanize is signed; the shift keeps every offset late so no note slips back before its section.
        return varied.swing(subdivisions = 8, amount = SWING).humanize(maxOffset = HUMANIZE, seed = 0xD4A6_0A01L).shift(HUMANIZE)
    }

    fun bass(line: List<Int>, seed: Long): Pattern<AudioNote> {
        val notes = line.mapIndexed { index, midi ->
            val accent = if (index % (line.size / 8) == 0) 0.86f else 0.7f
            AudioNote.Pitched(MidiNote.of(midi), (accent + 0.08f * checkersSeededUnit(seed, index)).coerceIn(0f, 1f))
        }
        return sequence(notes).slow(8)
    }

    fun comp(): Pattern<AudioNote> {
        val lower = mutableMapOf<Int, AudioNote>()
        val upper = mutableMapOf<Int, AudioNote>()
        CompDyads.forEachIndexed { bar, (low, high) ->
            listOf(2, 6).forEach { beat ->
                lower[bar * 8 + beat] = AudioNote.Pitched(MidiNote.of(low), 0.62f)
                upper[bar * 8 + beat] = AudioNote.Pitched(MidiNote.of(high), 0.56f)
            }
        }
        return stack(grid(64, lower), grid(64, upper)).slow(8).swing(subdivisions = 8, amount = SWING)
    }

    fun tick(): Pattern<AudioNote> = grid(
        8,
        mapOf(
            1 to AudioNote.Pitched(MidiNote.of(TICK_MIDI), 0.35f),
            3 to AudioNote.Pitched(MidiNote.of(TICK_MIDI), 0.7f),
            5 to AudioNote.Pitched(MidiNote.of(TICK_MIDI), 0.4f),
            7 to AudioNote.Pitched(MidiNote.of(TICK_MIDI), 0.7f),
        ),
    ).swing(subdivisions = 8, amount = SWING)

    /** One cycle of [steps] equal slots, rests where [hits] has no note. */
    private fun grid(steps: Int, hits: Map<Int, AudioNote>): Pattern<AudioNote> =
        sequence(List(steps) { hits[it] ?: AudioNote.Rest })
}
