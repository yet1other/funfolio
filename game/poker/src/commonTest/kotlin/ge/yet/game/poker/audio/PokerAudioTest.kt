package ge.yet.game.poker.audio

import ge.yet.game.miniapp.audio.AudioCommandRejection
import ge.yet.game.miniapp.audio.AudioCommandResult
import ge.yet.game.miniapp.audio.AudioControlName
import ge.yet.game.miniapp.audio.AudioDuration
import ge.yet.game.miniapp.audio.AudioProgram
import ge.yet.game.miniapp.audio.MiniAppAudio
import ge.yet.game.miniapp.audio.SfxName
import ge.yet.game.miniapp.audio.testing.ExperimentalMiniAppAudioTestingApi
import ge.yet.game.poker.audio.PokerAudioAnalysis.SAMPLE_RATE
import ge.yet.game.poker.audio.PokerAudioAnalysis.audibleMs
import ge.yet.game.poker.audio.PokerAudioAnalysis.centroidHz
import ge.yet.game.poker.audio.PokerAudioAnalysis.clickTimesMs
import ge.yet.game.poker.audio.PokerAudioAnalysis.magnitudeAt
import ge.yet.game.poker.audio.PokerAudioAnalysis.maxStep
import ge.yet.game.poker.audio.PokerAudioAnalysis.mono
import ge.yet.game.poker.audio.PokerAudioAnalysis.peak
import ge.yet.game.poker.audio.PokerAudioAnalysis.renderMusic
import ge.yet.game.poker.audio.PokerAudioAnalysis.renderSfx
import ge.yet.game.poker.audio.PokerAudioAnalysis.rms
import ge.yet.game.poker.domain.model.PokerSetup
import kotlinx.coroutines.test.runTest
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalMiniAppAudioTestingApi::class)
class PokerAudioTest {
    // ---- declaration ----

    @Test
    fun program_declares_the_typed_sfx_six_music_layers_and_the_three_controls() {
        assertEquals(PokerAudio.allSfx.map { it.value }.toSet(), PokerProgram.soundEffects.map { it.name.value }.toSet())
        assertEquals(PokerAudio.allSfx.size, PokerAudio.allSfx.toSet().size)
        assertEquals(
            setOf("poker_vibes", "poker_bass", "poker_horns", "poker_snaps", "poker_comp", "poker_harmon"),
            PokerProgram.musicTracks.map { it.name.value }.toSet(),
        )
        assertEquals(listOf(PokerAudio.Tension, PokerAudio.Presence, PokerAudio.Backdrop), PokerProgram.controls.map { it.name })
        assertEquals(PokerTension.BETWEEN_HANDS, PokerProgram.controls[0].default)
        assertEquals(1f, PokerProgram.controls[1].default, "full music until an AI thinks")
        assertEquals(1f, PokerProgram.controls[2].default, "full level until you have to act")
        assertEquals(70f, PokerProgram.tempo.bpm, "one engine cycle is one 4/4 bar at 70 BPM")
        assertEquals(12, PokerScore.STEPS_PER_BAR, "a swung triplet grid")
        assertEquals(5, PokerAudio.DealVariants.size)
        assertTrue(PokerScore.Form.size <= 16, "arrangement sections fit the budget")
        assertEquals(54, PokerScore.Form.sumOf { it.bars }, "a 54-bar form")
        assertTrue(PokerScore.Form.count { it.part == null } >= 2, "silent bars")
        assertTrue(PokerScore.Form.count { it.part == PokerScore.Part.VAMP } >= 2, "vamps where the vibraphone lays out")
    }

    @Test
    fun every_score_note_and_tonal_sfx_note_is_in_a_natural_minor() {
        assertEquals(setOf(9, 11, 0, 2, 4, 5, 7), PokerScore.PITCH_CLASSES)
        (PokerScore.allNotes.map { it.midi } + PokerScore.tonalSfxNotes).forEach { midi ->
            assertTrue(midi % 12 in PokerScore.PITCH_CLASSES, "MIDI $midi is outside A minor")
        }
        assertTrue(PokerScore.allNotes.none { it.midi % 12 == 8 }, "no raised leading tone (G sharp): Aeolian, not harmonic minor")
    }

    // ---- SFX ----

