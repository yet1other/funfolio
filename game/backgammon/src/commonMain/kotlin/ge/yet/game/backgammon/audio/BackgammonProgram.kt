package ge.yet.game.backgammon.audio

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
import ge.yet.game.miniapp.audio.times
import ge.yet.game.pattern.CycleTime
import ge.yet.game.pattern.Pattern
import ge.yet.game.pattern.degrade
import ge.yet.game.pattern.humanize
import ge.yet.game.pattern.sequence
import ge.yet.game.pattern.shift
import ge.yet.game.pattern.slow
import ge.yet.game.pattern.stack
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow

/**
 * Backgammon's original program: "a courtyard at dusk".
 *
 * Music is in A Phrygian dominant (A B♭ C♯ D E F G) at 76 BPM with no drum kit.
 * A plucked, fretless-lute voice plays four original four-bar phrases (a call, an
 * answer that falls B♭ to A, a low reflection and a sparse coda) over a slow A–E
 * drone that swells and fades every two bars. The pluck arrangement runs 42 bars,
 * with seeded degradations, humanized timing and silent bars; the drone runs 18 bars,
 * the frame drum 16 and the dulcimer 20, so the four only line up again after hours.
 * The `tension` control brings in a soft frame-drum tap (a checker on the bar, blots
 * in reach) and then a high hammered-dulcimer line (a close race). The `presence`
 * control thins the music while the AI thinks: those two layers drop out and the pluck
 * softens to 60 %; the drone carries on.
 *
 * Every voice is game-owned and decays to silence inside its slot, because the
 * engine ends a music note at its slot without a release. The SFX are wood, felt and
 * paper; the tonal ones (the cadences and bells) are in the music's key and voice.
 *
 * Two techniques work around a single trigger with no internal delay:
 * - a rolled cadence starts each later note with a longer attack, as Chess does;
 * - the dice clicks and the bell strike are equal-spaced partial combs: partials
 *   [spacing] apart in ratio add up in phase once per `1 / (spacing * base Hz)` seconds,
 *   so a comb under a delayed attack sounds as short clicks after that delay.
 */
