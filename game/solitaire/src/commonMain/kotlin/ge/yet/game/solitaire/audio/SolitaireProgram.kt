package ge.yet.game.solitaire.audio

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
import ge.yet.game.miniapp.audio.presets.SoftRain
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
 * Solitaire's original program: "rainy window".
 *
 * Music is in E♭ major at 60 BPM in 4/4 (one engine cycle is one bar, four seconds). The
 * shared `SoftRain` ambience (density 0.3, gain 0.14) runs under everything; its glass drops
 * fall on E♭-major notes, which is why the centre is E♭ major and not E♭ Lydian. Over it a
 * soft music-box bell plays a sparse original line, one note every two or three beats, and a
 * warm felt bass sounds on some bar starts. The form runs 44 bars (2 min 56 s): four phrases,
 * seeded degradations of them, and silent bars where only the rain goes on.
 *
 * The `tension` control (the share of cards on the foundations; 1 during the automatic finish)
 * brings in three quiet layers: a lower second bell line (linear), a soft pad that swells and
 * fades inside each bar (quadratic), and a high glint on the off-bars (cubic, near the end).
 * No drums, no kick.
 *
 * Every voice is game-owned and decays to silence inside its slot, because the engine ends a
 * music note at its slot without a release. The SFX are paper cards on a felt mat; the tonal
 * ones (the suit chime, the win, the finish flicks) use E♭.
 *
 * Two techniques sequence events inside a single trigger, which has no internal delay:
 * - a later note starts with a longer attack, and a short "ding" partial under the same attack
 *   marks where it arrives (the suit chime, the rolled win chord);
 * - runs of clicks (the riffle, the deal's seven flicks, the refused two-step, the tap that
 *   ends a slide) are equal-spaced partial combs: partials [spacing] apart in ratio add up in
 *   phase once per `1 / (spacing * base Hz)` seconds, so a comb sounds as clicks at that rate.
 */