    @Test
    fun every_sfx_is_deterministic_finite_and_well_under_the_sfx_limiter() {
        PokerAudio.allSfx.forEach { name ->
            val first = renderSfx(name, seconds = 3.0)
            val second = renderSfx(name, seconds = 3.0)
            assertEquals(first.quantizedPcmHash, second.quantizedPcmHash, name.value)
            assertContentEquals(first.left, second.left, name.value)
            assertTrue(first.left.all(Float::isFinite) && first.right.all(Float::isFinite), "${name.value}: finite")
            assertTrue(first.peak < 0.6f, "${name.value}: peak ${first.peak} leaves headroom under the 0.9 SFX limiter")
            assertTrue(abs(mono(first).average()) < 0.01, "${name.value}: DC offset")
        }
    }

    @Test
    fun each_sfx_meets_its_acoustic_brief() {
        val expectations = PokerAudio.DealVariants.associateWith { Expect(0.08f..0.17f, 0.022..0.045, 3_000.0..4_300.0, 50.0..80.0) } +
            PokerAudio.FoldVariants.associateWith { Expect(0.05f..0.10f, 0.010..0.025, 1_300.0..2_100.0, 220.0..320.0) } +
            PokerAudio.FlipVariants.associateWith { Expect(0.16f..0.30f, 0.020..0.036, 4_300.0..5_600.0, 40.0..70.0) } +
            PokerAudio.Chips.flatten().associateWith { Expect(0.32f..0.50f, 0.050..0.090, 2_200.0..3_100.0, 100.0..320.0) } +
            PokerAudio.Raise.flatten().associateWith { Expect(0.42f..0.60f, 0.065..0.110, 2_200.0..3_200.0, 100.0..320.0) } +
            mapOf(
                PokerAudio.Check to Expect(0.22f..0.38f, 0.055..0.10, 330.0..560.0, 150.0..230.0),
                PokerAudio.InvalidRaise to Expect(0.10f..0.20f, 0.030..0.060, 120.0..230.0, 120.0..200.0),
                PokerAudio.AllIn to Expect(0.26f..0.45f, 0.0..0.006, 2_200.0..3_100.0, 700.0..900.0),
                PokerAudio.PotToAi to Expect(0.11f..0.21f, 0.006..0.018, 2_200.0..3_100.0, 380.0..480.0),
                PokerAudio.PotToYou to Expect(0.16f..0.28f, 0.015..0.035, 1_500.0..2_500.0, 1_500.0..1_800.0),
                PokerAudio.TableWon to Expect(0.20f..0.34f, 0.045..0.090, 330.0..600.0, 2_300.0..2_600.0),
                PokerAudio.Bust to Expect(0.12f..0.24f, 0.06..0.11, 100.0..220.0, 1_900.0..2_150.0),
            )
        assertEquals(PokerAudio.allSfx.toSet(), expectations.keys)
        expectations.forEach { (name, expect) -> expect.check(name.value, mono(renderSfx(name, seconds = 3.0))) }
    }

    @Test
    fun a_deal_is_a_short_light_flick_with_five_different_variants_never_twice_in_a_row() {
        val renders = PokerAudio.DealVariants.map { mono(renderSfx(it)) }
        assertEquals(PokerAudio.DEAL_VARIANTS, PokerAudio.DealVariants.map { renderSfx(it).quantizedPcmHash }.toSet().size)
        renders.forEach { deal ->
            assertTrue(audibleMs(deal, SAMPLE_RATE) < 80.0, "gone before the next card, 60 ms later")
            assertTrue(centroidHz(deal, SAMPLE_RATE) > 3_000.0, "card stock, not a knock")
        }
        val peaks = renders.map(::peak)
        assertTrue(peaks.max() / peaks.min() in 1.03f..1.4f, "small level spread: $peaks")
        val quietestChip = PokerAudio.Chips.flatten().minOf { peak(mono(renderSfx(it))) }
        assertTrue(peaks.max() < quietestChip * 0.5f, "a card is much lighter than a token")
        val deals = List(60) { PokerAudio.dealVariant(it) }
        deals.zipWithNext().forEach { (a, b) -> assertTrue(a != b, "no back-to-back repeat") }
        assertEquals(PokerAudio.DealVariants.toSet(), deals.toSet(), "every deal variant is used")
        listOf(
            List(24) { PokerAudio.foldVariant(it) },
            List(24) { PokerAudio.flipVariant(it) },
            List(24) { PokerAudio.chips(PokerSetup.BIG_BLIND, it) },
            List(24) { PokerAudio.raise(PokerSetup.BIG_BLIND * 40, it) },
        ).forEach { plays ->
            plays.zipWithNext().forEach { (a, b) -> assertTrue(a != b, "no back-to-back repeat: $plays") }
            assertEquals(3, plays.toSet().size, "every variant is used: $plays")
        }
    }