internal val BackgammonProgram = audioProgram {
    tempo(BackgammonScore.BPM)
    val tension = control(BackgammonAudio.Tension.value, default = BackgammonTension.OPENING, range = 0f..1f)
    // 1 while the player acts; the adapter fades it to 0 while the AI thinks.
    val presence = control(BackgammonAudio.Presence.value, default = 1f, range = 0f..1f)

    instrument(PLUCK) {
        oscillator(OscillatorShape.SINE, gain = 0.26f)
        partial(2f, gain = 0.20f) { envelope(attack = 1.ms, decay = 520.ms, sustain = 0f, release = 10.ms) }
        partial(3f, gain = 0.12f) { envelope(attack = 1.ms, decay = 260.ms, sustain = 0f, release = 10.ms) }
        partial(4.01f, gain = 0.07f) { envelope(attack = 1.ms, decay = 150.ms, sustain = 0f, release = 5.ms) }
        partial(5.02f, gain = 0.045f) { envelope(attack = 1.ms, decay = 90.ms, sustain = 0f, release = 5.ms) }
        partial(6.04f, gain = 0.032f) { envelope(attack = 0.ms, decay = 45.ms, sustain = 0f, release = 5.ms) }
        envelope(attack = 3.ms, decay = 1_400.ms, sustain = 0f, release = 20.ms)
        lowPass(noteFrequency(ratio = 6f, offsetHz = 300f))
    }
    instrument(DRONE) {
        // Two sines 3.6 cents apart give the slow beat that detuned oscillators and a vibrato
        // would, without a per-sample pitch computation; the third partial stands in for a triangle.
        oscillator(OscillatorShape.SINE, gain = 0.30f)
        partial(1.0021f, gain = 0.28f)
        partial(3f, gain = 0.03f)
        envelope(attack = 1_800.ms, decay = 4_200.ms, sustain = 0f, release = 60.ms)
        lowPass(600.hz, resonance = 0.05f)
    }
    instrument(FRAME_DRUM) {
        oscillator(OscillatorShape.SINE, gain = 0.30f)
        partial(1.59f, gain = 0.12f) { envelope(attack = 1.ms, decay = 120.ms, sustain = 0f, release = 5.ms) }
        partial(2.14f, gain = 0.07f) { envelope(attack = 1.ms, decay = 70.ms, sustain = 0f, release = 5.ms) }
        partial(2.65f, gain = 0.04f) { envelope(attack = 0.ms, decay = 40.ms, sustain = 0f, release = 5.ms) }
        noise(NoiseColor.PINK, seed = 0xB6A6_0D51L, gain = 0.02f)
        envelope(attack = 2.ms, decay = 260.ms, sustain = 0f, release = 10.ms)
        lowPass(1_800.hz)
    }
    instrument(DULCIMER) {
        // The double course: a second string 10 cents sharp, as a partial (no per-sample detune).
        oscillator(OscillatorShape.SINE, gain = 0.16f)
        partial(1.0058f, gain = 0.16f)
        partial(2f, gain = 0.08f) { envelope(attack = 1.ms, decay = 400.ms, sustain = 0f, release = 10.ms) }
        partial(3.01f, gain = 0.04f) { envelope(attack = 1.ms, decay = 180.ms, sustain = 0f, release = 5.ms) }
        partial(4.1f, gain = 0.02f) { envelope(attack = 0.ms, decay = 60.ms, sustain = 0f, release = 5.ms) }
        partial(7.3f, gain = 0.01f) { envelope(attack = 0.ms, decay = 12.ms, sustain = 0f, release = 3.ms) }
        envelope(attack = 1.ms, decay = 1_100.ms, sustain = 0f, release = 20.ms)
        lowPass(noteFrequency(ratio = 5f, offsetHz = 500f))
    }

    musicTrack("backgammon_pluck") {
        instrument(PLUCK)
        gain(tension.map(0.30f, 0.34f) * presence.map(0.6f, 1f))
        pan(-0.05f)
        reverb(send = 0.22f)
        arrangement {
            section(cycles = 4, notes = BackgammonScore.pluck(BackgammonScore.Call))
            section(cycles = 4, notes = BackgammonScore.pluck(BackgammonScore.Answer))
            section(cycles = 4, notes = BackgammonScore.pluck(BackgammonScore.Call, degrade = 0.2f, seed = 0xB6A6_0A21L))
            section(cycles = 4, notes = BackgammonScore.pluck(BackgammonScore.Reflection))
            section(cycles = 1, muted = true)
            section(cycles = 4, notes = BackgammonScore.pluck(BackgammonScore.Answer, degrade = 0.25f, seed = 0xB6A6_0A22L))
            section(cycles = 4, notes = BackgammonScore.pluck(BackgammonScore.Coda))
            section(cycles = 2, muted = true)
            section(cycles = 4, notes = BackgammonScore.pluck(BackgammonScore.Reflection, degrade = 0.2f, seed = 0xB6A6_0A23L))
            section(cycles = 4, notes = BackgammonScore.pluck(BackgammonScore.Call, degrade = 0.3f, seed = 0xB6A6_0A24L))
            section(cycles = 4, notes = BackgammonScore.pluck(BackgammonScore.Coda, degrade = 0.1f, seed = 0xB6A6_0A25L))
            section(cycles = 3, muted = true)
        }
    }
    musicTrack("backgammon_drone") {
        instrument(DRONE)
        gain(tension.map(0.15f, 0.19f))
        reverb(send = 0.12f)
        arrangement {
            section(cycles = 8, notes = BackgammonScore.phrase(bars = 8, stepsPerBar = 1, notes = BackgammonScore.DroneOne))
            section(cycles = 8, notes = BackgammonScore.phrase(bars = 8, stepsPerBar = 1, notes = BackgammonScore.DroneTwo))
            section(cycles = 2, muted = true)
        }
    }
    musicTrack("backgammon_frame_drum") {
        instrument(FRAME_DRUM)
        // Nearly silent at the opening level, a soft tap with a checker on the bar or blots in reach.
        gain(tension.map(0f, 1f) * tension.map(0f, 0.5f) * presence.map(0f, 1f))
        pan(-0.12f)
        reverb(send = 0.10f)
        arrangement {
            val taps = BackgammonScore.phrase(bars = 2, stepsPerBar = 8, notes = BackgammonScore.Taps)
            section(cycles = 8, notes = taps.degrade(probability = 0.12f, seed = 0xB6A6_0B01L))
            section(cycles = 6, notes = taps.degrade(probability = 0.35f, seed = 0xB6A6_0B02L))
            section(cycles = 2, muted = true)
        }
    }
    musicTrack("backgammon_dulcimer") {
        instrument(DULCIMER)
        // Only near the top of the range: a close race, or a crowded, dangerous board.
        // The drum and the dulcimer drop out while the AI thinks; the drone carries on.
        gain(tension.map(0f, 1f) * tension.map(0f, 1f) * tension.map(0f, 0.26f) * presence.map(0f, 1f))
        pan(0.25f)
        reverb(send = 0.30f)
        arrangement {
            val line = BackgammonScore.phrase(bars = 4, stepsPerBar = 8, notes = BackgammonScore.Dulcimer)
                .humanize(maxOffset = CycleTime.of(1, 128), seed = 0xB6A6_0C02L)
                .shift(CycleTime.of(1, 128))
            section(cycles = 8, notes = line.degrade(probability = 0.2f, seed = 0xB6A6_0C03L))
            section(cycles = 8, notes = line.degrade(probability = 0.45f, seed = 0xB6A6_0C04L))
            section(cycles = 4, muted = true)
        }
    }

    // ---- SFX: wood, felt and paper ----

    BackgammonAudio.RollVariants.forEachIndexed { index, name -> diceRoll(name.value, index) }

    // The checker slid onto the paper and set down: a low, round thock.
    BackgammonAudio.MoveVariants.forEachIndexed { index, name ->
        val pitch = 1f + 0.04f * backgammonSeededUnit(MOVE_PITCH_SEED, index)
        val level = 1f + 0.08f * backgammonSeededUnit(MOVE_LEVEL_SEED, index)
        woodenChecker(name.value, bodyHz = MOVE_BODY_HZ * pitch, endHz = MOVE_END_HZ * pitch, level = level, seed = 0xB6A6_2000L + index)
    }
    // Entering from the bar: the same checker, a little higher.
    woodenChecker(
        BackgammonAudio.Enter.value, bodyHz = MOVE_BODY_HZ * ENTER_LIFT, endHz = MOVE_END_HZ * ENTER_LIFT, level = 1f, seed = 0xB6A6_2101L,
    )
    // A hit: a brighter, harder knock, then a short paper slap as the blot leaves.
    sfx(BackgammonAudio.Hit.value) {
        oscillator(OscillatorShape.SINE, gain = 0.24f)
        partial(3.3f, gain = 0.10f) { envelope(attack = 1.ms, decay = 30.ms, sustain = 0f, release = 5.ms) }
        partial(6.1f, gain = 0.05f) { envelope(attack = 0.ms, decay = 14.ms, sustain = 0f, release = 3.ms) }
        listOf(14.2f, 17.9f, 21.3f, 25.8f, 29.6f).forEach { ratio ->
            partial(ratio, gain = 0.026f) { envelope(attack = 22.ms, decay = 32.ms, sustain = 0f, release = 5.ms) }
        }
        noise(NoiseColor.PINK, seed = 0xB6A6_2201L, gain = 0.07f)
        pitch(186.hz, 158.hz, 45.ms)
        envelope(attack = 1.ms, decay = 140.ms, sustain = 0f, release = 30.ms)
        lowPass(7_000.hz)
    }
    // Bearing off: a soft slide of the checker into the tray, rising a little.
    sfx(BackgammonAudio.BearOff.value) {
        oscillator(OscillatorShape.SINE, gain = 0.16f)
        partial(2.5f, gain = 0.05f) { envelope(attack = 8.ms, decay = 80.ms, sustain = 0f, release = 5.ms) }
        noise(NoiseColor.PINK, seed = 0xB6A6_2301L, gain = 0.05f)
        pitch(150.hz, 205.hz, 160.ms)
        envelope(attack = 12.ms, decay = 170.ms, sustain = 0f, release = 30.ms)
        lowPass(2_200.hz)
    }
    // Refused: a dull, very short muted knock, well under a move.
    sfx(BackgammonAudio.Illegal.value) {
        oscillator(OscillatorShape.SINE, gain = 0.13f)
        partial(2.9f, gain = 0.025f) { envelope(attack = 0.ms, decay = 12.ms, sustain = 0f, release = 3.ms) }
        noise(NoiseColor.BROWN, seed = 0xB6A6_2401L, gain = 0.025f)
        pitch(98.hz, 80.hz, 35.ms)
        envelope(attack = 1.ms, decay = 55.ms, sustain = 0f, release = 15.ms)
        lowPass(520.hz)
    }
    // No legal move: one low felt tap.
    sfx(BackgammonAudio.NoMove.value) {
        oscillator(OscillatorShape.SINE, gain = 0.19f)
        partial(2.3f, gain = 0.05f) { envelope(attack = 1.ms, decay = 40.ms, sustain = 0f, release = 5.ms) }
        noise(NoiseColor.BROWN, seed = 0xB6A6_2501L, gain = 0.04f)
        pitch(78.hz, 66.hz, 60.ms)
        envelope(attack = 3.ms, decay = 110.ms, sustain = 0f, release = 30.ms)
        lowPass(650.hz)
    }
    // A very quiet felt touch.
    sfx(BackgammonAudio.Select.value) {
        oscillator(OscillatorShape.SINE, gain = 0.06f)
        partial(3.1f, gain = 0.015f) { envelope(attack = 0.ms, decay = 10.ms, sustain = 0f, release = 3.ms) }
        noise(NoiseColor.BROWN, seed = 0xB6A6_2601L, gain = 0.012f)
        pitch(260.hz, 235.hz, 25.ms)
        envelope(attack = 2.ms, decay = 28.ms, sustain = 0f, release = 12.ms)
        lowPass(1_400.hz)
    }
    // A felt-and-paper stamp for a level beaten the first time.
    sfx(BackgammonAudio.NewBest.value) {
        oscillator(OscillatorShape.SINE, gain = 0.24f)
        partial(2.1f, gain = 0.06f) { envelope(attack = 0.ms, decay = 22.ms, sustain = 0f, release = 5.ms) }
        noise(NoiseColor.PINK, seed = 0xB6A6_2701L, gain = 0.07f)
        pitch(105.hz, 58.hz, 75.ms)
        envelope(attack = 1.ms, decay = 130.ms, sustain = 0f, release = 30.ms)
        lowPass(5_200.hz)
    }

    // ---- Tonal SFX: the pluck voice in A Phrygian dominant ----

    // A single win: C♯4, E4, A4 rolled up to the tonic.
    rolledCadence(BackgammonAudio.Win.value, BackgammonScore.WinCadence, spacingMs = 150, decayMs = 650, gain = 0.15f)
    // A gammon: A3, C♯4, E4, A4, then the bell on E5.
    rolledCadence(BackgammonAudio.WinGammon.value, BackgammonScore.GammonCadence, spacingMs = 150, decayMs = 700, gain = 0.16f)
    struckBell(BackgammonAudio.Bell.value, midi = BackgammonScore.BELL, strikeMs = 640, decayMs = 1_900, level = 1f)
    // A backgammon: E3, A3, C♯4, E4, A4, then a larger bell on A5 with its lower octave.
    rolledCadence(BackgammonAudio.WinBackgammon.value, BackgammonScore.BackgammonCadence, spacingMs = 140, decayMs = 760, gain = 0.17f)
    struckBell(BackgammonAudio.BellLarge.value, midi = BackgammonScore.BELL_LARGE, strikeMs = 740, decayMs = 2_300, level = 1.2f)
    // A loss: D4, C♯4, B♭3, A3, a calm fall onto the tonic.
    rolledCadence(
        BackgammonAudio.Loss.value, BackgammonScore.LossCadence, spacingMs = 230, decayMs = 700, gain = 0.12f, cutoffHz = 2_200.0,
    )

    musicBus {
        compressor(threshold = 0.5f, ratio = 2f, attack = 15.ms, release = 200.ms, makeupGain = 1f)
        limiter(ceiling = 0.8f, release = 120.ms)
    }
    sfxBus {
        limiter(ceiling = 0.9f, release = 60.ms)
    }
}