internal val SolitaireProgram = audioProgram {
    tempo(SolitaireScore.BPM)
    val tension = control(SolitaireAudio.Tension.value, default = 0f, range = 0f..1f)

    instrument(BELL) {
        // A soft music-box bell: a round fundamental, a short octave, a stretched fourth
        // partial and a very short "ding" for the strike.
        oscillator(OscillatorShape.SINE, gain = 0.24f)
        partial(2f, gain = 0.05f) { envelope(attack = 1.ms, decay = 700.ms, sustain = 0f, release = 10.ms) }
        partial(4.07f, gain = 0.022f) { envelope(attack = 1.ms, decay = 240.ms, sustain = 0f, release = 5.ms) }
        partial(BELL_DING, gain = 0.016f) { envelope(attack = 0.ms, decay = 40.ms, sustain = 0f, release = 3.ms) }
        envelope(attack = 2.ms, decay = 1_850.ms, sustain = 0f, release = 20.ms)
        lowPass(noteFrequency(ratio = 7f, offsetHz = 300f))
    }
    instrument(BELL_LOW) {
        // The second line: the same bell, rounder and shorter, so it answers and does not compete.
        oscillator(OscillatorShape.SINE, gain = 0.22f)
        partial(2f, gain = 0.035f) { envelope(attack = 1.ms, decay = 420.ms, sustain = 0f, release = 10.ms) }
        partial(BELL_DING, gain = 0.008f) { envelope(attack = 0.ms, decay = 25.ms, sustain = 0f, release = 3.ms) }
        envelope(attack = 4.ms, decay = 1_500.ms, sustain = 0f, release = 20.ms)
        lowPass(noteFrequency(ratio = 5f, offsetHz = 200f))
    }
    instrument(FELT_BASS) {
        // A felt hammer on a low string: a slow-ish attack, the octave and twelfth for a phone speaker.
        oscillator(OscillatorShape.SINE, gain = 0.32f)
        partial(2f, gain = 0.10f) { envelope(attack = 2.ms, decay = 500.ms, sustain = 0f, release = 10.ms) }
        partial(3f, gain = 0.03f) { envelope(attack = 2.ms, decay = 160.ms, sustain = 0f, release = 5.ms) }
        envelope(attack = 12.ms, decay = 3_000.ms, sustain = 0f, release = 30.ms)
        lowPass(700.hz)
    }
    instrument(PAD) {
        // A soft pad that swells for 0.7 s and fades to silence before the bar ends.
        oscillator(OscillatorShape.SINE, gain = 0.16f)
        partial(2f, gain = 0.04f)
        partial(3f, gain = 0.012f)
        envelope(attack = 700.ms, decay = 3_100.ms, sustain = 0f, release = 30.ms)
        lowPass(1_600.hz)
    }
    instrument(GLINT) {
        // A high, short glint, like light on the wet glass.
        oscillator(OscillatorShape.SINE, gain = 0.12f)
        partial(2f, gain = 0.025f) { envelope(attack = 1.ms, decay = 180.ms, sustain = 0f, release = 5.ms) }
        envelope(attack = 2.ms, decay = 800.ms, sustain = 0f, release = 15.ms)
        lowPass(6_000.hz)
    }

    include(SoftRain(name = RAIN, seed = RAIN_SEED, gain = 0.14f, density = 0.3f))

    musicTrack("solitaire_bell") {
        instrument(BELL)
        gain(tension.map(0.30f, 0.33f))
        pan(-0.10f)
        reverb(send = 0.30f)
        arrangement { SolitaireScore.Form.forEach { section(it.bars, SolitaireScore.lead(it), muted = it.muted) } }
    }
    musicTrack("solitaire_bass") {
        instrument(FELT_BASS)
        gain(0.30f)
        reverb(send = 0.08f)
        arrangement { SolitaireScore.Form.forEach { section(it.bars, SolitaireScore.bass(it.part), muted = it.muted) } }
    }
    musicTrack("solitaire_counter") {
        instrument(BELL_LOW)
        // Linear: a few cards home already bring the second line in, softly.
        gain(tension.map(0f, 0.34f))
        pan(0.22f)
        reverb(send = 0.30f)
        arrangement { SolitaireScore.Form.forEach { section(it.bars, SolitaireScore.counter(it), muted = it.muted) } }
    }
    musicTrack("solitaire_pad") {
        instrument(PAD)
        // Quadratic: heard from about half the deck home.
        gain(tension.map(0f, 1f) * tension.map(0f, 0.46f))
        reverb(send = 0.25f)
        arrangement { SolitaireScore.Form.forEach { section(it.bars, SolitaireScore.pad(it.part), muted = it.muted) } }
    }
    musicTrack("solitaire_glint") {
        instrument(GLINT)
        // Cubic: only near the end and during the automatic finish.
        gain(tension.map(0f, 1f) * tension.map(0f, 1f) * tension.map(0f, 0.32f))
        pan(0.30f)
        reverb(send = 0.35f)
        arrangement { SolitaireScore.Form.forEach { section(it.bars, SolitaireScore.glint(it.part), muted = it.muted) } }
    }

    // ---- SFX: paper cards on a felt mat ----

    // A new deal, part one: a soft riffle, two flutter combs at crossing rates over a fading hiss.
    sfx(SolitaireAudio.NewDeal.value) {
        noise(NoiseColor.PINK, seed = 0x5011_2001L, gain = 0.22f)
        clickComb(centerHz = 3_400f, baseHz = RIFFLE_HZ, spacing = 1f, gain = 0.12f, attackMs = 1, decayMs = 400, partials = 12)
        clickComb(centerHz = 2_400f, baseHz = RIFFLE_HZ, spacing = 0.77f, gain = 0.09f, attackMs = 1, decayMs = 380, partials = 10)
        pitch(RIFFLE_HZ.toDouble().hz, (RIFFLE_HZ * 0.8f).toDouble().hz, 400.ms)
        envelope(attack = 6.ms, decay = 394.ms, sustain = 0f, release = 20.ms)
        highPass(700.hz)
        lowPass(7_000.hz)
    }
    // Part two, played by the adapter as the riffle ends: seven light flicks 80 ms apart as the
    // columns are dealt. The comb's eighth pulse falls after the note-off and is released.
    sfx(SolitaireAudio.DealFlicks.value) {
        noise(NoiseColor.WHITE, seed = 0x5011_2002L, gain = 0.02f)
        clickComb(centerHz = 2_100f, baseHz = DEAL_FLICK_HZ, spacing = 1f, gain = 0.17f, attackMs = 1, decayMs = 1_400, partials = 12)
        clickComb(centerHz = 700f, baseHz = DEAL_FLICK_HZ, spacing = 1f, gain = 0.05f, attackMs = 1, decayMs = 1_400, partials = 6)
        pitch(DEAL_FLICK_HZ.toDouble().hz, DEAL_FLICK_HZ.toDouble().hz, 520.ms)
        envelope(attack = 1.ms, sustain = 1f, release = 25.ms)
        highPass(400.hz)
        lowPass(8_000.hz)
    }
    SolitaireAudio.StockTurnVariants.forEachIndexed { index, name -> cardFlick(name.value, index) }
    SolitaireAudio.MoveVariants.forEachIndexed { index, name -> cardSlide(name.value, index) }

    // A card home on its foundation: a crisp tap, a small E♭4 body and a bright paper edge.
    sfx(SolitaireAudio.Foundation.value) {
        oscillator(OscillatorShape.SINE, gain = 0.20f)
        partial(4.2f, gain = 0.07f) { envelope(attack = 0.ms, decay = 14.ms, sustain = 0f, release = 3.ms) }
        partial(7.9f, gain = 0.035f) { envelope(attack = 0.ms, decay = 7.ms, sustain = 0f, release = 2.ms) }
        noise(NoiseColor.WHITE, seed = 0x5011_2401L, gain = 0.12f)
        pitch(SolitaireScore.hz(63).hz, (SolitaireScore.hz(63) * 0.96).hz, 45.ms)
        envelope(attack = 0.ms, decay = 55.ms, sustain = 0f, release = 10.ms)
        highPass(160.hz)
        lowPass(9_000.hz)
    }
    // A card turned face up: a soft paper swell and a light flop as it lands, 130 ms later.
    sfx(SolitaireAudio.Reveal.value) {
        noise(NoiseColor.PINK, seed = 0x5011_2501L, gain = 0.26f)
        clickComb(centerHz = 1_100f, baseHz = REVEAL_HZ, spacing = 1f, gain = 0.22f, attackMs = 125, decayMs = 40, releaseMs = 15)
        pitch(REVEAL_HZ.toDouble().hz, REVEAL_HZ.toDouble().hz, 130.ms)
        envelope(attack = 40.ms, decay = 90.ms, sustain = 0.5f, release = 50.ms)
        highPass(350.hz)
        lowPass(3_000.hz)
    }
    // The waste turned over onto the stock: a swish that swells and fades, and a soft pat as the
    // pile lands, 260 ms later.
    sfx(SolitaireAudio.Recycle.value) {
        noise(NoiseColor.PINK, seed = 0x5011_2601L, gain = 0.60f)
        noise(NoiseColor.WHITE, seed = 0x5011_2602L, gain = 0.10f)
        clickComb(centerHz = 900f, baseHz = RECYCLE_HZ, spacing = 1f, gain = 0.20f, attackMs = 255, decayMs = 40, releaseMs = 15, partials = 8)
        pitch(RECYCLE_HZ.toDouble().hz, RECYCLE_HZ.toDouble().hz, 260.ms)
        envelope(attack = 90.ms, decay = 170.ms, sustain = 0.2f, release = 50.ms)
        highPass(500.hz)
        lowPass(4_500.hz)
    }
    // Refused: a muted low two-step around B♭3, the second a little lower, well under a move.
    sfx(SolitaireAudio.Refused.value) {
        clickComb(centerHz = 233f, baseHz = 7.5f, spacing = 1f, gain = 0.15f, attackMs = 1, decayMs = 300, partials = 8)
        pitch(7.5.hz, 6.8.hz, 220.ms)
        envelope(attack = 2.ms, decay = 330.ms, sustain = 0f, release = 20.ms)
        lowPass(600.hz)
    }

    // ---- Tonal SFX in E♭ ----

    // A suit complete: a two-note wooden chime, B♭4 up to E♭5.
    sfx(SolitaireAudio.SuitComplete.value) {
        SolitaireScore.SuitChime.forEachIndexed { index, midi ->
            val ratio = SolitaireScore.ratio(midi - SolitaireScore.SFX_ROOT)
            val attack = if (index == 0) 1 else SUIT_SPACING_MS * index
            partial(ratio, gain = 0.20f) { envelope(attack = attack.ms, decay = 520.ms, sustain = 0f, release = 30.ms) }
            partial(ratio * 3.93f, gain = 0.06f) { envelope(attack = attack.ms, decay = 60.ms, sustain = 0f, release = 5.ms) }
            partial(ratio * 9.2f, gain = 0.02f) { envelope(attack = attack.ms, decay = 12.ms, sustain = 0f, release = 3.ms) }
        }
        val root = SolitaireScore.hz(SolitaireScore.SFX_ROOT)
        pitch(root.hz, root.hz, (SUIT_SPACING_MS + 520).ms)
        envelope(attack = 1.ms, sustain = 1f, release = 80.ms)
        lowPass(4_500.hz)
    }
    // The finish: a light pitched flick per card, E♭5 rising a semitone a step to E♭6.
    SolitaireAudio.FinishSteps.forEachIndexed { step, name ->
        val hz = SolitaireScore.hz(SolitaireScore.FINISH_ROOT + step)
        sfx(name.value) {
            oscillator(OscillatorShape.SINE, gain = 0.15f)
            partial(2f, gain = 0.04f) { envelope(attack = 0.ms, decay = 25.ms, sustain = 0f, release = 3.ms) }
            noise(NoiseColor.WHITE, seed = 0x5011_2801L + step, gain = 0.06f)
            pitch(hz.hz, (hz * 0.995).hz, 45.ms)
            envelope(attack = 1.ms, decay = 55.ms, sustain = 0f, release = 10.ms)
            highPass(300.hz)
            lowPass(8_000.hz)
        }
    }
    // The win: E♭3, B♭3, G4, E♭5 rolled up on a warm felt voice, then the bell on E♭6 on top.
    sfx(SolitaireAudio.Win.value) {
        SolitaireScore.WinChord.forEachIndexed { index, midi ->
            val ratio = SolitaireScore.ratio(midi - SolitaireScore.WIN_ROOT)
            val attack = if (index == 0) 3 else WIN_SPACING_MS * index
            partial(ratio, gain = 0.11f) { envelope(attack = attack.ms, decay = 1_900.ms, sustain = 0f, release = 40.ms) }
            partial(ratio * 2f, gain = 0.03f) { envelope(attack = attack.ms, decay = 600.ms, sustain = 0f, release = 10.ms) }
        }
        val top = SolitaireScore.ratio(SolitaireScore.WIN_BELL - SolitaireScore.WIN_ROOT)
        partial(top, gain = 0.12f) { envelope(attack = WIN_BELL_MS.ms, decay = 2_000.ms, sustain = 0f, release = 40.ms) }
        partial(top * 2f, gain = 0.022f) { envelope(attack = WIN_BELL_MS.ms, decay = 700.ms, sustain = 0f, release = 10.ms) }
        partial(top * 4.07f, gain = 0.010f) { envelope(attack = WIN_BELL_MS.ms, decay = 240.ms, sustain = 0f, release = 5.ms) }
        partial(top * BELL_DING, gain = 0.012f) { envelope(attack = WIN_BELL_MS.ms, decay = 40.ms, sustain = 0f, release = 3.ms) }
        val root = SolitaireScore.hz(SolitaireScore.WIN_ROOT)
        pitch(root.hz, root.hz, (WIN_BELL_MS + 2_000).ms)
        envelope(attack = 1.ms, sustain = 1f, release = 150.ms)
        lowPass(5_000.hz)
    }

    musicBus {
        compressor(threshold = 0.5f, ratio = 2f, attack = 15.ms, release = 200.ms, makeupGain = 1f)
        limiter(ceiling = 0.8f, release = 120.ms)
    }
    sfxBus {
        limiter(ceiling = 0.9f, release = 60.ms)
    }
}

