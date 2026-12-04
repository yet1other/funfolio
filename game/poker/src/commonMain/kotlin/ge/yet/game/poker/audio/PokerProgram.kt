package ge.yet.game.poker.audio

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
 * Poker's original program: "late lounge".
 *
 * Music is in A natural minor (A Aeolian) at 70 BPM in a slow swing: the bar is cut into
 * twelve triplet eighths, and the lines sit on the long-short swung pairs. A soft-mallet
 * vibraphone, whose bars beat slowly like a vibraphone's turning fans, plays four original
 * four-bar phrases over an upright bass in "two" (the root on beat one, a fifth on beat three)
 * and muted horn chords that breathe in and out once a bar (minor ninths, major sevenths and a
 * minor seventh on the fifth; no raised leading tone). The form runs 54 bars, about 3 min 5 s:
 * two-bar vamps where the vibraphone lays out, silent bars, and seeded degradations of the
 * phrases. The `tension` control brings in finger snaps on two and four, then a muted guitar
 * comping the swung "Charleston" figure, then a harmon-muted horn in long tones (a big pot, an
 * all-in). The `presence` control thins the music while an AI thinks: those three layers drop
 * out and the vibraphone softens to 60 %; the bass and the horn chords carry on. The `backdrop`
 * control takes the whole mix down 3 dB while you have to act. No drum kit, no kick.
 *
 * Every voice is game-owned and decays to silence inside its slot, because the engine ends a
 * music note at its slot without a release (the shared pads and bass keep a sustain level and
 * would click). The SFX are felt, card stock and clay play tokens; the tonal ones use the
 * vibraphone and horn voices in A minor. No casino jingle, coin or slot-machine sound.
 *
 * Two techniques work around a single trigger with no internal delay:
 * - runs of clicks (the tokens, the knuckle taps, the refused two-step) are equal-spaced partial
 *   combs: partials one base frequency apart add up in phase once per base period, so the comb
 *   sounds as a click at that rate; a rising base makes the clicks come faster as a stack settles;
 * - a rolled figure starts each later note with a longer attack, and each note is a three-sine
 *   cluster spaced `1 / start` Hz apart, so it adds up in phase exactly where the note arrives
 *   (a strike, not a swell) and then beats on like the vibraphone's fans.
 */