/**
 * Two dice shaken in a cup, thrown, clicking on the felt and settling. One voice:
 * a burst of seeded cup-rattle partials that dies in about a quarter second, and two
 * Hann-weighted partial combs (one per die) whose delayed attacks bring their clicks in
 * as the rattle ends. The base pitch rises, so the bounces come closer as the dice settle.
 * Every value is seeded by [index]: the eight variants differ in rattle, bounce rate and click colour.
 */
private fun AudioProgramBuilder.diceRoll(name: String, index: Int) {
    fun unit(salt: Long) = backgammonSeededUnit(ROLL_SEED + salt, index)
    val baseHz = 9.2f * (1f + 0.06f * unit(1))
    val endHz = baseHz * (1.45f + 0.10f * unit(2))
    val holdMs = 600 + (30 * unit(3)).toInt()
    sfx(name) {
        repeat(SHAKE_PARTIALS) { partialIndex ->
            val hz = 1_350f + 650f * backgammonSeededUnit(ROLL_SEED + 10 + index, partialIndex)
            partial(hz / baseHz, gain = 0.034f) {
                envelope(attack = 1.ms, decay = (230 + (30 * unit(4)).toInt()).ms, sustain = 0f, release = 5.ms)
            }
        }
        clickComb(
            centerHz = 1_480f * (1f + 0.08f * unit(5)), baseHz = baseHz, spacing = 1f + 0.08f * unit(6),
            gain = 0.30f, attackMs = 255 + (20 * unit(7)).toInt(), decayMs = 330,
        )
        clickComb(
            centerHz = 1_950f * (1f + 0.08f * unit(8)), baseHz = baseHz, spacing = 0.74f + 0.06f * unit(9),
            gain = 0.25f, attackMs = 295 + (20 * unit(10)).toInt(), decayMs = 290,
        )
        noise(NoiseColor.BROWN, seed = ROLL_SEED + 100 + index, gain = 0.02f)
        pitch(baseHz.toDouble().hz, endHz.toDouble().hz, holdMs.ms)
        envelope(attack = 1.ms, decay = 900.ms, sustain = 0f, release = 60.ms)
        highPass(180.hz)
        lowPass(4_500.hz)
    }
}

