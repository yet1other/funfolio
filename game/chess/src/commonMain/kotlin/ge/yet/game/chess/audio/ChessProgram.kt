package ge.yet.game.chess.audio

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

/**
 * Chess's original program: "a study at night".
 *
 * Music is in D Dorian at 66 BPM with no drums. A felt-struck piano voice plays
 * sparse four-bar phrases (A, B, C and a coda D) over open-fifth pad dyads that
 * swell and fade every two bars. The arrangement alternates phrases, seeded
 * degradations and silent bars, and the pad's 18-bar loop runs against the
 * piano's 43 bars so the combination repeats only after about 47 minutes.
 * The `intensity` control fades in a low felt pulse and then a high glint line.
 *
 * Every voice is game-owned: the engine ends a music note at its slot without a
 * release, so the shared SoftPad and GlassBell presets (sustain above zero) would
 * click; these voices decay to silence inside their slots. The SFX are wooden and
 * low; the tonal ones (check, promote, mate, draw) use D Dorian notes so they sit
 * in the track's key.
 */
internal val ChessProgram = audioProgram {
    tempo(ChessScore.BPM)
    val intensity = control(ChessAudio.Intensity.value, default = ChessTension.OPENING, range = 0f..1f)

    instrument(FELT_PIANO) {
        oscillator(OscillatorShape.SINE, gain = 0.32f)
        partial(1f, gain = 0.28f) { envelope(attack = 1.ms, decay = 380.ms, sustain = 0f, release = 10.ms) }
        partial(2f, gain = 0.15f) { envelope(attack = 1.ms, decay = 900.ms, sustain = 0f, release = 10.ms) }
        partial(3.01f, gain = 0.06f) { envelope(attack = 1.ms, decay = 420.ms, sustain = 0f, release = 10.ms) }
        partial(4.03f, gain = 0.03f) { envelope(attack = 1.ms, decay = 170.ms, sustain = 0f, release = 10.ms) }
        partial(6.97f, gain = 0.012f) { envelope(attack = 0.ms, decay = 40.ms, sustain = 0f, release = 5.ms) }
        envelope(attack = 5.ms, decay = 2_600.ms, sustain = 0f, release = 30.ms)
        lowPass(noteFrequency(ratio = 4.5f, offsetHz = 400f))
    }
    instrument(PAD) {
        oscillator(OscillatorShape.TRIANGLE, gain = 0.30f, detuneCents = -5f)
        oscillator(OscillatorShape.SINE, gain = 0.30f, detuneCents = 4f)
        envelope(attack = 1_800.ms, decay = 5_000.ms, sustain = 0f, release = 60.ms)
        vibrato(rate = 0.2.hz, depthCents = 3f)
        lowPass(700.hz, resonance = 0.05f)
    }
    instrument(LOW_FELT) {
        oscillator(OscillatorShape.SINE, gain = 0.45f)
        partial(2f, gain = 0.22f) { envelope(attack = 1.ms, decay = 300.ms, sustain = 0f, release = 10.ms) }
        partial(3f, gain = 0.08f) { envelope(attack = 1.ms, decay = 140.ms, sustain = 0f, release = 10.ms) }
        envelope(attack = 4.ms, decay = 1_500.ms, sustain = 0f, release = 20.ms)
        lowPass(900.hz)
    }
    instrument(GLINT) {
        oscillator(OscillatorShape.SINE, gain = 0.30f)
        partial(2f, gain = 0.10f) { envelope(attack = 1.ms, decay = 500.ms, sustain = 0f, release = 10.ms) }
        partial(3.92f, gain = 0.035f) { envelope(attack = 1.ms, decay = 120.ms, sustain = 0f, release = 10.ms) }
        envelope(attack = 3.ms, decay = 800.ms, sustain = 0f, release = 20.ms)
        lowPass(noteFrequency(ratio = 3f, offsetHz = 200f))
    }

    musicTrack("chess_piano") {
        instrument(FELT_PIANO)
        gain(intensity.map(0.30f, 0.36f))
        pan(smoothNoise(seed = 0xC4E5_0A11L, rate = 0.07.hz, range = -0.15f..0.15f))
        reverb(send = 0.25f)
        arrangement {
            section(cycles = 4, notes = ChessScore.piano(ChessScore.PhraseA))
            section(cycles = 4, notes = ChessScore.piano(ChessScore.PhraseB))
            section(cycles = 4, notes = ChessScore.piano(ChessScore.PhraseA, degrade = 0.2f, seed = 0xC4E5_0A21L))
            section(cycles = 2, muted = true)
            section(cycles = 4, notes = ChessScore.piano(ChessScore.PhraseC))
            section(cycles = 4, notes = ChessScore.piano(ChessScore.PhraseD))
            section(cycles = 4, notes = ChessScore.piano(ChessScore.PhraseB, degrade = 0.25f, seed = 0xC4E5_0A22L))
            section(cycles = 2, muted = true)
            section(cycles = 4, notes = ChessScore.piano(ChessScore.PhraseC, degrade = 0.2f, seed = 0xC4E5_0A23L))
            section(cycles = 4, notes = ChessScore.piano(ChessScore.PhraseA, degrade = 0.15f, seed = 0xC4E5_0A24L))
            section(cycles = 4, notes = ChessScore.piano(ChessScore.PhraseD, degrade = 0.1f, seed = 0xC4E5_0A25L))
            section(cycles = 3, muted = true)
        }
    }
    musicTrack("chess_pad") {
        instrument(PAD)
        gain(intensity.map(0.17f, 0.22f))
        reverb(send = 0.15f)
        arrangement {
            section(cycles = 8, notes = ChessScore.phrase(bars = 8, stepsPerBar = 1, notes = ChessScore.PadOne))
            section(cycles = 8, notes = ChessScore.phrase(bars = 8, stepsPerBar = 1, notes = ChessScore.PadTwo))
            section(cycles = 2, muted = true)
        }
    }
    musicTrack("chess_pulse") {
        instrument(LOW_FELT)
        // Silent in the opening, a quiet heartbeat in the middlegame, present in the endgame.
        gain(intensity.map(0f, 1f) * intensity.map(0f, 0.5f))
        arrangement {
            val pulse = ChessScore.phrase(bars = 2, stepsPerBar = 4, notes = ChessScore.Pulse)
            section(cycles = 8, notes = pulse.degrade(probability = 0.15f, seed = 0xC4E5_0B01L))
            section(cycles = 4, notes = pulse.degrade(probability = 0.4f, seed = 0xC4E5_0B02L))
            section(cycles = 2, muted = true)
        }
    }
    musicTrack("chess_glint") {
        instrument(GLINT)
        // Only near the top of the range: check, or a sparse endgame.
        gain(intensity.map(0f, 1f) * intensity.map(0f, 1f) * intensity.map(0f, 0.2f))
        pan(smoothNoise(seed = 0xC4E5_0C11L, rate = 0.11.hz, range = -0.4f..0.4f))
        reverb(send = 0.35f)
        notes(
            ChessScore.phrase(bars = 4, stepsPerBar = 4, notes = ChessScore.Glint)
                .degrade(probability = 0.3f, seed = 0xC4E5_0C01L)
                .humanize(maxOffset = CycleTime.of(1, 128), seed = 0xC4E5_0C02L)
                .shift(CycleTime.of(1, 128)),
        )
    }

    // ---- SFX: wood on a wooden board ----

    // The Staunton piece set down: a body thump, a woody tock and a small felt-damped click.
    ChessAudio.MoveVariants.forEachIndexed { index, name ->
        val pitch = 1f + 0.035f * chessSeededUnit(MOVE_PITCH_SEED, index)
        val level = 1f + 0.09f * chessSeededUnit(MOVE_LEVEL_SEED, index)
        woodenPiece(name.value, bodyHz = 140f * pitch, endHz = 104f * pitch, level = 1.05f * level, holdMs = 55)
    }
    // The taken piece: a second, lighter and higher knock with a slight lift.
    sfx(ChessAudio.CaptureSlap.value) {
        oscillator(OscillatorShape.SINE, gain = 0.17f)
        partial(3.7f, gain = 0.08f) { envelope(attack = 1.ms, decay = 30.ms, sustain = 0f, release = 5.ms) }
        partial(11.3f, gain = 0.025f) { envelope(attack = 0.ms, decay = 6.ms, sustain = 0f, release = 3.ms) }
        noise(NoiseColor.BROWN, seed = 0xC4A7L, gain = 0.03f)
        pitch(205.hz, 228.hz, 40.ms)
        envelope(attack = 1.ms, decay = 75.ms, sustain = 0f, release = 30.ms)
        lowPass(4_500.hz)
    }
    // The rook in a castle: the move's family, lower and a touch softer.
    woodenPiece(ChessAudio.CastleRook.value, bodyHz = 112f, endHz = 86f, level = 0.85f, holdMs = 60)

    // A soft, low bell on A3 (the dominant of D) with a sub-octave: an alert, not an error.
    sfx(ChessAudio.Check.value) {
        oscillator(OscillatorShape.SINE, gain = 0.19f)
        partial(0.5f, gain = 0.08f) { envelope(attack = 2.ms, decay = 900.ms, sustain = 0f, release = 40.ms) }
        partial(2f, gain = 0.06f) { envelope(attack = 1.ms, decay = 600.ms, sustain = 0f, release = 30.ms) }
        partial(2.76f, gain = 0.025f) { envelope(attack = 1.ms, decay = 250.ms, sustain = 0f, release = 20.ms) }
        partial(5.4f, gain = 0.01f) { envelope(attack = 0.ms, decay = 80.ms, sustain = 0f, release = 10.ms) }
        pitch(220.hz, 220.hz, 900.ms)
        envelope(attack = 3.ms, decay = 1_100.ms, sustain = 0f, release = 150.ms)
        lowPass(2_000.hz)
    }
    // A dull, muted knock, quieter than a move.
    sfx(ChessAudio.Blocked.value) {
        oscillator(OscillatorShape.SINE, gain = 0.15f)
        partial(3.1f, gain = 0.03f) { envelope(attack = 0.ms, decay = 15.ms, sustain = 0f, release = 5.ms) }
        noise(NoiseColor.BROWN, seed = 0xC4B1L, gain = 0.03f)
        pitch(120.hz, 85.hz, 35.ms)
        envelope(attack = 1.ms, decay = 60.ms, sustain = 0f, release = 20.ms)
        lowPass(600.hz)
    }
    // Promotion: D4 struck, then A4 blooming in above it.
    sfx(ChessAudio.Promote.value) {
        partial(1f, gain = 0.20f) { envelope(attack = 1.ms, decay = 260.ms, sustain = 0f, release = 20.ms) }
        partial(4f, gain = 0.035f) { envelope(attack = 0.ms, decay = 40.ms, sustain = 0f, release = 5.ms) }
        partial(FIFTH, gain = 0.22f) { envelope(attack = 75.ms, decay = 520.ms, sustain = 0f, release = 30.ms) }
        partial(FIFTH * 2f, gain = 0.05f) { envelope(attack = 75.ms, decay = 200.ms, sustain = 0f, release = 10.ms) }
        pitch(D4_HZ.hz, D4_HZ.hz, 650.ms)
        envelope(attack = 1.ms, sustain = 1f, release = 80.ms)
        lowPass(3_000.hz)
    }
    // Checkmate: G4, A4, B4 then D5 rolling in, over the low D bell below.
    sfx(ChessAudio.MateSweep.value) {
        rolledNotes(listOf(1.3348f, 1.4983f, 1.6818f, 2f), spacingMs = 190, decayMs = 620, gain = 0.15f)
        pitch(D4_HZ.hz, D4_HZ.hz, 1_200.ms)
        envelope(attack = 1.ms, sustain = 1f, release = 120.ms)
        lowPass(3_200.hz)
    }
    sfx(ChessAudio.MateBell.value) {
        oscillator(OscillatorShape.SINE, gain = 0.17f)
        partial(2f, gain = 0.08f) { envelope(attack = 1.ms, decay = 1_400.ms, sustain = 0f, release = 40.ms) }
        partial(3f, gain = 0.03f) { envelope(attack = 1.ms, decay = 500.ms, sustain = 0f, release = 20.ms) }
        partial(0.5f, gain = 0.05f) { envelope(attack = 3.ms, decay = 1_600.ms, sustain = 0f, release = 40.ms) }
        pitch(D3_HZ.hz, D3_HZ.hz, 1_500.ms)
        envelope(attack = 3.ms, decay = 1_800.ms, sustain = 0f, release = 200.ms)
        lowPass(1_600.hz)
    }
    // A draw: C-F-G, then D-G-A. Two suspended chords with no third.
    sfx(ChessAudio.Draw.value) {
        listOf(0.8909f, 1.1892f, 1.3348f).forEach { ratio ->
            partial(ratio, gain = 0.07f) { envelope(attack = 30.ms, decay = 700.ms, sustain = 0f, release = 30.ms) }
        }
        listOf(1f, 1.3348f, 1.4983f).forEach { ratio ->
            partial(ratio, gain = 0.07f) { envelope(attack = 450.ms, decay = 900.ms, sustain = 0f, release = 40.ms) }
        }
        pitch(D3_HZ.hz, D3_HZ.hz, 1_400.ms)
        envelope(attack = 1.ms, sustain = 1f, release = 120.ms)
        lowPass(1_800.hz)
    }
    // A paper stamp on a desk: a felt thump and a papery top.
    sfx(ChessAudio.Stamp.value) {
        oscillator(OscillatorShape.SINE, gain = 0.26f)
        partial(2.3f, gain = 0.05f) { envelope(attack = 0.ms, decay = 25.ms, sustain = 0f, release = 5.ms) }
        noise(NoiseColor.PINK, seed = 0xC45EL, gain = 0.06f)
        pitch(95.hz, 60.hz, 70.ms)
        envelope(attack = 1.ms, decay = 120.ms, sustain = 0f, release = 30.ms)
        lowPass(5_000.hz)
    }
    // A barely audible felt touch.
    sfx(ChessAudio.Select.value) {
        oscillator(OscillatorShape.SINE, gain = 0.07f)
        partial(2.7f, gain = 0.02f) { envelope(attack = 0.ms, decay = 15.ms, sustain = 0f, release = 5.ms) }
        noise(NoiseColor.BROWN, seed = 0xC45CL, gain = 0.015f)
        pitch(330.hz, 300.hz, 30.ms)
        envelope(attack = 2.ms, decay = 30.ms, sustain = 0f, release = 15.ms)
        lowPass(1_500.hz)
    }

    musicBus {
        compressor(threshold = 0.5f, ratio = 2f, attack = 15.ms, release = 200.ms, makeupGain = 1f)
        limiter(ceiling = 0.8f, release = 120.ms)
    }
    sfxBus {
        limiter(ceiling = 0.9f, release = 60.ms)
    }
}