/**
 * A dry card flicked off the stock: a short band of white noise and a small paper body. Pitch,
 * level, band and grain are seeded by [index].
 */
private fun AudioProgramBuilder.cardFlick(name: String, index: Int) {
    fun unit(salt: Long) = solitaireSeededUnit(FLICK_SEED + salt, index)
    val level = 1f + 0.06f * unit(1)
    val bodyHz = 900.0 * (1.0 + 0.08 * unit(2))
    sfx(name) {
        noise(NoiseColor.WHITE, seed = FLICK_SEED + 100 + index, gain = 0.40f * level)
        oscillator(OscillatorShape.SINE, gain = 0.10f * level)
        pitch(bodyHz.hz, (bodyHz * 0.85).hz, 40.ms)
        envelope(attack = 1.ms, decay = (34 + (6 * unit(3)).toInt()).ms, sustain = 0f, release = 8.ms)
        highPass((800 + (150 * unit(4)).toInt()).hz)
        lowPass((6_800 + (600 * unit(5)).toInt()).hz)
    }
}

/**
 * A card slid onto a card: band-limited pink noise under a quick swell and fade, and a click
 * comb whose single audible pulse lands as the slide ends. The comb period is the slide length;
 * its delayed attack hides the pulse at the start, and the note-off releases it before the next.
 * Length, click colour and band are seeded by [index].
 */