/** [COMB_PARTIALS] Hann-weighted partials around [centerHz], [spacing] apart in ratio: one click per comb period. */
private fun SoundEffectBuilder.clickComb(centerHz: Float, baseHz: Float, spacing: Float, gain: Float, attackMs: Int, decayMs: Int) {
    val center = centerHz / baseHz
    val weights = List(COMB_PARTIALS) { k -> (0.5 - 0.5 * cos(2.0 * PI * (k + 1) / (COMB_PARTIALS + 1))).toFloat() }
    val total = weights.sum()
    weights.forEachIndexed { k, weight ->
        val ratio = center + (k - (COMB_PARTIALS - 1) / 2f) * spacing
        partial(ratio, gain = 2f * gain * weight / total) {
            envelope(attack = attackMs.ms, decay = decayMs.ms, sustain = 0f, release = 5.ms)
        }
    }
}

/** A checker set down: [bodyHz] falls to [endHz]; partial ratios give the disc's body and the paper under it. */
private fun AudioProgramBuilder.woodenChecker(name: String, bodyHz: Float, endHz: Float, level: Float, seed: Long) {
    sfx(name) {
        oscillator(OscillatorShape.SINE, gain = 0.30f * level)
        partial(2.62f, gain = 0.11f * level) { envelope(attack = 1.ms, decay = 40.ms, sustain = 0f, release = 5.ms) }
        partial(5.1f, gain = 0.05f * level) { envelope(attack = 1.ms, decay = 22.ms, sustain = 0f, release = 5.ms) }
        partial(11.7f, gain = 0.02f * level) { envelope(attack = 0.ms, decay = 6.ms, sustain = 0f, release = 3.ms) }
        noise(NoiseColor.PINK, seed = seed, gain = 0.035f * level)
        pitch(bodyHz.toDouble().hz, endHz.toDouble().hz, 60.ms)
        envelope(attack = 2.ms, decay = 120.ms, sustain = 0f, release = 40.ms)
        lowPass(3_800.hz)
    }
}