/** A wooden piece set down: [bodyHz] falls to [endHz] over [holdMs]; partial ratios give the tock and the click. */
private fun AudioProgramBuilder.woodenPiece(name: String, bodyHz: Float, endHz: Float, level: Float, holdMs: Int) {
    sfx(name) {
        oscillator(OscillatorShape.SINE, gain = 0.30f * level)
        partial(4.6f, gain = 0.10f * level) { envelope(attack = 1.ms, decay = 35.ms, sustain = 0f, release = 5.ms) }
        partial(7.9f, gain = 0.045f * level) { envelope(attack = 1.ms, decay = 22.ms, sustain = 0f, release = 5.ms) }
        partial(19.3f, gain = 0.022f * level) { envelope(attack = 0.ms, decay = 7.ms, sustain = 0f, release = 3.ms) }
        noise(NoiseColor.BROWN, seed = 0xC4D0L, gain = 0.05f * level)
        pitch(bodyHz.toDouble().hz, endHz.toDouble().hz, holdMs.ms)
        envelope(attack = 1.ms, decay = 110.ms, sustain = 0f, release = 40.ms)
        lowPass(4_000.hz)
    }
}

/**
 * Notes at [ratios] of the base pitch rolled in one after another: each later note
 * swells in over a longer attack, the only way to sequence notes inside one SFX voice.
 */