private fun AudioProgramBuilder.cardSlide(name: String, index: Int) {
    fun unit(salt: Long) = solitaireSeededUnit(SLIDE_SEED + salt, index)
    val slideMs = 76 + (8 * unit(1)).toInt()
    val baseHz = 1_000f / slideMs
    sfx(name) {
        noise(NoiseColor.PINK, seed = SLIDE_SEED + 100 + index, gain = 0.80f)
        clickComb(
            centerHz = 1_500f * (1f + 0.10f * unit(2)), baseHz = baseHz, spacing = 1f, gain = 0.60f,
            attackMs = slideMs - 4, decayMs = 40, releaseMs = 20,
        )
        pitch(baseHz.toDouble().hz, baseHz.toDouble().hz, slideMs.ms)
        envelope(attack = 12.ms, decay = (slideMs - 12).ms, sustain = 0.35f, release = 25.ms)
        highPass((500 + (60 * unit(3)).toInt()).hz)
        lowPass(4_200.hz)
    }
}

/** [partials] Hann-weighted partials around [centerHz], [spacing] apart in ratio: one click per comb period. */
private fun SoundEffectBuilder.clickComb(
    centerHz: Float,
    baseHz: Float,
    spacing: Float,
    gain: Float,
    attackMs: Int,
    decayMs: Int,
    partials: Int = COMB_PARTIALS,
    sustain: Float = 0f,
    releaseMs: Int = 10,
) {
    val center = centerHz / baseHz
    val weights = List(partials) { k -> (0.5 - 0.5 * cos(2.0 * PI * (k + 1) / (partials + 1))).toFloat() }
    val total = weights.sum()
    weights.forEachIndexed { k, weight ->
        val ratio = center + (k - (partials - 1) / 2f) * spacing
        partial(ratio, gain = 2f * gain * weight / total) {
            envelope(attack = attackMs.ms, decay = decayMs.ms, sustain = sustain, release = releaseMs.ms)
        }
    }
}