/**
 * Plucked [midiNotes] rolled in one after another with the pluck's
 * partials: each later note swells in over a longer attack, the only way to sequence
 * notes inside one SFX voice.
 */
private fun AudioProgramBuilder.rolledCadence(
    name: String,
    midiNotes: List<Int>,
    spacingMs: Int,
    decayMs: Int,
    gain: Float,
    cutoffHz: Double = 3_200.0,
) {
    sfx(name) {
        midiNotes.forEachIndexed { index, midi ->
            val ratio = BackgammonScore.ratio(midi - BackgammonScore.CADENCE_ROOT)
            val attack = if (index == 0) 2 else spacingMs * index
            partial(ratio, gain = gain) { envelope(attack = attack.ms, decay = decayMs.ms, sustain = 0f, release = 30.ms) }
            partial(ratio * 2f, gain = gain * 0.35f) {
                envelope(attack = attack.ms, decay = (decayMs * 2 / 5).ms, sustain = 0f, release = 10.ms)
            }
            partial(ratio * 3f, gain = gain * 0.15f) {
                envelope(attack = attack.ms, decay = (decayMs / 5).ms, sustain = 0f, release = 10.ms)
            }
        }
        val length = spacingMs * (midiNotes.size - 1) + decayMs
        val root = BackgammonScore.hz(BackgammonScore.CADENCE_ROOT)
        pitch(root.hz, root.hz, length.ms)
        envelope(attack = 1.ms, sustain = 1f, release = 120.ms)
        lowPass(cutoffHz.hz)
    }
}