private fun SoundEffectBuilder.rolledNotes(ratios: List<Float>, spacingMs: Int, decayMs: Int, gain: Float) {
    ratios.forEachIndexed { index, ratio ->
        val attack = if (index == 0) 2 else spacingMs * index
        partial(ratio, gain = gain) { envelope(attack = attack.ms, decay = decayMs.ms, sustain = 0f, release = 30.ms) }
        partial(ratio * 2f, gain = gain * 0.22f) { envelope(attack = attack.ms, decay = (decayMs / 3).ms, sustain = 0f, release = 10.ms) }
    }
}

private const val FELT_PIANO = "chess_felt_piano"
private const val PAD = "chess_pad"
private const val LOW_FELT = "chess_low_felt"
private const val GLINT = "chess_glint"
private const val MOVE_PITCH_SEED = 0xC4E5_1001L
private const val MOVE_LEVEL_SEED = 0xC4E5_1002L
private const val D3_HZ = 146.83
private const val D4_HZ = 293.66
private const val FIFTH = 1.4983f

/** The original score of the Chess music, in D Dorian. */
internal object ChessScore {
    const val BPM = 66f
    private val HUMANIZE = CycleTime.of(1, 96)

    /** A note placed at [step] for [length] steps of a phrase grid. */
    class Placed(val step: Int, val length: Int, val midi: Int, val velocity: Float)