private const val BELL = "solitaire_bell"
private const val BELL_LOW = "solitaire_bell_low"
private const val FELT_BASS = "solitaire_felt_bass"
private const val PAD = "solitaire_pad"
private const val GLINT = "solitaire_glint"
private const val RAIN = "solitaire_rain"
private const val RAIN_SEED = 2_026_12_02L
private const val BELL_DING = 6.9f
private const val FLICK_SEED = 0x5011_1100L
private const val SLIDE_SEED = 0x5011_1200L
private const val COMB_PARTIALS = 10
private const val DEAL_FLICK_HZ = 12.5f
private const val RIFFLE_HZ = 34f
private const val REVEAL_HZ = 1_000f / 130f
private const val RECYCLE_HZ = 1_000f / 260f
private const val SUIT_SPACING_MS = 140
private const val WIN_SPACING_MS = 90
private const val WIN_BELL_MS = 420

/** The original score of the Solitaire music, in E♭ major, 4/4. */
internal object SolitaireScore {
    const val BPM = 60f

    /** Quarter notes: four steps a bar, one second a step. */
    const val STEPS_PER_BAR = 4

    /** Pitch classes of E♭ major: E♭, F, G, A♭, B♭, C, D. */
    val PITCH_CLASSES = setOf(3, 5, 7, 8, 10, 0, 2)
    private val HUMANIZE = CycleTime.of(1, 128)