/**
 * A bell struck [strikeMs] after the trigger: each partial is a three-sine cluster spaced
 * `1000 / strikeMs` Hz apart, so the cluster adds up in phase exactly at the strike; the
 * squared attack (voice times partial) keeps it quiet before. After the strike the same
 * cluster gives the bell its slow beat.
 */
private fun AudioProgramBuilder.struckBell(name: String, midi: Int, strikeMs: Int, decayMs: Int, level: Float) {
    val hz = BackgammonScore.hz(midi)
    val spread = (1_000.0 / strikeMs / hz).toFloat()
    sfx(name) {
        listOf(
            BellPartial(ratio = 0.5f, gain = 0.028f, decayMs = decayMs),
            BellPartial(ratio = 1f, gain = 0.07f, decayMs = decayMs),
            BellPartial(ratio = 2f, gain = 0.024f, decayMs = decayMs * 2 / 3),
            BellPartial(ratio = 2.76f, gain = 0.012f, decayMs = decayMs / 6),
        ).forEach { bell ->
            for (k in -1..1) {
                partial(bell.ratio + k * spread, gain = bell.gain * level) {
                    envelope(attack = strikeMs.ms, decay = bell.decayMs.ms, sustain = 0f, release = 20.ms)
                }
            }
        }
        pitch(hz.hz, hz.hz, (strikeMs + decayMs).ms)
        envelope(attack = strikeMs.ms, decay = (decayMs + 200).ms, sustain = 0f, release = 150.ms)
        lowPass(3_500.hz)
    }
}

private class BellPartial(val ratio: Float, val gain: Float, val decayMs: Int)

private const val PLUCK = "backgammon_pluck"
private const val DRONE = "backgammon_drone"
private const val FRAME_DRUM = "backgammon_frame_drum"
private const val DULCIMER = "backgammon_dulcimer"
private const val ROLL_SEED = 0xB6A6_1000L
private const val MOVE_PITCH_SEED = 0xB6A6_1101L
private const val MOVE_LEVEL_SEED = 0xB6A6_1102L
private const val SHAKE_PARTIALS = 6
private const val COMB_PARTIALS = 10
private const val MOVE_BODY_HZ = 116f
private const val MOVE_END_HZ = 94f
private const val ENTER_LIFT = 1.15f