    private fun p(step: Int, length: Int, midi: Int, velocity: Float) = Placed(step, length, midi, velocity)

    // Piano phrases on an eighth-note grid (8 steps a bar, 4 bars). Each note rings a bar or more.
    val PhraseA = listOf(
        p(0, 16, 50, 0.50f), p(0, 8, 69, 0.58f), p(6, 8, 65, 0.46f), p(12, 8, 64, 0.50f),
        p(16, 16, 43, 0.46f), p(20, 8, 67, 0.54f), p(26, 8, 65, 0.42f),
    )
    val PhraseB = listOf(
        p(0, 16, 48, 0.46f), p(2, 8, 72, 0.52f), p(8, 8, 69, 0.55f), p(13, 8, 67, 0.44f),
        p(16, 16, 45, 0.48f), p(18, 8, 64, 0.50f), p(24, 8, 62, 0.54f), p(24, 8, 57, 0.40f),
    )
    val PhraseC = listOf(
        p(0, 16, 53, 0.46f), p(4, 8, 69, 0.48f), p(8, 8, 72, 0.50f), p(12, 8, 74, 0.46f),
        p(16, 16, 55, 0.46f), p(20, 8, 71, 0.48f), p(24, 8, 67, 0.44f), p(28, 8, 62, 0.40f),
    )
    val PhraseD = listOf(
        p(0, 16, 50, 0.44f), p(8, 8, 69, 0.40f), p(16, 16, 55, 0.44f), p(22, 8, 65, 0.40f),
    )