    /** The frequency ratio of [semitones] above (or below) a reference. */
    fun ratio(semitones: Int): Float = 2.0.pow(semitones / 12.0).toFloat()

    /** The equal-tempered frequency of [midi]. */
    fun hz(midi: Int): Double = 440.0 * 2.0.pow((midi - 69) / 12.0)

    // The tonal SFX, as MIDI notes.
    const val SFX_ROOT = 63
    val SuitChime = listOf(70, 75)
    const val WIN_ROOT = 51
    val WinChord = listOf(51, 58, 67, 75)
    const val WIN_BELL = 87
    const val FINISH_ROOT = 75
    val tonalSfxNotes: List<Int> get() = SuitChime + WinChord + WIN_BELL

    /** A note placed at [step] for [length] steps of a phrase grid. */
    class Placed(val step: Int, val length: Int, val midi: Int, val velocity: Float)

    private fun p(step: Int, length: Int, midi: Int, velocity: Float) = Placed(step, length, midi, velocity)

    /** A bar's harmony: the felt-bass root, the pad dyad and the high glint. */
    class Chord(val root: Int, val dyad: List<Int>, val glint: Int)

    private val Eb = Chord(39, listOf(55, 58), 91)
    private val Cm = Chord(36, listOf(55, 63), 87)
    private val Ab = Chord(44, listOf(60, 63), 84)
    private val Bb = Chord(46, listOf(62, 65), 86)
    private val Fm = Chord(41, listOf(56, 60), 89)
    private val EbOverG = Chord(43, listOf(58, 63), 91)

    /**
     * A four-bar phrase: its harmony, the bars with a felt-bass note, the bell line and the
     * second line. Bell notes hold two beats (2 s), just longer than the bell's 1.87 s.
     */
    enum class Part(val chords: List<Chord>, val bassBars: Set<Int>, val lead: List<Placed>, val counter: List<Placed>) {
        WINDOW(
            listOf(Eb, Cm, Ab, Bb),
            setOf(0, 2),
            listOf(p(0, 2, 79, 0.50f), p(3, 2, 77, 0.40f), p(5, 2, 75, 0.42f), p(8, 2, 72, 0.44f), p(10, 2, 75, 0.38f), p(13, 2, 74, 0.42f)),
            listOf(p(1, 2, 70, 0.42f), p(6, 2, 67, 0.38f), p(9, 2, 68, 0.40f), p(14, 2, 65, 0.36f)),
        ),
        DRIFT(
            listOf(Ab, EbOverG, Fm, Bb),
            setOf(0, 2),
            listOf(p(0, 2, 84, 0.46f), p(2, 2, 82, 0.40f), p(5, 2, 79, 0.42f), p(8, 2, 80, 0.44f), p(11, 2, 77, 0.38f), p(14, 2, 74, 0.40f)),
            listOf(p(3, 2, 75, 0.40f), p(6, 2, 70, 0.38f), p(10, 2, 72, 0.40f), p(12, 2, 70, 0.34f)),
        ),
        LAMPLIGHT(
            listOf(Cm, Ab, Eb, Bb),
            setOf(1, 3),
            listOf(p(1, 2, 75, 0.40f), p(3, 2, 79, 0.44f), p(6, 2, 84, 0.46f), p(9, 2, 82, 0.40f), p(12, 2, 77, 0.42f)),
            listOf(p(0, 2, 67, 0.38f), p(5, 2, 75, 0.40f), p(10, 2, 67, 0.36f), p(14, 2, 74, 0.38f)),
        ),
        HOME(
            listOf(Ab, Bb, Eb, Eb),
            setOf(0, 2),
            listOf(p(0, 2, 84, 0.42f), p(3, 2, 80, 0.38f), p(6, 2, 77, 0.40f), p(8, 2, 79, 0.40f), p(11, 2, 75, 0.44f)),
            listOf(p(2, 2, 75, 0.38f), p(5, 2, 74, 0.36f), p(9, 2, 70, 0.36f), p(13, 2, 67, 0.34f)),
        ),
    }