    @Test
    fun tokens_click_more_for_more_chips_and_a_raise_is_firmer() {
        val expected = listOf(3..3, 4..6, 7..8) // the brief: 3 to 5 clicks, more for more chips, capped at 8
        PokerAudio.Chips.forEachIndexed { size, variants ->
            variants.forEach { name ->
                val clicks = clickTimesMs(mono(renderSfx(name)), SAMPLE_RATE)
                assertTrue(clicks.size in expected[size], "${name.value}: ${clicks.size} clicks, $clicks")
                val gaps = clicks.zipWithNext { a, b -> b - a }
                assertTrue(gaps.all { it in 30..60 }, "${name.value}: a quick run of tokens, $gaps")
                assertTrue(gaps.first() >= gaps.last(), "${name.value}: the clicks come faster as the stack settles, $gaps")
            }
        }
        PokerAudio.Raise.forEachIndexed { size, variants ->
            variants.forEachIndexed { index, name ->
                val raise = mono(renderSfx(name))
                val call = mono(renderSfx(PokerAudio.Chips[size][index]))
                assertTrue(clickTimesMs(raise, SAMPLE_RATE).size in expected[size], "${name.value}: the same tokens")
                assertTrue(peak(raise) > peak(call) * 1.1f, "${name.value}: firmer than a call")
                assertTrue(rms(raise, 0, ms(60)) > rms(call, 0, ms(60)) * 1.15, "${name.value}: set down with more weight")
            }
        }
        assertEquals(0, PokerAudio.size(PokerSetup.BIG_BLIND * 3))
        assertEquals(1, PokerAudio.size(PokerSetup.BIG_BLIND * 3 + 1))
        assertEquals(1, PokerAudio.size(PokerSetup.BIG_BLIND * 15))
        assertEquals(2, PokerAudio.size(PokerSetup.BIG_BLIND * 15 + 1))
    }

    @Test
    fun the_felt_sounds_have_their_shape() {
        val check = mono(renderSfx(PokerAudio.Check))
        val taps = clickTimesMs(check, SAMPLE_RATE)
        assertEquals(2, taps.size, "a check is two knuckle taps: $taps")
        assertTrue(taps[1] - taps[0] in 110..160, "two taps: $taps")
        assertTrue(centroidHz(check, SAMPLE_RATE) < 600.0, "on felt: soft and low")
        val invalid = mono(renderSfx(PokerAudio.InvalidRaise))
        val steps = clickTimesMs(invalid, SAMPLE_RATE)
        assertEquals(2, steps.size, "a two-step: $steps")
        assertTrue(steps[1] - steps[0] in 100..160, "a two-step: $steps")
        assertTrue(peak(invalid) < peak(check) * 0.6f, "a refusal is quieter than a check")
        assertTrue(centroidHz(invalid, SAMPLE_RATE) < centroidHz(check, SAMPLE_RATE), "muted and lower than a check")
        assertTrue(lowerLater(invalid, firstMs = steps[0], secondMs = steps[1]), "the second step is lower")
        PokerAudio.FoldVariants.forEach { name ->
            val fold = mono(renderSfx(name))
            assertTrue(rms(fold, ms(40), ms(160)) > rms(fold, 0, ms(15)), "${name.value}: a slide swells in")
            assertTrue(peak(fold) < peak(check) * 0.5f, "${name.value}: a fold is soft")
        }
        val allIn = mono(renderSfx(PokerAudio.AllIn))
        assertTrue(rms(allIn, ms(250), ms(380)) > rms(allIn, 0, ms(120)) * 3.0, "all-in: the slide swells")
        val clatter = clickTimesMs(allIn, SAMPLE_RATE)
        assertTrue(clatter.size >= 6 && clatter.first() >= 200, "all-in: then a clatter of tokens, $clatter")
        val potAi = mono(renderSfx(PokerAudio.PotToAi))
        assertTrue(clickTimesMs(potAi, SAMPLE_RATE).size >= 3, "a pot to an opponent: the tokens gathered")
        assertTrue(peak(potAi) < PokerAudio.Chips.flatten().minOf { peak(mono(renderSfx(it))) }, "quieter than a bet")
    }