    // Pad dyads, two bars each (1 step a bar, 8 bars).
    val PadOne = listOf(
        p(0, 2, 50, 0.66f), p(0, 2, 57, 0.60f), p(2, 2, 55, 0.66f), p(2, 2, 62, 0.60f),
        p(4, 2, 53, 0.66f), p(4, 2, 60, 0.60f), p(6, 2, 57, 0.62f), p(6, 2, 64, 0.56f),
    )
    val PadTwo = listOf(
        p(0, 2, 50, 0.66f), p(0, 2, 57, 0.60f), p(2, 2, 48, 0.66f), p(2, 2, 55, 0.60f),
        p(4, 2, 55, 0.64f), p(4, 2, 62, 0.58f), p(6, 2, 45, 0.66f), p(6, 2, 52, 0.60f),
    )

    // The low felt pulse: half-bar notes on a quarter grid (4 steps a bar, 2 bars).
    val Pulse = listOf(p(0, 2, 38, 0.70f), p(4, 2, 45, 0.60f), p(6, 2, 43, 0.50f))

    // The glint line: quarter notes on a 4-bar quarter grid.
    val Glint = listOf(p(1, 1, 81, 0.55f), p(6, 1, 76, 0.50f), p(9, 1, 74, 0.45f), p(14, 1, 77, 0.50f))

    val allNotes: List<Placed> get() = PhraseA + PhraseB + PhraseC + PhraseD + PadOne + PadTwo + Pulse + Glint

    fun piano(notes: List<Placed>, degrade: Float = 0f, seed: Long = 0L): Pattern<AudioNote> {
        val phrase = phrase(bars = 4, stepsPerBar = 8, notes = notes)
        val varied = if (degrade > 0f) phrase.degrade(probability = degrade, seed = seed) else phrase
        // Humanize is signed; the shift keeps every offset late, so no note slips back before its section.
        return varied.humanize(maxOffset = HUMANIZE, seed = 0xC4E5_0A01L).shift(HUMANIZE)
    }

    /** Stacks each [Placed] note as its own one-note sequence, so notes of different lengths can overlap. */
    fun phrase(bars: Int, stepsPerBar: Int, notes: List<Placed>): Pattern<AudioNote> {
        val total = bars * stepsPerBar
        val layers = notes.map { note ->
            require(note.step in 0 until total && total % note.length == 0) { "Note does not fit the grid" }
            val cells = List<AudioNote>(total / note.length) { slot ->
                if (slot == 0) AudioNote.Pitched(MidiNote.of(note.midi), note.velocity) else AudioNote.Rest
            }
            sequence(cells).shift(CycleTime.of(note.step.toLong(), total.toLong()))
        }
        return stack(*layers.toTypedArray()).slow(bars)
    }
}