/** The original score of the Backgammon music, in A Phrygian dominant. */
internal object BackgammonScore {
    const val BPM = 76f

    /** Pitch classes of A Phrygian dominant: A, B♭, C♯, D, E, F, G. */
    val PITCH_CLASSES = setOf(9, 10, 1, 2, 4, 5, 7)
    private val HUMANIZE = CycleTime.of(1, 96)

    /** The frequency ratio of [semitones] above (or below) a reference. */
    fun ratio(semitones: Int): Float = 2.0.pow(semitones / 12.0).toFloat()

    /** The equal-tempered frequency of [midi]. */
    fun hz(midi: Int): Double = 440.0 * 2.0.pow((midi - 69) / 12.0)

    // The tonal SFX, as MIDI notes: rolled cadences on the A3 pluck, and the bells.
    const val CADENCE_ROOT = 57
    val WinCadence = listOf(61, 64, 69)
    val GammonCadence = listOf(57, 61, 64, 69)
    val BackgammonCadence = listOf(52, 57, 61, 64, 69)
    val LossCadence = listOf(62, 61, 58, 57)
    const val BELL = 76
    const val BELL_LARGE = 81
    val tonalSfxNotes: List<Int> get() = WinCadence + GammonCadence + BackgammonCadence + LossCadence + BELL + BELL_LARGE

    /** A note placed at [step] for [length] steps of a phrase grid. */
    class Placed(val step: Int, val length: Int, val midi: Int, val velocity: Float)

    private fun p(step: Int, length: Int, midi: Int, velocity: Float) = Placed(step, length, midi, velocity)

    // Pluck phrases on an eighth-note grid (8 steps a bar, 4 bars). Each note holds a half-bar slot,
    // just longer than the pluck's 1.4 s decay, so no voice runs on in silence.
    val Call = listOf(
        p(0, 4, 45, 0.38f), p(0, 4, 64, 0.56f), p(2, 4, 65, 0.44f), p(3, 4, 64, 0.40f), p(4, 4, 62, 0.50f), p(6, 4, 61, 0.52f),
        p(8, 4, 62, 0.48f), p(10, 4, 64, 0.52f), p(12, 4, 57, 0.50f),
        p(16, 4, 50, 0.36f), p(16, 4, 61, 0.48f), p(17, 4, 62, 0.40f), p(18, 4, 64, 0.50f), p(20, 4, 67, 0.54f), p(22, 4, 65, 0.46f),
        p(24, 4, 64, 0.52f),
    )
    val Answer = listOf(
        p(0, 4, 53, 0.34f), p(0, 4, 69, 0.54f), p(2, 4, 67, 0.44f), p(4, 4, 65, 0.50f), p(5, 4, 67, 0.38f), p(6, 4, 65, 0.44f),
        p(8, 4, 64, 0.52f), p(12, 4, 62, 0.46f),
        p(16, 4, 50, 0.34f), p(16, 4, 65, 0.50f), p(18, 4, 64, 0.44f), p(19, 4, 65, 0.38f), p(20, 4, 62, 0.48f), p(22, 4, 61, 0.50f),
        p(24, 4, 58, 0.52f), p(26, 4, 57, 0.50f), p(28, 4, 45, 0.40f),
    )
    val Reflection = listOf(
        p(0, 4, 57, 0.50f), p(3, 4, 61, 0.44f), p(4, 4, 62, 0.48f), p(6, 4, 64, 0.50f),
        p(8, 4, 65, 0.52f), p(12, 4, 64, 0.44f),
        p(16, 4, 62, 0.48f), p(18, 4, 61, 0.46f), p(20, 4, 58, 0.44f), p(22, 4, 61, 0.42f),
        p(24, 4, 57, 0.50f), p(24, 4, 45, 0.36f),
    )
    val Coda = listOf(
        p(0, 4, 64, 0.46f), p(6, 4, 62, 0.38f), p(12, 4, 61, 0.42f), p(16, 4, 58, 0.40f), p(24, 4, 57, 0.44f), p(24, 4, 45, 0.34f),
    )