    /** One section of the form; every tonal track follows the same sections, so the harmony stays aligned. */
    class Section(val part: Part?, val bars: Int, val degrade: Float = 0f, val seed: Long = 0L) {
        val muted: Boolean get() = part == null
    }

    /** 44 bars: the four phrases, seeded degradations of the bell lines, and silent bars of rain. */
    val Form = listOf(
        Section(Part.WINDOW, 4),
        Section(null, 1),
        Section(Part.DRIFT, 4),
        Section(Part.WINDOW, 4, degrade = 0.25f, seed = 0x5011_0A21L),
        Section(null, 2),
        Section(Part.LAMPLIGHT, 4),
        Section(Part.HOME, 4),
        Section(null, 1),
        Section(Part.DRIFT, 4, degrade = 0.30f, seed = 0x5011_0A22L),
        Section(Part.LAMPLIGHT, 4, degrade = 0.20f, seed = 0x5011_0A23L),
        Section(null, 2),
        Section(Part.WINDOW, 4, degrade = 0.35f, seed = 0x5011_0A24L),
        Section(Part.HOME, 4, degrade = 0.15f, seed = 0x5011_0A25L),
        Section(null, 2),
    )

    fun bassNotes(part: Part): List<Placed> =
        part.bassBars.sorted().map { bar -> p(bar * STEPS_PER_BAR, STEPS_PER_BAR, part.chords[bar].root, 0.55f) }

    fun padNotes(part: Part): List<Placed> = part.chords.flatMapIndexed { bar, chord ->
        listOf(p(bar * STEPS_PER_BAR, STEPS_PER_BAR, chord.dyad[0], 0.42f), p(bar * STEPS_PER_BAR, STEPS_PER_BAR, chord.dyad[1], 0.36f))
    }

    /** The glint: beat three of the second and fourth bars. */
    fun glintNotes(part: Part): List<Placed> =
        listOf(1, 3).map { bar -> p(bar * STEPS_PER_BAR + 2, 1, part.chords[bar].glint, 0.40f) }

    val allNotes: List<Placed>
        get() = Part.entries.flatMap { it.lead + it.counter + bassNotes(it) + padNotes(it) + glintNotes(it) }

    /** The section's bell line, humanized late and degraded with the section's seed. */
    fun lead(section: Section): Pattern<AudioNote>? = section.part?.let { line(it.lead, section, section.seed) }

    /** The second line, degraded with its own seed so it does not drop the same notes as the bell. */
    fun counter(section: Section): Pattern<AudioNote>? = section.part?.let { line(it.counter, section, section.seed + 7) }

    fun bass(part: Part?): Pattern<AudioNote>? = part?.let { phrase(bars = it.chords.size, notes = bassNotes(it)) }

    fun pad(part: Part?): Pattern<AudioNote>? = part?.let { phrase(bars = it.chords.size, notes = padNotes(it)) }

    fun glint(part: Part?): Pattern<AudioNote>? = part?.let { phrase(bars = it.chords.size, notes = glintNotes(it)) }

    private fun line(notes: List<Placed>, section: Section, seed: Long): Pattern<AudioNote> {
        val line = phrase(bars = section.part!!.chords.size, notes = notes)
        val varied = if (section.degrade > 0f) line.degrade(probability = section.degrade, seed = seed) else line
        // Humanize is signed; the shift keeps every offset late, so no note slips back before its section.
        return varied.humanize(maxOffset = HUMANIZE, seed = 0x5011_0A01L).shift(HUMANIZE)
    }

    /**
     * Packs the [Placed] notes into as few lanes as possible and stacks the lanes, so notes of
     * different lengths can overlap. A lane is one sequence of equal cells, so it holds notes of
     * one length whose steps agree modulo that length; a clash opens another lane.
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