    @Test
    fun tonal_sfx_move_in_the_right_direction() {
        val pot = mono(renderSfx(PokerAudio.PotToYou))
        assertTrue(louder(pot, fromMs = 170, sizeMs = 90, pitch = A4, over = A5), "a pot to you starts on A4")
        assertTrue(louder(pot, fromMs = 520, sizeMs = 170, pitch = A5, over = A4), "and rises to the bell on A5")
        assertTrue(louder(pot, fromMs = 380, sizeMs = 90, pitch = E5, over = A4), "through E5")
        val won = mono(renderSfx(PokerAudio.TableWon))
        assertTrue(louder(won, fromMs = 0, sizeMs = 100, pitch = A3, over = A5), "the table won starts on A3")
        assertTrue(louder(won, fromMs = 560, sizeMs = 100, pitch = E5, over = A3), "rolls up through E5")
        assertTrue(louder(won, fromMs = 900, sizeMs = 200, pitch = A5, over = E4), "and ends on the bell on A5")
        assertTrue(audibleMs(won, SAMPLE_RATE) < 2_900.0, "and fades inside its length")
        val bust = mono(renderSfx(PokerAudio.Bust))
        assertTrue(rms(bust, 0, ms(150)) > rms(bust, ms(150), ms(280)), "a bust starts with the thud")
        assertTrue(louder(bust, fromMs = 330, sizeMs = 170, pitch = C4, over = A3), "then the horns on C4")
        assertTrue(louder(bust, fromMs = 900, sizeMs = 170, pitch = A3, over = C4), "fall to A3")
        assertTrue(peak(bust) < peak(won), "a bust is calmer than a win")
    }

    // ---- music ----

    @Test
    fun music_voices_stay_cheap_to_render() {
        val step = 240.0 / PokerScore.BPM / PokerScore.STEPS_PER_BAR
        PokerProgram.instruments.forEach { instrument ->
            val label = instrument.name.value
            assertTrue(instrument.vibrato == null && instrument.frequencyModulation == null, "$label: no per-sample pitch work")
            assertTrue(instrument.oscillators.all { it.detuneCents == 0f }, "$label: no per-sample detune")
            assertTrue(instrument.oscillators.size + instrument.partials.size <= 4, "$label: at most four sines a voice")
        }
        // A voice lives for its whole slot, so every slot is only a little longer than its envelope.
        fun voiceSeconds(name: String): Double {
            val envelope = PokerProgram.instruments.single { it.name.value == name }.envelope!!
            return envelope.attack.seconds + envelope.decay.seconds + envelope.release.seconds
        }
        val parts = PokerScore.Part.entries
        listOf(
            "poker_vibes" to parts.flatMap { it.lead },
            "poker_bass" to parts.flatMap(PokerScore::bassNotes),
            "poker_horns" to parts.flatMap(PokerScore::hornNotes),
            "poker_comp" to parts.flatMap(PokerScore::compNotes),
            "poker_harmon" to parts.flatMap { it.harmon },
        ).forEach { (name, notes) ->
            val voice = voiceSeconds(name)
            assertTrue(notes.isNotEmpty(), name)
            notes.forEach { note ->
                val slot = note.length * step
                assertTrue(slot >= voice - 0.03, "$name: a ${slot}s slot cuts a ${voice}s note")
                assertTrue(slot <= voice * 1.3, "$name: a ${slot}s slot keeps a ${voice}s voice running in silence")
            }
        }
        assertTrue(parts.all { part -> part.chords.all { it.horns.size == 2 && it.comp.size == 2 } }, "two-note shells")
        PokerProgram.soundEffects.forEach { sfx ->
            assertTrue(sfx.partials.size <= 32, "${sfx.name.value}: ${sfx.partials.size} partials")
        }
    }

    @Test
    fun music_is_deterministic_quiet_click_free_and_grows_with_tension() {
        assertEquals(renderMusic(0.5f, seconds = 4.0).quantizedPcmHash, renderMusic(0.5f, seconds = 4.0).quantizedPcmHash)
        val levels = listOf(0f, 0.5f, 1f).map { tension ->
            val music = mono(renderMusic(tension, seconds = 30.0))
            assertTrue(music.all(Float::isFinite), "finite at $tension")
            assertTrue(peak(music) < 0.35f, "music peak ${peak(music)} at $tension")
            assertTrue(maxStep(music) < 0.05f, "no hard-cut note at $tension: ${maxStep(music)}")
            rms(music)
        }
        assertTrue(levels[0] in 0.008..0.04, "audible but quiet at 0: ${levels[0]}")
        assertTrue(levels[0] < levels[1] && levels[1] < levels[2], "layers enter with tension: $levels")
        assertTrue(levels[2] > levels[0] * 1.25, "the layers are heard at the top: $levels")
        // Every move (a check, a call, a bet, a raise, an all-in) sits at least 8 dB over the loudest music.
        val moves = listOf(PokerAudio.Check, PokerAudio.AllIn) + PokerAudio.Chips.flatten() + PokerAudio.Raise.flatten()
        moves.forEach { name ->
            assertTrue(loudest60Ms(mono(renderSfx(name))) > levels[2] * 2.52, "${name.value} sits at least 8 dB over the loudest music")
        }
    }

