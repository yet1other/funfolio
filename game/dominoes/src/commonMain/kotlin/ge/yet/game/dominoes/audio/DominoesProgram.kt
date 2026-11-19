package ge.yet.game.dominoes.audio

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
 * Dominoes' original program: "kitchen table".
 *
 * Music is in F major, a gentle waltz at 72 BPM in 3/4 (the engine's four-beat cycle is one
 * bar, so the program's cycle tempo is 96). A soft tine voice, like a small electric piano,
 * plays four original four-bar phrases over a round plucked bass that walks root and fifth.
 * The form runs 55 bars (about 2 min 18 s): two-bar vamps where the tine rests, silent bars,
 * and seeded degradations of the phrases, so the same bar seldom comes back the same way.
 * The `tension` control brings in brushes on a soft snare, then soft "pah-pah" chords on
 * beats two and three, then a high reed line (a hand nearly out, an empty boneyard, a player
 * near 100). The `presence` control thins the music while an AI thinks: those three layers
 * drop out and the tine softens to 60 %; the bass carries on. No drum kit, no kick.
 *
 * Every voice is game-owned and decays to silence inside its slot, because the engine ends a
 * music note at its slot without a release. The SFX are dry ceramic clacks and paper slides;
 * the tonal ones use the tine voice in F major.
 *
 * Two techniques work around a single trigger with no internal delay:
 * - a rolled arpeggio starts each later note with a longer attack, and a short "tine ding"
 *   partial under the same attack marks where the note arrives;
 * - the runs of clacks (a domino, a blocked round, the draw's click, the refused two-step)
 *   are equal-spaced partial combs: partials [spacing] apart in ratio add up in phase once per
 *   `1 / (spacing * base Hz)` seconds, so a comb sounds as short clacks at that rate.
 */
internal val DominoesProgram = audioProgram {
    tempo(DominoesScore.CYCLE_TEMPO)
    val tension = control(DominoesAudio.Tension.value, default = DominoesTension.DEAL, range = 0f..1f)
    // 1 while the player acts; the adapter fades it to 0 while an AI thinks.
    val presence = control(DominoesAudio.Presence.value, default = 1f, range = 0f..1f)

    instrument(TINE) {
        // A soft tine: a round fundamental, a little second harmonic, and a short inharmonic "ding".
        oscillator(OscillatorShape.SINE, gain = 0.26f)
        partial(2f, gain = 0.07f) { envelope(attack = 1.ms, decay = 380.ms, sustain = 0f, release = 10.ms) }
        partial(3f, gain = 0.025f) { envelope(attack = 1.ms, decay = 140.ms, sustain = 0f, release = 5.ms) }
        partial(TINE_DING, gain = 0.035f) { envelope(attack = 0.ms, decay = 30.ms, sustain = 0f, release = 3.ms) }
        envelope(attack = 3.ms, decay = 1_150.ms, sustain = 0f, release = 20.ms)
        lowPass(noteFrequency(ratio = 9f, offsetHz = 400f))
    }
    instrument(TINE_SOFT) {
        oscillator(OscillatorShape.SINE, gain = 0.22f)
        partial(2f, gain = 0.05f) { envelope(attack = 1.ms, decay = 220.ms, sustain = 0f, release = 10.ms) }
        partial(TINE_DING, gain = 0.012f) { envelope(attack = 0.ms, decay = 18.ms, sustain = 0f, release = 3.ms) }
        envelope(attack = 4.ms, decay = 700.ms, sustain = 0f, release = 20.ms)
        lowPass(noteFrequency(ratio = 6f, offsetHz = 300f))
    }
    instrument(BASS) {
        // A round plucked bass: the octave and twelfth give it shape on a phone speaker.
        oscillator(OscillatorShape.SINE, gain = 0.34f)
        partial(2f, gain = 0.13f) { envelope(attack = 1.ms, decay = 280.ms, sustain = 0f, release = 10.ms) }
        partial(3f, gain = 0.05f) { envelope(attack = 1.ms, decay = 110.ms, sustain = 0f, release = 5.ms) }
        envelope(attack = 6.ms, decay = 770.ms, sustain = 0f, release = 20.ms)
        lowPass(900.hz)
    }
    instrument(BRUSH) {
        // A brush on a soft snare: a short band of pink noise, no pitch, no drum body.
        noise(NoiseColor.PINK, seed = 0xD011_0B01L, gain = 0.50f)
        envelope(attack = 14.ms, decay = 230.ms, sustain = 0f, release = 20.ms)
        highPass(1_600.hz)
        lowPass(6_500.hz)
    }
    instrument(REED) {
        // A soft reed: odd partials under a slow swell.
        oscillator(OscillatorShape.SINE, gain = 0.16f)
        partial(3f, gain = 0.045f)
        partial(5f, gain = 0.015f)
        envelope(attack = 140.ms, decay = 2_250.ms, sustain = 0f, release = 30.ms)
        lowPass(2_400.hz)
    }

    musicTrack("dominoes_tine") {
        instrument(TINE)
        gain(tension.map(0.30f, 0.34f) * presence.map(0.6f, 1f))
        pan(-0.08f)
        reverb(send = 0.24f)
        arrangement { DominoesScore.Form.forEach { section(it.bars, DominoesScore.lead(it), muted = it.leadMuted) } }
    }
    musicTrack("dominoes_bass") {
        instrument(BASS)
        gain(tension.map(0.24f, 0.28f))
        reverb(send = 0.06f)
        arrangement { DominoesScore.Form.forEach { section(it.bars, DominoesScore.bass(it.part), muted = it.allMuted) } }
    }
    musicTrack("dominoes_chords") {
        instrument(TINE_SOFT)
        // Only from the middle of the range: soft off-beat chords on beats two and three.
        gain(tension.map(0f, 1f) * tension.map(0f, 0.34f) * presence.map(0f, 1f))
        pan(0.18f)
        reverb(send = 0.20f)
        arrangement { DominoesScore.Form.forEach { section(it.bars, DominoesScore.chords(it.part), muted = it.allMuted) } }
    }
    musicTrack("dominoes_brush") {
        instrument(BRUSH)
        // Nearly silent at the deal; a soft brush once a hand gets small.
        gain(tension.map(0f, 1f) * tension.map(0f, 0.40f) * presence.map(0f, 1f))
        pan(-0.20f)
        reverb(send = 0.10f)
        arrangement {
            val brush = DominoesScore.phrase(bars = 2, notes = DominoesScore.Brush)
                .humanize(maxOffset = CycleTime.of(1, 192), seed = 0xD011_0B02L)
                .shift(CycleTime.of(1, 192))
            section(cycles = 8, notes = brush.degrade(probability = 0.10f, seed = 0xD011_0B03L))
            section(cycles = 6, notes = brush.degrade(probability = 0.30f, seed = 0xD011_0B04L))
            section(cycles = 1, muted = true)
        }
    }
    musicTrack("dominoes_reed") {
        instrument(REED)
        // Only near the top of the range: the end of a round, or a player near 100.
        gain(tension.map(0f, 1f) * tension.map(0f, 1f) * tension.map(0f, 0.36f) * presence.map(0f, 1f))
        pan(0.28f)
        reverb(send = 0.30f)
        arrangement { DominoesScore.Form.forEach { section(it.bars, DominoesScore.reed(it.part), muted = it.reedMuted) } }
    }

    // ---- SFX: dry ceramic clacks, paper slides and a knuckle on wood ----

    // A tile set down: a bright, short clack with a small body. Each variant has its own pitch,
    // level, plate modes and grain, all seeded.
    DominoesAudio.PlayVariants.forEachIndexed { index, name ->
        fun unit(salt: Long) = dominoesSeededUnit(PLAY_SEED + salt, index)
        ceramicClack(
            name = name.value,
            bodyHz = PLAY_BODY_HZ * (1f + 0.05f * unit(1)),
            level = 1f + 0.07f * unit(2),
            modes = Ceramic.PlateModes.mapIndexed { mode, ratio -> ratio * (1f + 0.035f * unit(3L + mode)) },
            seed = PLAY_SEED + 100 + index,
        )
    }
    DominoesAudio.DrawVariants.forEachIndexed { index, name -> tileSlide(name.value, index) }

    // A tile lifted: a light click, the plate modes alone, very short.
    sfx(DominoesAudio.Select.value) {
        oscillator(OscillatorShape.SINE, gain = 0.035f)
        partial(5.9f, gain = 0.05f) { envelope(attack = 0.ms, decay = 16.ms, sustain = 0f, release = 3.ms) }
        partial(11.3f, gain = 0.025f) { envelope(attack = 0.ms, decay = 8.ms, sustain = 0f, release = 2.ms) }
        noise(NoiseColor.WHITE, seed = 0xD011_2601L, gain = 0.008f)
        pitch(430.hz, 410.hz, 30.ms)
        envelope(attack = 1.ms, decay = 30.ms, sustain = 0f, release = 10.ms)
        highPass(200.hz)
    }
    // A pass: one soft knuckle knock on the wooden table.
    sfx(DominoesAudio.Pass.value) {
        oscillator(OscillatorShape.SINE, gain = 0.20f)
        partial(2.7f, gain = 0.06f) { envelope(attack = 1.ms, decay = 30.ms, sustain = 0f, release = 5.ms) }
        partial(4.9f, gain = 0.022f) { envelope(attack = 0.ms, decay = 14.ms, sustain = 0f, release = 3.ms) }
        noise(NoiseColor.BROWN, seed = 0xD011_2501L, gain = 0.03f)
        pitch(168.hz, 142.hz, 50.ms)
        envelope(attack = 2.ms, decay = 110.ms, sustain = 0f, release = 30.ms)
        lowPass(1_500.hz)
    }
    // Refused: a muted low two-step, the second a little lower, well under a play.
    sfx(DominoesAudio.Illegal.value) {
        clickComb(centerHz = 270f, baseHz = 8f, spacing = 1f, gain = 0.15f, attackMs = 1, decayMs = 320, partials = 8)
        pitch(8.hz, 7.4.hz, 220.ms)
        envelope(attack = 2.ms, decay = 380.ms, sustain = 0f, release = 20.ms)
        lowPass(650.hz)
    }
    // A domino: three quick clacks, the last tile and the hand laid down, a little faster each time.
    sfx(DominoesAudio.Domino.value) {
        clickComb(centerHz = 2_300f, baseHz = 13f, spacing = 1f, gain = 0.22f, attackMs = 1, decayMs = 330)
        clickComb(centerHz = 380f, baseHz = 13f, spacing = 1f, gain = 0.13f, attackMs = 1, decayMs = 330, partials = 6)
        pitch(13.hz, 14.5.hz, 200.ms)
        envelope(attack = 1.ms, sustain = 1f, release = 40.ms)
        highPass(120.hz)
        lowPass(8_000.hz)
    }
    // A blocked round: every hand turned face up, a soft, uneven spread of clacks.
    sfx(DominoesAudio.Block.value) {
        clickComb(centerHz = 1_900f, baseHz = 7f, spacing = 1f, gain = 0.15f, attackMs = 1, decayMs = 700)
        clickComb(centerHz = 2_700f, baseHz = 7f, spacing = 0.71f, gain = 0.11f, attackMs = 1, decayMs = 650)
        clickComb(centerHz = 360f, baseHz = 7f, spacing = 1f, gain = 0.07f, attackMs = 1, decayMs = 600, partials = 4)
        pitch(7.hz, 8.4.hz, 650.ms)
        envelope(attack = 1.ms, sustain = 1f, release = 60.ms)
        highPass(120.hz)
        lowPass(4_000.hz)
    }
    // A new best: a paper stamp, a low thump and a short rasp.
    sfx(DominoesAudio.NewBest.value) {
        oscillator(OscillatorShape.SINE, gain = 0.24f)
        partial(2.3f, gain = 0.06f) { envelope(attack = 0.ms, decay = 20.ms, sustain = 0f, release = 5.ms) }
        noise(NoiseColor.PINK, seed = 0xD011_2701L, gain = 0.08f)
        pitch(118.hz, 62.hz, 80.ms)
        envelope(attack = 1.ms, decay = 140.ms, sustain = 0f, release = 30.ms)
        lowPass(4_800.hz)
    }

    // ---- Tonal SFX: the tine voice in F major ----

    // Round points to the player: F4, A4, C5, F5 rolled up.
    tineRoll(DominoesAudio.PointsToYou.value, DominoesScore.PointsToYou, spacingMs = 110, decayMs = 600, gain = 0.14f)
    // Round points to an opponent: a calmer, shorter A3, C4, F4.
    tineRoll(
        DominoesAudio.PointsToAi.value, DominoesScore.PointsToAi, spacingMs = 130, decayMs = 420, gain = 0.10f, cutoffHz = 1_800.0,
    )
    // The match: C4 to F5 rolled up, then a warm F major chord that swells and fades.
    tineRoll(
        DominoesAudio.MatchWin.value, DominoesScore.MatchWinArpeggio, spacingMs = 110, decayMs = 650, gain = 0.13f,
        chord = DominoesScore.MatchWinChord, chordAttackMs = 560, chordDecayMs = 1_900,
    )
    // The match lost: C5, A4, G4, F4, a calm fall onto the tonic.
    tineRoll(
        DominoesAudio.MatchLoss.value, DominoesScore.MatchLoss, spacingMs = 220, decayMs = 700, gain = 0.11f, cutoffHz = 2_000.0,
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
 * A ceramic-like tile on the paper mat: a short sine body at [bodyHz] (the tile on the table)
 * and four inharmonic plate [modes] that ring for a few milliseconds each (the clack).
 */
private fun AudioProgramBuilder.ceramicClack(name: String, bodyHz: Float, level: Float, modes: List<Float>, seed: Long) {
    sfx(name) {
        oscillator(OscillatorShape.SINE, gain = 0.26f * level)
        partial(modes[0], gain = 0.21f * level) { envelope(attack = 0.ms, decay = 34.ms, sustain = 0f, release = 4.ms) }
        partial(modes[1], gain = 0.13f * level) { envelope(attack = 0.ms, decay = 22.ms, sustain = 0f, release = 3.ms) }
        partial(modes[2], gain = 0.08f * level) { envelope(attack = 0.ms, decay = 13.ms, sustain = 0f, release = 3.ms) }
        partial(modes[3], gain = 0.04f * level) { envelope(attack = 0.ms, decay = 7.ms, sustain = 0f, release = 2.ms) }
        noise(NoiseColor.WHITE, seed = seed, gain = 0.045f * level)
        pitch(bodyHz.toDouble().hz, (bodyHz * 0.9f).toDouble().hz, 70.ms)
        envelope(attack = 1.ms, decay = 75.ms, sustain = 0f, release = 15.ms)
        highPass(140.hz)
        lowPass(9_000.hz)
    }
}

/**
 * A tile slid across the mat from the boneyard, then set down: band-limited pink noise under a
 * swell and fade, and a click comb whose single audible pulse lands as the slide ends. The comb
 * period is the slide length; its delayed attack hides the pulse at the start, and the note-off
 * releases it before the next. Length, click colour and grain are seeded by [index].
 */
private fun AudioProgramBuilder.tileSlide(name: String, index: Int) {
    fun unit(salt: Long) = dominoesSeededUnit(DRAW_SEED + salt, index)
    val slideMs = 145 + (12 * unit(1)).toInt()
    val baseHz = 1_000f / slideMs
    sfx(name) {
        noise(NoiseColor.PINK, seed = DRAW_SEED + 100 + index, gain = 0.24f)
        clickComb(
            centerHz = 1_700f * (1f + 0.10f * unit(2)), baseHz = baseHz, spacing = 1f, gain = 0.40f,
            attackMs = slideMs - 5, decayMs = 60, releaseMs = 30,
        )
        pitch(baseHz.toDouble().hz, baseHz.toDouble().hz, slideMs.ms)
        envelope(attack = 25.ms, decay = (slideMs - 25).ms, sustain = 0.45f, release = 70.ms)
        highPass((520 + (60 * unit(3)).toInt()).hz)
        lowPass(3_600.hz)
    }
}

/** [partials] Hann-weighted partials around [centerHz], [spacing] apart in ratio: one clack per comb period. */
private fun SoundEffectBuilder.clickComb(
    centerHz: Float,
    baseHz: Float,
    spacing: Float,
    gain: Float,
    attackMs: Int,
    decayMs: Int,
    partials: Int = COMB_PARTIALS,
    releaseMs: Int = 10,
) {
    val center = centerHz / baseHz
    val weights = List(partials) { k -> (0.5 - 0.5 * cos(2.0 * PI * (k + 1) / (partials + 1))).toFloat() }
    val total = weights.sum()
    weights.forEachIndexed { k, weight ->
        val ratio = center + (k - (partials - 1) / 2f) * spacing
        partial(ratio, gain = 2f * gain * weight / total) {
            envelope(attack = attackMs.ms, decay = decayMs.ms, sustain = 0f, release = releaseMs.ms)
        }
    }
}

/**
 * The tine voice rolled through [midiNotes]: each later note swells in over a longer attack (the
 * only way to sequence notes inside one SFX voice) and its short ding peaks where it arrives.
 * An optional [chord] swells in under the roll and fades over [chordDecayMs].
 */
private fun AudioProgramBuilder.tineRoll(
    name: String,
    midiNotes: List<Int>,
    spacingMs: Int,
    decayMs: Int,
    gain: Float,
    cutoffHz: Double = 3_200.0,
    chord: List<Int> = emptyList(),
    chordAttackMs: Int = 0,
    chordDecayMs: Int = 0,
) {
    sfx(name) {
        midiNotes.forEachIndexed { index, midi ->
            val ratio = DominoesScore.ratio(midi - DominoesScore.SFX_ROOT)
            val attack = if (index == 0) 3 else spacingMs * index
            partial(ratio, gain = gain) { envelope(attack = attack.ms, decay = decayMs.ms, sustain = 0f, release = 30.ms) }
            partial(ratio * 2f, gain = gain * 0.28f) {
                envelope(attack = attack.ms, decay = (decayMs * 2 / 5).ms, sustain = 0f, release = 10.ms)
            }
            partial(ratio * TINE_DING, gain = gain * 0.10f) {
                envelope(attack = attack.ms, decay = 35.ms, sustain = 0f, release = 5.ms)
            }
        }
        chord.forEach { midi ->
            partial(DominoesScore.ratio(midi - DominoesScore.SFX_ROOT), gain = gain * 0.55f) {
                envelope(attack = chordAttackMs.ms, decay = chordDecayMs.ms, sustain = 0f, release = 40.ms)
            }
        }
        val length = maxOf(spacingMs * (midiNotes.size - 1) + decayMs, if (chord.isEmpty()) 0 else chordAttackMs + chordDecayMs)
        val root = DominoesScore.hz(DominoesScore.SFX_ROOT)
        pitch(root.hz, root.hz, length.ms)
        envelope(attack = 1.ms, sustain = 1f, release = 120.ms)
        lowPass(cutoffHz.hz)
    }
}

private const val TINE = "dominoes_tine"
private const val TINE_SOFT = "dominoes_tine_soft"
private const val BASS = "dominoes_bass"
private const val BRUSH = "dominoes_brush"
private const val REED = "dominoes_reed"
private const val TINE_DING = 7.13f
private const val PLAY_SEED = 0xD011_1100L
private const val DRAW_SEED = 0xD011_1200L
private const val COMB_PARTIALS = 10
private const val PLAY_BODY_HZ = 330f

/** An object, not a top-level list: top-level values of this file initialize after [DominoesProgram]. */
private object Ceramic {
    /** Plate modes over the play's body: inharmonic, so the clack reads as a hard tile, not wood. */
    val PlateModes = listOf(6.4f, 9.7f, 14.1f, 19.8f)
}

/** The original score of the Dominoes music, in F major, 3/4. */
internal object DominoesScore {
    /** Quarter notes a minute, three to a bar. */
    const val BPM = 72f
    const val BEATS_PER_BAR = 3

    /** The engine's cycle is four beats; one 3/4 bar a cycle needs a cycle tempo of 72 × 4 / 3. */
    const val CYCLE_TEMPO = BPM * 4f / BEATS_PER_BAR

    /** Eighth notes: six steps a bar. */
    const val STEPS_PER_BAR = 6

    /** Pitch classes of F major: F, G, A, B♭, C, D, E. */
    val PITCH_CLASSES = setOf(5, 7, 9, 10, 0, 2, 4)
    private val HUMANIZE = CycleTime.of(1, 96)

    /** The frequency ratio of [semitones] above (or below) a reference. */
    fun ratio(semitones: Int): Float = 2.0.pow(semitones / 12.0).toFloat()

    /** The equal-tempered frequency of [midi]. */
    fun hz(midi: Int): Double = 440.0 * 2.0.pow((midi - 69) / 12.0)

    // The tonal SFX, as MIDI notes on the F3 tine.
    const val SFX_ROOT = 53
    val PointsToYou = listOf(65, 69, 72, 77)
    val PointsToAi = listOf(57, 60, 65)
    val MatchWinArpeggio = listOf(60, 65, 69, 72, 77)
    val MatchWinChord = listOf(53, 57, 60, 65)
    val MatchLoss = listOf(72, 69, 67, 65)
    val tonalSfxNotes: List<Int> get() = PointsToYou + PointsToAi + MatchWinArpeggio + MatchWinChord + MatchLoss

    /** A note placed at [step] for [length] steps of a phrase grid. */
    class Placed(val step: Int, val length: Int, val midi: Int, val velocity: Float)

    private fun p(step: Int, length: Int, midi: Int, velocity: Float) = Placed(step, length, midi, velocity)

    /** A bar's harmony: the bass root, the bass's walking fifth (or none) and the off-beat dyad. */
    class Chord(val root: Int, val fifth: Int?, val dyad: List<Int>)

    private val F = Chord(41, 48, listOf(57, 60))
    private val Dm = Chord(38, 45, listOf(57, 62))
    private val Bb = Chord(46, 53, listOf(58, 62))
    private val C = Chord(48, 43, listOf(55, 64))
    private val Am = Chord(45, 52, listOf(60, 64))
    private val Gm = Chord(43, 50, listOf(58, 62))
    private val FHome = Chord(41, null, listOf(57, 60))

    /** A four-bar phrase (or the two-bar vamp): its harmony, the tine melody and the reed line. */
    enum class Part(val chords: List<Chord>, val lead: List<Placed>, val reed: List<Placed>) {
        // Tine phrases on an eighth grid (6 steps a bar, 4 bars). Every note holds three steps
        // (a half bar, 1.25 s), just longer than the tine's 1.17 s, so no voice runs on in silence.
        DEAL(
            listOf(F, Dm, Bb, C),
            listOf(
                p(0, 3, 69, 0.52f), p(2, 3, 72, 0.42f), p(4, 3, 69, 0.40f),
                p(6, 3, 74, 0.50f), p(9, 3, 72, 0.40f),
                p(12, 3, 70, 0.48f), p(14, 3, 74, 0.40f), p(16, 3, 77, 0.44f),
                p(18, 3, 76, 0.46f), p(21, 3, 72, 0.40f),
            ),
            listOf(p(0, 6, 76, 0.50f), p(6, 6, 77, 0.46f), p(12, 6, 74, 0.48f), p(18, 6, 76, 0.44f)),
        ),
        CHATTER(
            listOf(F, Am, Gm, C),
            listOf(
                p(0, 3, 72, 0.50f), p(3, 3, 69, 0.40f),
                p(6, 3, 76, 0.48f), p(8, 3, 72, 0.40f), p(10, 3, 69, 0.38f),
                p(12, 3, 74, 0.46f), p(14, 3, 70, 0.40f), p(16, 3, 67, 0.40f),
                p(18, 3, 72, 0.44f), p(21, 3, 67, 0.38f),
            ),
            listOf(p(0, 6, 72, 0.48f), p(6, 6, 76, 0.46f), p(12, 6, 74, 0.46f), p(18, 6, 79, 0.44f)),
        ),
        MUSING(
            listOf(Bb, F, Gm, C),
            listOf(
                p(0, 3, 74, 0.44f), p(4, 3, 65, 0.36f),
                p(6, 3, 69, 0.46f), p(9, 3, 65, 0.36f),
                p(12, 3, 67, 0.44f), p(14, 3, 70, 0.40f), p(16, 3, 74, 0.40f),
                p(18, 3, 72, 0.46f), p(20, 3, 67, 0.36f),
            ),
            emptyList(),
        ),
        HOME(
            listOf(Bb, F, C, FHome),
            listOf(
                p(0, 3, 77, 0.40f), p(2, 3, 74, 0.36f),
                p(6, 3, 69, 0.40f), p(8, 3, 72, 0.34f),
                p(12, 3, 67, 0.40f), p(15, 3, 64, 0.34f),
                p(18, 3, 65, 0.42f),
            ),
            emptyList(),
        ),
        VAMP(listOf(F, C), emptyList(), emptyList()),
    }

    /** One section of the form; every tonal track follows the same sections, so the harmony stays aligned. */
    class Section(
        val part: Part?,
        val bars: Int,
        val degrade: Float = 0f,
        val seed: Long = 0L,
    ) {
        val allMuted: Boolean get() = part == null
        val leadMuted: Boolean get() = part == null || part.lead.isEmpty()
        val reedMuted: Boolean get() = part == null || part.reed.isEmpty()
    }

    /** 55 bars: the four phrases, two vamps, silent bars, and seeded degradations of the tine. */
    val Form = listOf(
        Section(Part.DEAL, 4),
        Section(Part.CHATTER, 4),
        Section(Part.VAMP, 2),
        Section(Part.DEAL, 4, degrade = 0.25f, seed = 0xD011_0A21L),
        Section(Part.MUSING, 4),
        Section(Part.HOME, 4),
        Section(null, 1),
        Section(Part.CHATTER, 4, degrade = 0.30f, seed = 0xD011_0A22L),
        Section(Part.MUSING, 4, degrade = 0.20f, seed = 0xD011_0A23L),
        Section(Part.DEAL, 4, degrade = 0.15f, seed = 0xD011_0A24L),
        Section(Part.VAMP, 2),
        Section(Part.HOME, 4, degrade = 0.10f, seed = 0xD011_0A25L),
        Section(null, 2),
        Section(Part.CHATTER, 4, degrade = 0.20f, seed = 0xD011_0A26L),
        Section(Part.MUSING, 4, degrade = 0.35f, seed = 0xD011_0A27L),
        Section(Part.HOME, 4, degrade = 0.20f, seed = 0xD011_0A28L),
    )

    // Brushes: a sweep on the bar, taps on beats two and three, and a light "and" (6 steps a bar, 2 bars).
    val Brush = listOf(
        p(0, 1, 60, 0.50f), p(2, 1, 60, 0.34f), p(4, 1, 60, 0.38f),
        p(6, 1, 60, 0.46f), p(8, 1, 60, 0.32f), p(10, 1, 60, 0.30f), p(11, 1, 60, 0.20f),
    )

    fun bassNotes(part: Part): List<Placed> = part.chords.flatMapIndexed { bar, chord ->
        listOfNotNull(
            p(bar * STEPS_PER_BAR, 2, chord.root, 0.55f),
            chord.fifth?.let { p(bar * STEPS_PER_BAR + 4, 2, it, 0.36f) },
        )
    }

    fun chordNotes(part: Part): List<Placed> = part.chords.flatMapIndexed { bar, chord ->
        val start = bar * STEPS_PER_BAR
        listOf(
            p(start + 2, 2, chord.dyad[0], 0.40f), p(start + 2, 2, chord.dyad[1], 0.34f),
            p(start + 4, 2, chord.dyad[0], 0.32f), p(start + 4, 2, chord.dyad[1], 0.28f),
        )
    }

    val allNotes: List<Placed>
        get() = Part.entries.flatMap { it.lead + it.reed + bassNotes(it) + chordNotes(it) } + Brush

    /** The section's tine line, humanized late and degraded with the section's seed. */
    fun lead(section: Section): Pattern<AudioNote>? {
        val part = section.part ?: return null
        if (part.lead.isEmpty()) return null
        val line = phrase(bars = part.chords.size, notes = part.lead)
        val varied = if (section.degrade > 0f) line.degrade(probability = section.degrade, seed = section.seed) else line
        // Humanize is signed; the shift keeps every offset late, so no note slips back before its section.
        return varied.humanize(maxOffset = HUMANIZE, seed = 0xD011_0A01L).shift(HUMANIZE)
    }

    fun bass(part: Part?): Pattern<AudioNote>? = part?.let { phrase(bars = it.chords.size, notes = bassNotes(it)) }

    fun chords(part: Part?): Pattern<AudioNote>? = part?.let { phrase(bars = it.chords.size, notes = chordNotes(it)) }

    fun reed(part: Part?): Pattern<AudioNote>? =
        part?.takeIf { it.reed.isNotEmpty() }?.let { phrase(bars = it.chords.size, notes = it.reed) }

    /**
     * Packs the [Placed] notes into as few lanes as possible and stacks the lanes, so notes of
     * different lengths can overlap. A lane is one sequence of equal cells, so it holds notes of
     * one length whose steps agree modulo that length; a clash opens another lane. Fewer lanes
     * keep the scheduler's per-block pattern query cheap.
     */
    fun phrase(bars: Int, notes: List<Placed>, stepsPerBar: Int = STEPS_PER_BAR): Pattern<AudioNote> {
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