    // Drone dyads, two bars each (1 step a bar, 8 bars).
    val DroneOne = listOf(
        p(0, 2, 45, 0.66f), p(0, 2, 52, 0.58f), p(2, 2, 45, 0.62f), p(2, 2, 52, 0.56f),
        p(4, 2, 46, 0.60f), p(4, 2, 53, 0.54f), p(6, 2, 45, 0.64f), p(6, 2, 52, 0.58f),
    )
    val DroneTwo = listOf(
        p(0, 2, 45, 0.66f), p(0, 2, 52, 0.58f), p(2, 2, 50, 0.62f), p(2, 2, 57, 0.56f),
        p(4, 2, 43, 0.62f), p(4, 2, 50, 0.56f), p(6, 2, 45, 0.64f), p(6, 2, 52, 0.58f),
    )

    // Frame-drum taps: a low centre stroke and lighter rim taps (8 steps a bar, 2 bars).
    val Taps = listOf(
        p(0, 1, 40, 0.70f), p(3, 1, 57, 0.34f), p(5, 1, 57, 0.30f),
        p(8, 1, 40, 0.60f), p(11, 1, 57, 0.34f), p(13, 1, 52, 0.28f), p(14, 1, 57, 0.26f),
    )

    // The hammered-dulcimer line (8 steps a bar, 4 bars).
    val Dulcimer = listOf(
        p(0, 4, 69, 0.50f), p(3, 4, 76, 0.42f), p(6, 4, 74, 0.44f),
        p(8, 4, 73, 0.48f), p(11, 4, 76, 0.40f), p(14, 4, 70, 0.42f),
        p(16, 4, 69, 0.48f), p(19, 4, 74, 0.40f), p(22, 4, 77, 0.42f),
        p(24, 4, 76, 0.46f), p(27, 4, 73, 0.40f),
    )

    val allNotes: List<Placed> get() = Call + Answer + Reflection + Coda + DroneOne + DroneTwo + Taps + Dulcimer

    fun pluck(notes: List<Placed>, degrade: Float = 0f, seed: Long = 0L): Pattern<AudioNote> {
        val phrase = phrase(bars = 4, stepsPerBar = 8, notes = notes)
        val varied = if (degrade > 0f) phrase.degrade(probability = degrade, seed = seed) else phrase
        // Humanize is signed; the shift keeps every offset late, so no note slips back before its section.
        return varied.humanize(maxOffset = HUMANIZE, seed = 0xB6A6_0A01L).shift(HUMANIZE)
    }

    /**
     * Packs the [Placed] notes into as few lanes as possible and stacks the lanes, so notes of
     * different lengths can overlap. A lane is one sequence of equal cells, so it holds notes of
     * one length whose steps agree modulo that length; a clash opens another lane. Fewer lanes
     * keep the scheduler's per-block pattern query cheap.
     */
    fun phrase(bars: Int, stepsPerBar: Int, notes: List<Placed>): Pattern<AudioNote> {
        val total = bars * stepsPerBar
        notes.forEach { note ->
            require(note.step in 0 until total && total % note.length == 0 && note.step + note.length <= total) {
                "Note does not fit the grid"
            }
        }
        val lanes = mutableListOf<Lane>()
        notes.forEach { note ->
            val lane = lanes.firstOrNull { it.accepts(note) }
                ?: Lane(note.length, note.step % note.length, arrayOfNulls(total / note.length)).also { lanes += it }
            lane.cells[note.step / note.length] = note
        }
        val layers = lanes.map { lane ->
            val cells = lane.cells.map { note ->
                note?.let { AudioNote.Pitched(MidiNote.of(it.midi), it.velocity) } ?: AudioNote.Rest
            }
            sequence(cells).shift(CycleTime.of(lane.offset.toLong(), total.toLong()))
        }
        return stack(*layers.toTypedArray()).slow(bars)
    }

    private class Lane(val length: Int, val offset: Int, val cells: Array<Placed?>) {
        fun accepts(note: Placed): Boolean =
            note.length == length && note.step % length == offset && cells[note.step / length] == null
    }
}