    @Test
    fun the_music_thins_while_an_ai_thinks_and_drops_3_db_while_you_act() {
        val full = mono(renderMusic(1f, seconds = 30.0))
        val thinking = mono(renderMusic(1f, seconds = 30.0, presence = 0f))
        val calm = mono(renderMusic(0f, seconds = 30.0, presence = 0f))
        assertTrue(maxStep(thinking) < 0.05f, "no hard-cut note while thinking: ${maxStep(thinking)}")
        assertTrue(maxStep(calm) < 0.05f, "no hard-cut note while calm and thinking: ${maxStep(calm)}")
        assertTrue(rms(thinking) < rms(full) * 0.85, "thinner while thinking: ${rms(thinking)} vs ${rms(full)}")
        assertTrue(rms(thinking) > rms(calm) * 0.9, "the bass and the horn chords carry on: ${rms(thinking)}")
        val waiting = rms(mono(renderMusic(0.3f, seconds = 20.0)))
        val acting = rms(mono(renderMusic(0.3f, seconds = 20.0, backdrop = 0f)))
        assertTrue(acting / waiting in 0.66..0.76, "-3 dB while you act: ${acting / waiting}")
    }

    // ---- adapter and tension ----

    @Test
    fun the_adapter_maps_every_semantic_event_and_starts_music_once() {
        val audio = RecordingAudio()
        val adapter = PokerAudioAdapter(audio)
        adapter.start()
        adapter.start()
        adapter.onDealCard(); adapter.onDealCard(); adapter.onCheck()
        adapter.onCall(20); adapter.onBet(200); adapter.onRaise(900); adapter.onAllIn()
        adapter.onFold(); adapter.onFold(); adapter.onCardFlip(); adapter.onCardFlip()
        adapter.onPotWon(toYou = true); adapter.onPotWon(toYou = false)
        adapter.onInvalidRaise(); adapter.onBust(); adapter.onTableWon()
        assertEquals(1, audio.music)
        assertEquals(
            listOf(
                PokerAudio.dealVariant(0), PokerAudio.dealVariant(1), PokerAudio.Check,
                PokerAudio.chips(20, 0), PokerAudio.chips(200, 1), PokerAudio.raise(900, 2), PokerAudio.AllIn,
                PokerAudio.foldVariant(0), PokerAudio.foldVariant(1), PokerAudio.flipVariant(0), PokerAudio.flipVariant(1),
                PokerAudio.PotToYou, PokerAudio.PotToAi, PokerAudio.InvalidRaise, PokerAudio.Bust, PokerAudio.TableWon,
            ),
            audio.sfx,
        )
        assertEquals(listOf("poker_chips_1", "poker_chips_2", "poker_raise_3"), audio.sfx.subList(3, 6).map { it.value.dropLast(2) })
    }

    @Test
    fun controls_are_sent_only_when_they_change_and_again_after_a_rejection() {
        val audio = RecordingAudio()
        val adapter = PokerAudioAdapter(audio)
        adapter.setTension(0.2f)
        adapter.setTension(0.2f)
        adapter.onYouToAct(true)
        adapter.onYouToAct(true)
        adapter.onYouToAct(false)
        audio.reject = true
        adapter.setTension(0.3f)
        audio.reject = false
        adapter.setTension(0.3f)
        adapter.setTension(4f)
        assertEquals(
            listOf(
                PokerAudio.Tension to 0.2f, PokerAudio.Backdrop to 0f, PokerAudio.Backdrop to 1f,
                PokerAudio.Tension to 0.3f, PokerAudio.Tension to 0.3f, PokerAudio.Tension to 1f,
            ),
            audio.controls,
        )
    }