internal val PokerProgram = audioProgram {
    tempo(PokerScore.BPM)
    val tension = control(PokerAudio.Tension.value, default = PokerTension.BETWEEN_HANDS, range = 0f..1f)
    // 1 while you act; the adapter fades it to 0 while an AI thinks.
    val presence = control(PokerAudio.Presence.value, default = 1f, range = 0f..1f)
    // 1 while you wait; 0 while you have to act (the whole mix 3 dB down).
    val backdrop = control(PokerAudio.Backdrop.value, default = 1f, range = 0f..1f)
    val drop = backdrop.map(PokerAudio.ACTING_GAIN, 1f)

    instrument(VIBES) {
        // A soft-mallet metal bar: the fundamental, a second sine a few cents off (the slow beat of the
        // fans, without a per-sample vibrato), the bar's two-octave mode and a short mallet tick.
        oscillator(OscillatorShape.SINE, gain = 0.20f)
        partial(PokerScore.FAN_BEAT, gain = 0.07f)
        partial(4f, gain = 0.05f) { envelope(attack = 1.ms, decay = 420.ms, sustain = 0f, release = 10.ms) }
        partial(9.92f, gain = 0.014f) { envelope(attack = 0.ms, decay = 45.ms, sustain = 0f, release = 3.ms) }
        envelope(attack = 3.ms, decay = 1_640.ms, sustain = 0f, release = 20.ms)
        lowPass(noteFrequency(ratio = 6f, offsetHz = 600f))
    }
    instrument(BASS) {
        // An upright bass plucked in "two": a round body, the octave and twelfth fading first.
        oscillator(OscillatorShape.SINE, gain = 0.34f)
        partial(2f, gain = 0.14f) { envelope(attack = 1.ms, decay = 300.ms, sustain = 0f, release = 10.ms) }
        partial(3f, gain = 0.05f) { envelope(attack = 1.ms, decay = 110.ms, sustain = 0f, release = 5.ms) }
        envelope(attack = 6.ms, decay = 1_600.ms, sustain = 0f, release = 20.ms)
        lowPass(900.hz)
    }
    instrument(HORNS) {
        // Muted horns holding a chord: a slow breath in, a long fade, a soft second harmonic under a low-pass.
        oscillator(OscillatorShape.SINE, gain = 0.22f)
        partial(2f, gain = 0.07f)
        envelope(attack = 900.ms, decay = 2_400.ms, sustain = 0f, release = 40.ms)
        lowPass(1_400.hz)
    }
    instrument(SNAP) {
        // A finger snap: a short band of white noise, no pitch, no drum body.
        noise(NoiseColor.WHITE, seed = 0x9C3A_0B01L, gain = 0.55f)
        envelope(attack = 1.ms, decay = 110.ms, sustain = 0f, release = 10.ms)
        bandPass(2_300.hz, resonance = 0.30f)
        highPass(900.hz)
    }
    instrument(COMP) {
        // A muted archtop guitar: a short, dry pluck, gone before the next stab.
        oscillator(OscillatorShape.SINE, gain = 0.22f)
        partial(2f, gain = 0.10f) { envelope(attack = 1.ms, decay = 160.ms, sustain = 0f, release = 10.ms) }
        partial(4f, gain = 0.03f) { envelope(attack = 0.ms, decay = 50.ms, sustain = 0f, release = 3.ms) }
        envelope(attack = 2.ms, decay = 540.ms, sustain = 0f, release = 15.ms)
        lowPass(noteFrequency(ratio = 4f, offsetHz = 300f))
    }
    instrument(HARMON) {
        // A harmon-muted horn: thin in the fundamental, strong upper harmonics, a quick swell and a long fade.
        oscillator(OscillatorShape.SINE, gain = 0.08f)
        partial(2f, gain = 0.09f)
        partial(3f, gain = 0.06f)
        envelope(attack = 110.ms, decay = 1_530.ms, sustain = 0f, release = 30.ms)
        highPass(350.hz)
        lowPass(noteFrequency(ratio = 5f, offsetHz = 200f))
    }

    musicTrack("poker_vibes") {
        instrument(VIBES)
        gain(tension.map(0.30f, 0.34f) * presence.map(0.6f, 1f) * drop)
        pan(-0.12f)
        reverb(send = 0.26f)
        arrangement { PokerScore.Form.forEach { section(it.bars, PokerScore.vibes(it), muted = it.leadMuted) } }
    }
    musicTrack("poker_bass") {
        instrument(BASS)
        gain(tension.map(0.26f, 0.30f) * drop)
        arrangement { PokerScore.Form.forEach { section(it.bars, PokerScore.bass(it.part), muted = it.allMuted) } }
    }
    musicTrack("poker_horns") {
        instrument(HORNS)
        gain(tension.map(0.20f, 0.24f) * drop)
        pan(0.10f)
        reverb(send = 0.20f)
        arrangement { PokerScore.Form.forEach { section(it.bars, PokerScore.horns(it.part), muted = it.allMuted) } }
    }
    musicTrack("poker_snaps") {
        instrument(SNAP)
        // Nearly silent between hands; snaps on two and four once the board is out and the pot grows.
        gain(tension.map(0f, 1f) * tension.map(0f, 0.60f) * presence.map(0f, 1f) * drop)
        pan(0.30f)
        arrangement {
            val snaps = PokerScore.phrase(bars = 2, notes = PokerScore.Snaps)
                .humanize(maxOffset = CycleTime.of(1, 192), seed = 0x9C3A_0B02L)
                .shift(CycleTime.of(1, 192))
            section(cycles = 8, notes = snaps.degrade(probability = 0.08f, seed = 0x9C3A_0B03L))
            section(cycles = 6, notes = snaps.degrade(probability = 0.30f, seed = 0x9C3A_0B04L))
            section(cycles = 1, muted = true)
        }
    }
    musicTrack("poker_comp") {
        instrument(COMP)
        // From the middle of the range: the swung "Charleston" stabs, beat one and the "and" of two.
        gain(tension.map(0f, 1f) * tension.map(0f, 1f) * tension.map(0f, 0.55f) * presence.map(0f, 1f) * drop)
        pan(-0.28f)
        reverb(send = 0.14f)
        arrangement { PokerScore.Form.forEach { section(it.bars, PokerScore.comp(it.part), muted = it.allMuted) } }
    }
    musicTrack("poker_harmon") {
        instrument(HARMON)
        // Only near the top of the range: a big pot against your chips, or a seat all-in.
        gain(
            tension.map(0f, 1f) * tension.map(0f, 1f) * tension.map(0f, 1f) * tension.map(0f, 0.60f) *
                presence.map(0f, 1f) * drop,
        )
        pan(0.22f)
        reverb(send = 0.30f)
        arrangement { PokerScore.Form.forEach { section(it.bars, PokerScore.harmon(it.part), muted = it.harmonMuted) } }
    }

    // ---- SFX: card stock, felt and clay play tokens ----

    // One card flicked onto the felt: a brief hiss of card stock and a soft landing. The most
    // frequent sound (twelve cards a hand at a full table, 60 ms apart), so it is short and light.
    PokerAudio.DealVariants.forEachIndexed { index, name -> cardFlick(name.value, index) }
    PokerAudio.FoldVariants.forEachIndexed { index, name -> cardsSlid(name.value, index) }
    PokerAudio.FlipVariants.forEachIndexed { index, name -> cardFlip(name.value, index) }
    PokerAudio.Chips.forEachIndexed { size, variants ->
        variants.forEachIndexed { index, name -> tokens(name.value, size, index, firm = false) }
    }
    PokerAudio.Raise.forEachIndexed { size, variants ->
        variants.forEachIndexed { index, name -> tokens(name.value, size, index, firm = true) }
    }

    // A check: two soft knuckle taps on the felt.
    sfx(PokerAudio.Check.value) {
        clickComb(centerHz = 330f, baseHz = 7.4f, gain = 0.20f, attackMs = 1, decayMs = 400, partials = 8)
        clickComb(centerHz = 1_150f, baseHz = 7.4f, gain = 0.035f, attackMs = 1, decayMs = 160, partials = 6)
        pitch(7.4.hz, 7.6.hz, 190.ms)
        envelope(attack = 1.ms, sustain = 1f, release = 40.ms)
        lowPass(1_600.hz)
    }
    // Refused: a muted low two-step, the second a little lower, well under a check.
    sfx(PokerAudio.InvalidRaise.value) {
        clickComb(centerHz = 165f, baseHz = 8.2f, gain = 0.13f, attackMs = 1, decayMs = 300, partials = 8)
        pitch(8.2.hz, 7.4.hz, 220.ms)
        envelope(attack = 2.ms, decay = 330.ms, sustain = 0f, release = 20.ms)
        lowPass(520.hz)
    }
    // All-in: the whole stack pushed across the felt (a swelling slide), then a clatter of tokens
    // that comes faster as they settle.
    sfx(PokerAudio.AllIn.value) {
        noise(NoiseColor.PINK, seed = 0x9C3A_2401L, gain = 0.20f)
        clickComb(centerHz = 2_900f, baseHz = 14f, gain = 0.30f, attackMs = 380, decayMs = 420, partials = 16)
        clickComb(centerHz = 1_250f, baseHz = 14f, gain = 0.10f, attackMs = 380, decayMs = 300, partials = 8)
        pitch(14.hz, 26.hz, 760.ms)
        envelope(attack = 380.ms, decay = 520.ms, sustain = 0f, release = 40.ms)
        highPass(260.hz)
        lowPass(5_200.hz)
    }
    // A pot to an opponent: the tokens drawn across the felt and stacked, no bell.
    sfx(PokerAudio.PotToAi.value) {
        noise(NoiseColor.PINK, seed = 0x9C3A_2501L, gain = 0.08f)
        clickComb(centerHz = 2_600f, baseHz = 18f, gain = 0.16f, attackMs = 120, decayMs = 360, partials = 14)
        pitch(18.hz, 24.hz, 420.ms)
        envelope(attack = 90.ms, decay = 380.ms, sustain = 0f, release = 30.ms)
        highPass(300.hz)
        lowPass(4_800.hz)
    }

    // ---- Tonal SFX: the vibraphone and horn voices in A minor ----

    // A pot to you: the tokens gathered (a short clatter), then the vibraphone rolls A4, C5, E5 and
    // a soft bell on A5.
    sfx(PokerAudio.PotToYou.value) {
        clickComb(centerHz = 2_750f, baseHz = PokerScore.SFX_BASE_HZ, gain = 0.10f, attackMs = 1, decayMs = 300, partials = 12)
        PokerScore.PotRoll.forEachIndexed { index, midi ->
            struckNote(midi, startMs = 140 + 110 * index, decayMs = 700, gain = 0.085f)
        }
        struckNote(PokerScore.POT_BELL, startMs = 140 + 110 * PokerScore.PotRoll.size, decayMs = 1_300, gain = 0.075f, bell = true)
        tonalLength(1_900)
        lowPass(4_200.hz)
    }
    // The table won: a rolled vibraphone cadence A3, E4, A4, C5, E5, then a bell on A5 with its octave below.
    sfx(PokerAudio.TableWon.value) {
        PokerScore.WinRoll.forEachIndexed { index, midi ->
            struckNote(midi, startMs = if (index == 0) 4 else 130 * index, decayMs = 900, gain = 0.085f)
        }
        val bell = 130 * PokerScore.WinRoll.size + 60
        struckNote(PokerScore.WIN_BELL, startMs = bell, decayMs = 1_900, gain = 0.08f, bell = true)
        struckNote(PokerScore.WIN_BELL - 12, startMs = bell, decayMs = 1_600, gain = 0.045f)
        tonalLength(bell + 2_000)
        lowPass(4_500.hz)
    }
    // Bust: a low felt thud, then the horns fall C4 to A3 and fade.
    sfx(PokerAudio.Bust.value) {
        // The thud: 82, 137 and 200 Hz, gone in a fifth of a second.
        listOf(3f to 0.16f, 5f to 0.08f, 7.3f to 0.035f).forEach { (ratio, level) ->
            partial(ratio, gain = level) { envelope(attack = 2.ms, decay = 220.ms, sustain = 0f, release = 10.ms) }
        }
        PokerScore.BustFall.forEachIndexed { index, midi ->
            val ratio = PokerScore.ratioToBase(midi)
            val start = 320 + 520 * index
            listOf(1f to 0.11f, 2f to 0.035f, 3f to 0.016f).forEach { (harmonic, level) ->
                partial(ratio * harmonic, gain = level) {
                    envelope(attack = start.ms, decay = (900 + 300 * index).ms, sustain = 0f, release = 30.ms)
                }
            }
        }
        tonalLength(320 + 520 + 1_200 + 100)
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

/**
 * A card flicked onto the felt: a short band of white noise (the card stock in the air) and a soft
 * thump where it lands. Band, length, landing time and level are seeded by [index].
 */
private fun AudioProgramBuilder.cardFlick(name: String, index: Int) {
    fun unit(salt: Long) = pokerSeededUnit(DEAL_SEED + salt, index)
    val landHz = 170f * (1f + 0.08f * unit(1))
    val level = 1f + 0.08f * unit(2)
    val landMs = 32 + (5 * unit(3)).toInt()
    sfx(name) {
        noise(NoiseColor.WHITE, seed = DEAL_SEED + 100 + index, gain = 0.21f * level)
        partial(1f, gain = 0.12f * level) { envelope(attack = landMs.ms, decay = 32.ms, sustain = 0f, release = 5.ms) }
        partial(2.3f, gain = 0.04f * level) { envelope(attack = landMs.ms, decay = 14.ms, sustain = 0f, release = 3.ms) }
        pitch(landHz.toDouble().hz, (landHz * 0.92f).toDouble().hz, (landMs + 30).ms)
        envelope(attack = 2.ms, decay = (landMs + 34).ms, sustain = 0f, release = 8.ms)
        highPass(110.hz)
        lowPass((6_400 + (700 * unit(4)).toInt()).hz)
    }
}

/** Two cards slid face down across the felt to the muck: a soft swell of pink noise and a light stop. */
private fun AudioProgramBuilder.cardsSlid(name: String, index: Int) {
    fun unit(salt: Long) = pokerSeededUnit(FOLD_SEED + salt, index)
    val slideMs = 210 + (20 * unit(1)).toInt()
    sfx(name) {
        noise(NoiseColor.PINK, seed = FOLD_SEED + 100 + index, gain = 0.20f)
        partial(1f, gain = 0.07f) { envelope(attack = slideMs.ms, decay = 40.ms, sustain = 0f, release = 5.ms) }
        partial(2.6f, gain = 0.02f) { envelope(attack = slideMs.ms, decay = 18.ms, sustain = 0f, release = 3.ms) }
        val stopHz = 200f * (1f + 0.06f * unit(2))
        pitch(stopHz.toDouble().hz, stopHz.toDouble().hz, slideMs.ms)
        envelope(attack = 45.ms, decay = (slideMs - 45).ms, sustain = 0.25f, release = 60.ms)
        highPass(150.hz)
        lowPass((2_600 + (250 * unit(3)).toInt()).hz)
    }
}

/** A community card turned over: a crisp snap of card stock, two quick ticks and a short hiss. */
private fun AudioProgramBuilder.cardFlip(name: String, index: Int) {
    fun unit(salt: Long) = pokerSeededUnit(FLIP_SEED + salt, index)
    val baseHz = 30f * (1f + 0.06f * unit(1))
    sfx(name) {
        noise(NoiseColor.WHITE, seed = FLIP_SEED + 100 + index, gain = 0.12f)
        clickComb(centerHz = 3_600f * (1f + 0.07f * unit(2)), baseHz = baseHz, gain = 0.20f, attackMs = 1, decayMs = 60, partials = 12)
        pitch(baseHz.toDouble().hz, (baseHz * 1.1f).toDouble().hz, 50.ms)
        envelope(attack = 1.ms, decay = 55.ms, sustain = 0f, release = 8.ms)
        highPass(1_400.hz)
        lowPass(8_000.hz)
    }
}

/**
 * Clay play tokens set down on the felt: a click comb whose base rises, so the clicks come faster
 * as the stack settles, with a low "body" comb under it. [size] sets how many tokens (three clicks,
 * about five, about eight); a [firm] raise is louder, a little brighter and sets the stack down with
 * a felt thock. Colour, rate and level are seeded by [index].
 */
private fun AudioProgramBuilder.tokens(name: String, size: Int, index: Int, firm: Boolean) {
    fun unit(salt: Long) = pokerSeededUnit(CHIP_SEED + 10L * size + salt, index)
    val lengthMs = PokerScore.TOKEN_MS[size]
    val startHz = PokerScore.TOKEN_HZ[size] * (1f + 0.05f * unit(1))
    val endHz = startHz * (1.25f + 0.06f * unit(2))
    val level = (if (firm) 1.25f else 1f) * (1f + 0.06f * unit(3))
    val bright = if (firm) 1.08f else 1f
    sfx(name) {
        clickComb(
            centerHz = 3_000f * bright * (1f + 0.07f * unit(4)), baseHz = startHz, gain = 0.26f * level,
            attackMs = 1, decayMs = lengthMs * 2, partials = 16,
        )
        clickComb(
            centerHz = 1_200f * (1f + 0.07f * unit(5)), baseHz = startHz, gain = 0.10f * level,
            attackMs = 1, decayMs = lengthMs * 2, partials = 8,
        )
        if (firm) {
            partial(150f / startHz, gain = 0.07f) { envelope(attack = 1.ms, decay = 70.ms, sustain = 0f, release = 5.ms) }
        }
        noise(NoiseColor.PINK, seed = CHIP_SEED + 100 + 10 * size + index, gain = 0.012f)
        pitch(startHz.toDouble().hz, endHz.toDouble().hz, lengthMs.ms)
        envelope(attack = 1.ms, sustain = 1f, release = 25.ms)
        highPass(90.hz)
        lowPass(7_000.hz)
    }
}

/** [partials] Hann-weighted partials around [centerHz], one [baseHz] apart: one click per base period. */
private fun SoundEffectBuilder.clickComb(centerHz: Float, baseHz: Float, gain: Float, attackMs: Int, decayMs: Int, partials: Int) {
    val center = centerHz / baseHz
    val weights = List(partials) { k -> (0.5 - 0.5 * cos(2.0 * PI * (k + 1) / (partials + 1))).toFloat() }
    val total = weights.sum()
    weights.forEachIndexed { k, weight ->
        val ratio = center + (k - (partials - 1) / 2f)
        partial(ratio, gain = 2f * gain * weight / total) {
            envelope(attack = attackMs.ms, decay = decayMs.ms, sustain = 0f, release = 10.ms)
        }
    }
}

/**
 * The vibraphone note [midi] struck [startMs] after the trigger, over a constant base of
 * [PokerScore.SFX_BASE_HZ]: a three-sine cluster spaced `1000 / startMs` Hz apart adds up in phase
 * exactly at the strike, while the attack ramp keeps it quiet before; after the strike the cluster
 * beats on at that rate, like the fans. A [bell] adds the bar's inharmonic upper mode.
 */
private fun SoundEffectBuilder.struckNote(midi: Int, startMs: Int, decayMs: Int, gain: Float, bell: Boolean = false) {
    val ratio = PokerScore.ratioToBase(midi)
    if (startMs < CLUSTER_MIN_MS) {
        // Struck at once: one sine, as loud as a cluster at its strike.
        partial(ratio, gain = gain * 1.6f) { envelope(attack = startMs.ms, decay = decayMs.ms, sustain = 0f, release = 20.ms) }
    } else {
        val spread = (1_000.0 / startMs / PokerScore.SFX_BASE_HZ).toFloat()
        for (k in -1..1) {
            val level = if (k == 0) gain else gain * 0.3f
            partial(ratio + k * spread, gain = level) { envelope(attack = startMs.ms, decay = decayMs.ms, sustain = 0f, release = 20.ms) }
        }
    }
    partial(ratio * 4f, gain = gain * 0.25f) { envelope(attack = startMs.ms, decay = (decayMs / 4).ms, sustain = 0f, release = 10.ms) }
    if (bell) {
        partial(ratio * 2.76f, gain = gain * 0.18f) { envelope(attack = startMs.ms, decay = (decayMs / 5).ms, sustain = 0f, release = 10.ms) }
    }
}

/** A tonal SFX over the constant base: the voice holds [lengthMs], then releases. */
private fun SoundEffectBuilder.tonalLength(lengthMs: Int) {
    pitch(PokerScore.SFX_BASE_HZ.toDouble().hz, PokerScore.SFX_BASE_HZ.toDouble().hz, lengthMs.ms)
    envelope(attack = 1.ms, sustain = 1f, release = 120.ms)
}

private const val CLUSTER_MIN_MS = 80
private const val VIBES = "poker_vibes"
private const val BASS = "poker_bass"
private const val HORNS = "poker_horns"
private const val SNAP = "poker_snap"
private const val COMP = "poker_comp"
private const val HARMON = "poker_harmon"
private const val DEAL_SEED = 0x9C3A_1100L
private const val FOLD_SEED = 0x9C3A_1200L
private const val FLIP_SEED = 0x9C3A_1300L
private const val CHIP_SEED = 0x9C3A_1400L

/** The original score of the Poker music, in A natural minor, a slow swing in 4/4. */
internal object PokerScore {
    const val BPM = 70f

    /** Triplet eighths: twelve steps a bar; a swung pair is steps 0 and 2 of a beat. */
    const val STEPS_PER_BAR = 12

    /** Pitch classes of A natural minor: A, B, C, D, E, F, G. */
    val PITCH_CLASSES = setOf(9, 11, 0, 2, 4, 5, 7)

    /** The vibraphone's second sine, 13 cents sharp: a slow beat, 3 to 7 Hz over the melody's range. */
    const val FAN_BEAT = 1.0075f

    private val HUMANIZE = CycleTime.of(1, 144)

    /** The frequency ratio of [semitones] above (or below) a reference. */
    fun ratio(semitones: Int): Float = 2.0.pow(semitones / 12.0).toFloat()

    /** The equal-tempered frequency of [midi]. */
    fun hz(midi: Int): Double = 440.0 * 2.0.pow((midi - 69) / 12.0)

    /** The constant base of the tonal SFX: A0, so every A is a whole-number ratio. */
    const val SFX_BASE_HZ = 27.5f

    fun ratioToBase(midi: Int): Float = (hz(midi) / SFX_BASE_HZ).toFloat()

    /** Token sounds by size: how long the clicks run (three, about five, about eight clicks). */
    val TOKEN_MS = intArrayOf(96, 172, 250)

    /** Token sounds by size: the click rate at the start (it rises by a quarter as the stack settles). */
    val TOKEN_HZ = floatArrayOf(20f, 22f, 25f)

    // The tonal SFX, as MIDI notes.
    val PotRoll = listOf(69, 72, 76)
    const val POT_BELL = 81
    val WinRoll = listOf(57, 64, 69, 72, 76)
    const val WIN_BELL = 81
    val BustFall = listOf(60, 57)
    val tonalSfxNotes: List<Int> get() = PotRoll + POT_BELL + WinRoll + WIN_BELL + (WIN_BELL - 12) + BustFall

    /** A note placed at [step] for [length] steps of a phrase grid. */
    class Placed(val step: Int, val length: Int, val midi: Int, val velocity: Float)

    private fun p(step: Int, length: Int, midi: Int, velocity: Float) = Placed(step, length, midi, velocity)

    /** A bar's harmony: the bass root, the bass on beat three (or none), the horn chord and the comp chord. */
    class Chord(val root: Int, val third: Int?, val horns: List<Int>, val comp: List<Int>)

    private val Am9 = Chord(45, 40, listOf(60, 67), listOf(67, 72))
    private val Fmaj9 = Chord(41, 48, listOf(57, 64), listOf(64, 69))
    private val Dm9 = Chord(38, 45, listOf(60, 65), listOf(65, 72))
    private val Em7 = Chord(40, 47, listOf(55, 62), listOf(67, 74))
    private val G9 = Chord(43, 50, listOf(59, 65), listOf(65, 71))
    private val Cmaj7 = Chord(48, 43, listOf(59, 64), listOf(64, 71))
    private val Bm7b5 = Chord(47, 41, listOf(57, 62), listOf(62, 69))
    private val AmHome = Chord(45, null, listOf(60, 64), listOf(64, 69))

    /** A four-bar phrase (or the two-bar vamp): its harmony, the vibraphone line and the muted horn's answers. */
    enum class Part(val chords: List<Chord>, val lead: List<Placed>, val harmon: List<Placed>) {
        // Vibraphone lines on the triplet grid (12 steps a bar, 4 bars). Every note holds six steps
        // (half a bar, 1.71 s), just longer than the vibraphone's 1.66 s, so no voice runs on in silence.
        DEAL(
            listOf(Am9, Fmaj9, Dm9, Em7),
            listOf(
                p(0, 6, 76, 0.52f), p(5, 6, 74, 0.36f), p(6, 6, 72, 0.46f), p(11, 6, 71, 0.34f),
                p(12, 6, 69, 0.48f), p(17, 6, 72, 0.34f), p(18, 6, 76, 0.44f),
                p(24, 6, 77, 0.50f), p(29, 6, 76, 0.36f), p(30, 6, 74, 0.44f), p(33, 6, 69, 0.36f),
                p(36, 6, 71, 0.46f), p(38, 6, 74, 0.34f), p(42, 6, 76, 0.40f),
            ),
            listOf(p(6, 6, 79, 0.42f), p(18, 6, 76, 0.36f), p(30, 6, 81, 0.40f)),
        ),
        TURN(
            listOf(Dm9, G9, Cmaj7, Fmaj9),
            listOf(
                p(0, 6, 81, 0.46f), p(3, 6, 79, 0.36f), p(5, 6, 77, 0.34f), p(6, 6, 76, 0.44f),
                p(12, 6, 74, 0.44f), p(15, 6, 71, 0.34f), p(18, 6, 77, 0.40f),
                p(24, 6, 76, 0.48f), p(27, 6, 79, 0.36f), p(30, 6, 83, 0.40f),
                p(36, 6, 81, 0.42f), p(41, 6, 79, 0.32f), p(42, 6, 76, 0.38f),
            ),
            listOf(p(6, 6, 81, 0.40f), p(18, 6, 77, 0.36f), p(30, 6, 79, 0.40f)),
        ),
        RIVER(
            listOf(Bm7b5, Em7, Fmaj9, Em7),
            listOf(
                p(0, 6, 74, 0.42f), p(2, 6, 77, 0.34f), p(6, 6, 69, 0.40f),
                p(12, 6, 71, 0.42f), p(14, 6, 67, 0.32f), p(18, 6, 74, 0.38f),
                p(24, 6, 72, 0.44f), p(27, 6, 76, 0.34f), p(30, 6, 79, 0.38f),
                p(36, 6, 71, 0.40f), p(42, 6, 69, 0.34f),
            ),
            listOf(p(6, 6, 74, 0.40f), p(18, 6, 71, 0.34f), p(30, 6, 76, 0.38f)),
        ),
        HOME(
            listOf(Dm9, Em7, Fmaj9, AmHome),
            listOf(
                p(0, 6, 77, 0.40f), p(2, 6, 76, 0.34f), p(6, 6, 74, 0.40f),
                p(12, 6, 71, 0.40f), p(14, 6, 74, 0.32f), p(18, 6, 67, 0.36f),
                p(24, 6, 69, 0.40f), p(27, 6, 72, 0.34f), p(30, 6, 76, 0.38f),
                p(36, 6, 69, 0.42f), p(36, 6, 64, 0.30f),
            ),
            listOf(p(6, 6, 79, 0.38f), p(18, 6, 74, 0.34f), p(30, 6, 76, 0.36f), p(42, 6, 69, 0.36f)),
        ),
        VAMP(listOf(Am9, Dm9), emptyList(), emptyList()),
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
        val harmonMuted: Boolean get() = part == null || part.harmon.isEmpty()
    }

    /** 54 bars: the four phrases, two vamps, silent bars, and seeded degradations of the vibraphone. */
    val Form = listOf(
        Section(Part.DEAL, 4),
        Section(Part.DEAL, 4, degrade = 0.20f, seed = 0x9C3A_0A21L),
        Section(Part.TURN, 4),
        Section(Part.VAMP, 2),
        Section(Part.RIVER, 4),
        Section(Part.HOME, 4),
        Section(null, 1),
        Section(Part.TURN, 4, degrade = 0.30f, seed = 0x9C3A_0A22L),
        Section(Part.RIVER, 4, degrade = 0.25f, seed = 0x9C3A_0A23L),
        Section(Part.DEAL, 4, degrade = 0.30f, seed = 0x9C3A_0A24L),
        Section(Part.VAMP, 2),
        Section(Part.HOME, 4, degrade = 0.15f, seed = 0x9C3A_0A25L),
        Section(null, 1),
        Section(Part.RIVER, 4, degrade = 0.35f, seed = 0x9C3A_0A26L),
        Section(Part.DEAL, 4, degrade = 0.20f, seed = 0x9C3A_0A27L),
        Section(Part.HOME, 4, degrade = 0.25f, seed = 0x9C3A_0A28L),
    )

    // Finger snaps on two and four, a light swung pickup now and then (12 steps a bar, 2 bars).
    val Snaps = listOf(
        p(3, 1, 60, 0.50f), p(9, 1, 60, 0.46f),
        p(15, 1, 60, 0.48f), p(21, 1, 60, 0.44f), p(23, 1, 60, 0.20f),
    )

    fun bassNotes(part: Part): List<Placed> = part.chords.flatMapIndexed { bar, chord ->
        listOfNotNull(
            p(bar * STEPS_PER_BAR, 6, chord.root, 0.56f),
            chord.third?.let { p(bar * STEPS_PER_BAR + 6, 6, it, 0.40f) },
        )
    }

    fun hornNotes(part: Part): List<Placed> = part.chords.flatMapIndexed { bar, chord ->
        chord.horns.mapIndexed { voice, midi -> p(bar * STEPS_PER_BAR, STEPS_PER_BAR, midi, 0.42f - 0.04f * voice) }
    }

    fun compNotes(part: Part): List<Placed> = part.chords.flatMapIndexed { bar, chord ->
        val start = bar * STEPS_PER_BAR
        chord.comp.flatMapIndexed { voice, midi ->
            listOf(p(start, 2, midi, 0.44f - 0.04f * voice), p(start + 5, 2, midi, 0.34f - 0.03f * voice))
        }
    }

    val allNotes: List<Placed>
        get() = Part.entries.flatMap { it.lead + it.harmon + bassNotes(it) + hornNotes(it) + compNotes(it) } + Snaps

    /** The section's vibraphone line, humanized late and degraded with the section's seed. */
    fun vibes(section: Section): Pattern<AudioNote>? {
        val part = section.part ?: return null
        if (part.lead.isEmpty()) return null
        val line = phrase(bars = part.chords.size, notes = part.lead)
        val varied = if (section.degrade > 0f) line.degrade(probability = section.degrade, seed = section.seed) else line
        // Humanize is signed; the shift keeps every offset late, so no note slips back before its section.
        return varied.humanize(maxOffset = HUMANIZE, seed = 0x9C3A_0A01L).shift(HUMANIZE)
    }

    fun bass(part: Part?): Pattern<AudioNote>? = part?.let { phrase(bars = it.chords.size, notes = bassNotes(it)) }

    fun horns(part: Part?): Pattern<AudioNote>? = part?.let { phrase(bars = it.chords.size, notes = hornNotes(it)) }

    fun comp(part: Part?): Pattern<AudioNote>? = part?.let { phrase(bars = it.chords.size, notes = compNotes(it)) }

    fun harmon(part: Part?): Pattern<AudioNote>? =
        part?.takeIf { it.harmon.isNotEmpty() }?.let { phrase(bars = it.chords.size, notes = it.harmon) }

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