    @Test
    fun thinking_fades_presence_in_small_steps_and_a_rejection_stops_the_fade() = runTest {
        val audio = RecordingAudio()
        val adapter = PokerAudioAdapter(audio)
        adapter.onAiThinking(false)
        assertTrue(audio.controls.isEmpty(), "already full")
        adapter.onAiThinking(true)
        val down = audio.controls.filter { it.first == PokerAudio.Presence }.map { it.second }
        assertEquals(8, down.size)
        assertEquals(0f, down.last())
        assertTrue(down.zipWithNext().all { (a, b) -> b < a && a - b <= 0.13f }, "small steps: $down")
        adapter.onAiThinking(true)
        assertEquals(8, audio.controls.size) // already there
        audio.reject = true
        adapter.onAiThinking(false)
        assertEquals(9, audio.controls.size) // the first step was rejected: the fade stops
        audio.reject = false
        adapter.onAiThinking(false)
        assertEquals(1f, audio.controls.last().second)
    }

    @Test
    fun rejected_commands_are_dropped_without_retry() {
        val audio = RecordingAudio()
        audio.reject = true
        val adapter = PokerAudioAdapter(audio)
        adapter.start()
        adapter.onDealCard()
        assertEquals(listOf(PokerAudio.dealVariant(0)), audio.sfx)
    }

    // ---- helpers ----

    /** The loudest 60 ms RMS window, in 10 ms hops. */
    private fun loudest60Ms(samples: FloatArray): Double =
        (0 until samples.size - ms(60) step ms(10)).maxOf { rms(samples, it, it + ms(60)) }

    /** Whether [pitch] outweighs [over] in [sizeMs] from [fromMs]. */
    private fun louder(samples: FloatArray, fromMs: Int, sizeMs: Int, pitch: Double, over: Double): Boolean =
        magnitudeAt(samples, SAMPLE_RATE, pitch, ms(fromMs), ms(sizeMs)) > magnitudeAt(samples, SAMPLE_RATE, over, ms(fromMs), ms(sizeMs))

    /** Whether the spectral centroid of the 1 024 samples from [secondMs] is lower than from [firstMs]. */
    private fun lowerLater(samples: FloatArray, firstMs: Int, secondMs: Int): Boolean =
        centroidHz(samples, SAMPLE_RATE, ms(secondMs - 2), 1_024) < centroidHz(samples, SAMPLE_RATE, ms(firstMs - 2), 1_024)

    private fun ms(value: Int) = SAMPLE_RATE * value / 1_000

    private companion object {
        const val A3 = 220.0
        const val C4 = 261.63
        const val E4 = 329.63
        const val A4 = 440.0
        const val E5 = 659.26
        const val A5 = 880.0
    }

    /** Peak, RMS of the first 60 ms, spectral centroid of the first 85 ms and audible length. */
    private class Expect(
        val peak: ClosedFloatingPointRange<Float>,
        val attackRms: ClosedFloatingPointRange<Double>,
        val centroid: ClosedFloatingPointRange<Double>,
        val lengthMs: ClosedFloatingPointRange<Double>,
    ) {
        fun check(label: String, samples: FloatArray) {
            val peak = PokerAudioAnalysis.peak(samples)
            val attack = rms(samples, 0, SAMPLE_RATE * 60 / 1_000)
            val centroid = centroidHz(samples, SAMPLE_RATE)
            val length = audibleMs(samples, SAMPLE_RATE)
            assertTrue(peak in this.peak, "$label: peak $peak")
            assertTrue(attack in attackRms, "$label: attack RMS $attack")
            assertTrue(centroid in this.centroid, "$label: centroid $centroid Hz")
            assertTrue(length in lengthMs, "$label: length $length ms")
        }
    }

    private class RecordingAudio : MiniAppAudio {
        var music = 0
        var reject = false
        val sfx = mutableListOf<SfxName>()
        val controls = mutableListOf<Pair<AudioControlName, Float>>()
        private val result: AudioCommandResult
            get() = if (reject) AudioCommandResult.Rejected(AudioCommandRejection.PLAYBACK_SUPPRESSED) else AudioCommandResult.Accepted
        override fun playMusic(program: AudioProgram): AudioCommandResult { music++; return result }
        override fun stopMusic(fadeOut: AudioDuration): AudioCommandResult = result
        override fun playSfx(program: AudioProgram, name: SfxName): AudioCommandResult { sfx += name; return result }
        override fun setControl(name: AudioControlName, value: Float): AudioCommandResult {
            controls += name to value
            return result
        }
    }
}
