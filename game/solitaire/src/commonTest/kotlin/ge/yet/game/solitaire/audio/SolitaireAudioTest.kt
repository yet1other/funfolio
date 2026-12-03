package ge.yet.game.solitaire.audio

import ge.yet.game.miniapp.audio.AudioCommandRejection
import ge.yet.game.miniapp.audio.AudioCommandResult
import ge.yet.game.miniapp.audio.AudioControlName
import ge.yet.game.miniapp.audio.AudioDuration
import ge.yet.game.miniapp.audio.AudioProgram
import ge.yet.game.miniapp.audio.MiniAppAudio
import ge.yet.game.miniapp.audio.SfxName
import ge.yet.game.miniapp.audio.testing.AudioTestControlValue
import ge.yet.game.miniapp.audio.testing.AudioTestRenderRequest
import ge.yet.game.miniapp.audio.testing.AudioTestSfxTrigger
import ge.yet.game.miniapp.audio.testing.ExperimentalMiniAppAudioTestingApi
import ge.yet.game.solitaire.audio.SolitaireAudioAnalysis.SAMPLE_RATE
import ge.yet.game.solitaire.audio.SolitaireAudioAnalysis.audibleMs
import ge.yet.game.solitaire.audio.SolitaireAudioAnalysis.centroidHz
import ge.yet.game.solitaire.audio.SolitaireAudioAnalysis.clickTimesMs
import ge.yet.game.solitaire.audio.SolitaireAudioAnalysis.magnitudeAt
import ge.yet.game.solitaire.audio.SolitaireAudioAnalysis.maxStep
import ge.yet.game.solitaire.audio.SolitaireAudioAnalysis.mono
import ge.yet.game.solitaire.audio.SolitaireAudioAnalysis.peak
import ge.yet.game.solitaire.audio.SolitaireAudioAnalysis.render
import ge.yet.game.solitaire.audio.SolitaireAudioAnalysis.renderMusic
import ge.yet.game.solitaire.audio.SolitaireAudioAnalysis.renderSfx
import ge.yet.game.solitaire.audio.SolitaireAudioAnalysis.rms
import ge.yet.game.solitaire.domain.model.DrawMode
import ge.yet.game.solitaire.engine.SolitaireRules
import ge.yet.game.solitaire.nearlyWon
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.math.abs
import kotlin.math.ln
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalMiniAppAudioTestingApi::class)
class SolitaireAudioTest {
    // ---- declaration ----

    @Test
    fun program_declares_the_typed_sfx_the_music_layers_and_one_tension_control() {
        assertEquals(SolitaireAudio.allSfx.map { it.value }.toSet(), SolitaireProgram.soundEffects.map { it.name.value }.toSet())
        assertEquals(SolitaireAudio.allSfx.size, SolitaireAudio.allSfx.toSet().size)
        assertEquals(
            setOf(
                "solitaire_bell", "solitaire_bass", "solitaire_counter", "solitaire_pad", "solitaire_glint",
            ),
            SolitaireProgram.musicTracks.map { it.name.value }.toSet(),
        )
        assertEquals(listOf(SolitaireAudio.Tension), SolitaireProgram.controls.map { it.name }, "tension only: there is no AI")
        assertEquals(0f, SolitaireProgram.controls.single().default, "calm at the deal")
        assertTrue(SolitaireScore.BPM in 58f..62f)
        assertEquals(SolitaireScore.BPM, SolitaireProgram.tempo.bpm, "one engine cycle is one 4/4 bar")
        assertEquals(4, SolitaireAudio.StockTurnVariants.size)
        assertEquals(4, SolitaireAudio.MoveVariants.size)
        assertEquals(13, SolitaireAudio.FinishSteps.size, "steps 0 to 12")
        assertTrue(SolitaireScore.Form.size <= 16, "arrangement sections fit the budget")
        assertEquals(44, SolitaireScore.Form.sumOf { it.bars }, "a 44-bar form")
        assertEquals(8, SolitaireScore.Form.filter { it.muted }.sumOf { it.bars }, "eight silent bars")
    }

    @Test
    fun the_music_has_no_noise_and_its_silent_bars_are_silent() {
        assertTrue(SolitaireProgram.instruments.all { it.noises.isEmpty() }, "no hiss under the music")
        // Bar 5 (16 to 20 s) is the form's first silent bar; its last second is past the bell's tail.
        val music = mono(renderMusic(1f, seconds = 20.0))
        val silent = rms(music, ms(19_000), ms(19_900))
        assertTrue(silent < 1e-3, "silence, not noise: $silent")
    }

    @Test
    fun every_score_note_and_tonal_sfx_note_is_in_e_flat_major() {
        assertEquals(setOf(3, 5, 7, 8, 10, 0, 2), SolitaireScore.PITCH_CLASSES)
        (SolitaireScore.allNotes.map { it.midi } + SolitaireScore.tonalSfxNotes).forEach { midi ->
            assertTrue(midi % 12 in SolitaireScore.PITCH_CLASSES, "MIDI $midi is outside E♭ major")
        }
        // The finish rises chromatically on purpose (+1 semitone a step), from E♭5 to E♭6.
        assertEquals(3, SolitaireScore.FINISH_ROOT % 12)
        assertEquals(3, (SolitaireScore.FINISH_ROOT + SolitaireAudio.FINISH_STEP_CAP) % 12)
    }

    @Test
    fun the_lead_is_sparse_one_note_every_two_or_three_beats() {
        SolitaireScore.Part.entries.forEach { part ->
            val steps = part.lead.map { it.step }
            steps.zipWithNext().forEach { (a, b) -> assertTrue(b - a in 2..3, "${part.name}: $steps") }
        }
    }

    // ---- SFX ----

    @Test
    fun every_sfx_is_deterministic_finite_and_well_under_the_sfx_limiter() {
        SolitaireAudio.allSfx.forEach { name ->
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
        val expectations = SolitaireAudio.StockTurnVariants.associateWith { Expect(0.14f..0.30f, 0.030..0.055, 3_600.0..5_000.0, 25.0..45.0) } +
            SolitaireAudio.MoveVariants.associateWith { Expect(0.20f..0.34f, 0.045..0.075, 2_100.0..2_900.0, 95.0..125.0) } +
            SolitaireAudio.FinishSteps.associateWith { Expect(0.10f..0.18f, 0.028..0.050, 3_000.0..4_200.0, 45.0..65.0) } +
            mapOf(
                SolitaireAudio.NewDeal to Expect(0.11f..0.20f, 0.030..0.050, 2_800.0..3_900.0, 350.0..420.0),
                SolitaireAudio.DealFlicks to Expect(0.15f..0.35f, 0.030..0.070, 2_800.0..4_200.0, 480.0..580.0),
                SolitaireAudio.Foundation to Expect(0.13f..0.22f, 0.038..0.062, 3_400.0..4_800.0, 45.0..65.0),
                SolitaireAudio.Reveal to Expect(0.10f..0.18f, 0.013..0.025, 1_700.0..2_500.0, 170.0..215.0),
                SolitaireAudio.Recycle to Expect(0.12f..0.24f, 0.013..0.030, 2_200.0..3_300.0, 280.0..350.0),
                SolitaireAudio.Refused to Expect(0.13f..0.22f, 0.038..0.065, 180.0..300.0, 140.0..190.0),
                SolitaireAudio.SuitComplete to Expect(0.20f..0.34f, 0.075..0.12, 600.0..950.0, 600.0..700.0),
                SolitaireAudio.Win to Expect(0.23f..0.38f, 0.045..0.075, 280.0..460.0, 2_250.0..2_500.0),
            )
        assertEquals(SolitaireAudio.allSfx.toSet(), expectations.keys)
        expectations.forEach { (name, expect) -> expect.check(name.value, mono(renderSfx(name, seconds = 3.0))) }
    }

    @Test
    fun a_stock_turn_is_a_dry_flick_with_four_variants_that_never_repeat_back_to_back() {
        val renders = SolitaireAudio.StockTurnVariants.map { renderSfx(it) }
        assertEquals(4, renders.map { it.quantizedPcmHash }.toSet().size, "four different flicks")
        renders.map(::mono).forEach { flick ->
            assertTrue(audibleMs(flick, SAMPLE_RATE) < 50.0, "dry and short")
            assertTrue(centroidHz(flick, SAMPLE_RATE) > 3_000.0, "paper, not a thud")
            assertEquals(1, clickTimesMs(flick, SAMPLE_RATE).size, "one flick")
        }
        val peaks = renders.map { it.peak }
        assertTrue(peaks.max() / peaks.min() < 1.5f, "the same card: $peaks")
        val turns = List(48) { SolitaireAudio.stockTurnVariant(it) }
        turns.zipWithNext().forEach { (a, b) -> assertTrue(a != b, "no back-to-back repeat") }
        assertEquals(SolitaireAudio.StockTurnVariants.toSet(), turns.toSet(), "every variant is used")
    }

    @Test
    fun a_move_slides_for_about_90_ms_then_taps_and_sits_8_db_over_the_loudest_music() {
        val loudestMusic = rms(mono(renderMusic(1f, seconds = 30.0)))
        val hashes = SolitaireAudio.MoveVariants.map { name ->
            val pcm = renderSfx(name)
            val move = mono(pcm)
            assertTrue(rms(move, ms(20), ms(60)) > 0.03, "${name.value}: the slide is heard first")
            val clicks = clickTimesMs(move, SAMPLE_RATE)
            assertTrue(clicks.last() in 68..90, "${name.value}: the tap as the slide ends, $clicks")
            assertTrue(rms(move, 0, ms(60)) > loudestMusic * 2.52, "${name.value} sits at least 8 dB over the loudest music")
            pcm.quantizedPcmHash
        }
        assertEquals(4, hashes.toSet().size, "four different slides")
        val moves = List(48) { SolitaireAudio.moveVariant(it) }
        moves.zipWithNext().forEach { (a, b) -> assertTrue(a != b, "no back-to-back repeat") }
        assertEquals(SolitaireAudio.MoveVariants.toSet(), moves.toSet())
    }

    @Test
    fun a_new_deal_is_a_riffle_then_seven_light_flicks_80_ms_apart() {
        val riffle = mono(renderSfx(SolitaireAudio.NewDeal))
        assertTrue(audibleMs(riffle, SAMPLE_RATE) in 350.0..420.0, "about 400 ms")
        assertTrue(clickTimesMs(riffle, SAMPLE_RATE, floor = 0.2f).size >= 5, "a flutter of bursts, not one swell")
        val flicks = mono(renderSfx(SolitaireAudio.DealFlicks))
        val times = clickTimesMs(flicks, SAMPLE_RATE, floor = 0.25f)
        assertEquals(7, times.size, "seven flicks: $times")
        times.zipWithNext().forEach { (a, b) -> assertTrue(b - a in 74..86, "80 ms apart: $times") }
        val loudestMove = SolitaireAudio.MoveVariants.maxOf { peak(mono(renderSfx(it))) }
        assertTrue(peak(flicks) < loudestMove * 1.3f, "light flicks")
    }

    @Test
    fun the_paper_sounds_have_their_shape() {
        val foundation = mono(renderSfx(SolitaireAudio.Foundation))
        assertEquals(1, clickTimesMs(foundation, SAMPLE_RATE).size, "one crisp tap")
        assertTrue(centroidHz(foundation, SAMPLE_RATE) > 3_000.0, "crisp")
        assertTrue(
            magnitudeAt(foundation, SAMPLE_RATE, E_FLAT_4, 0, ms(40)) > magnitudeAt(foundation, SAMPLE_RATE, 200.0, 0, ms(40)),
            "an E♭4 body",
        )
        val reveal = mono(renderSfx(SolitaireAudio.Reveal))
        val move = mono(renderSfx(SolitaireAudio.moveVariant(0)))
        assertTrue(peak(reveal) < peak(move) * 0.7f, "a soft turn")
        assertTrue(rms(reveal, ms(30), ms(100)) > rms(reveal, 0, ms(10)), "it swells in")
        val recycle = mono(renderSfx(SolitaireAudio.Recycle))
        assertTrue(rms(recycle, ms(60), ms(140)) > rms(recycle, 0, ms(20)) * 2, "the swish swells in")
        val landing = clickTimesMs(recycle, SAMPLE_RATE, floor = 0.5f)
        assertTrue(landing.any { it in 230..285 }, "and the pile lands: $landing")
        val refused = mono(renderSfx(SolitaireAudio.Refused))
        val steps = clickTimesMs(refused, SAMPLE_RATE)
        assertEquals(2, steps.size, "a two-step: $steps")
        assertTrue(steps[1] - steps[0] in 110..160, "a two-step: $steps")
        assertTrue(centroidHz(refused, SAMPLE_RATE) < 400.0, "muted and low")
        assertTrue(peak(refused) < peak(move) * 0.8f, "a refusal is quieter than a move")
    }

    @Test
    fun the_suit_chime_rises_and_the_win_rolls_up_to_the_bell() {
        val chime = mono(renderSfx(SolitaireAudio.SuitComplete))
        assertTrue(louder(chime, fromMs = 0, sizeMs = 100, pitch = B_FLAT_4, over = E_FLAT_5), "the chime starts on B♭4")
        assertTrue(louder(chime, fromMs = 220, sizeMs = 170, pitch = E_FLAT_5, over = B_FLAT_4), "and rises to E♭5")
        val win = mono(renderSfx(SolitaireAudio.Win))
        assertTrue(louder(win, fromMs = 0, sizeMs = 80, pitch = E_FLAT_3, over = E_FLAT_5), "the win starts on E♭3")
        assertTrue(
            magnitudeAt(win, SAMPLE_RATE, E_FLAT_6, ms(420), ms(200)) > magnitudeAt(win, SAMPLE_RATE, E_FLAT_6, 0, ms(200)) * 2.5,
            "the bell on top arrives",
        )
        assertTrue(rms(win, ms(1_400), ms(1_800)) > rms(win, 0, ms(300)) * 0.15, "the chord holds")
        assertTrue(audibleMs(win, SAMPLE_RATE) < 2_600.0, "and fades inside its length")
    }

    @Test
    fun the_finish_steps_rise_a_semitone_each_and_cap_at_twelve() {
        val pitches = SolitaireAudio.FinishSteps.map { name -> dominantHz(mono(renderSfx(name)), from = 560.0, to = 1_320.0) }
        pitches.zipWithNext().forEach { (a, b) ->
            val semitones = 12 * ln(b / a) / ln(2.0)
            assertTrue(semitones in 0.7..1.3, "one semitone a step: $pitches")
        }
        assertTrue(abs(pitches.first() - SolitaireScore.hz(75)) < 15, "from E♭5: ${pitches.first()}")
        assertTrue(abs(pitches.last() - SolitaireScore.hz(87)) < 25, "to E♭6: ${pitches.last()}")
        assertEquals(SolitaireAudio.FinishSteps.last(), SolitaireAudio.finishStep(12))
        assertEquals(SolitaireAudio.FinishSteps.last(), SolitaireAudio.finishStep(51), "capped at 12")
        assertEquals(SolitaireAudio.FinishSteps.first(), SolitaireAudio.finishStep(0))
        SolitaireAudio.FinishSteps.forEach { assertTrue(audibleMs(mono(renderSfx(it)), SAMPLE_RATE) < 75.0, "${it.value}: shorter than a step") }
    }

    @Test
    fun the_automatic_finish_plays_52_flicks_and_four_chimes_over_the_music_without_clipping() {
        val step = SAMPLE_RATE * 80 / 1_000
        val triggers = buildList {
            repeat(52) { index ->
                add(AudioTestSfxTrigger(SolitaireAudio.finishStep(index), step * (index + 1)))
                if (index % 13 == 12) add(AudioTestSfxTrigger(SolitaireAudio.SuitComplete, step * (index + 1)))
            }
            add(AudioTestSfxTrigger(SolitaireAudio.Win, step * 53))
        }
        val pcm = render(
            AudioTestRenderRequest(
                sampleRate = SAMPLE_RATE,
                frameCount = step * 53 + SAMPLE_RATE * 3,
                controls = listOf(AudioTestControlValue(SolitaireAudio.Tension, 1f)),
                sfxTriggers = triggers,
            ),
        )
        assertTrue(pcm.left.all(Float::isFinite) && pcm.right.all(Float::isFinite))
        assertTrue(pcm.peak < 0.8f, "no clipping and well under the SFX limiter: ${pcm.peak}")
    }

    // ---- music ----

    @Test
    fun music_voices_stay_cheap_to_render() {
        val ownVoices = listOf("solitaire_bell", "solitaire_bell_low", "solitaire_felt_bass", "solitaire_pad", "solitaire_glint")
        val instruments = SolitaireProgram.instruments.associateBy { it.name.value }
        ownVoices.forEach { name ->
            val instrument = instruments.getValue(name)
            assertTrue(instrument.vibrato == null && instrument.frequencyModulation == null, "$name: no per-sample pitch work")
            assertTrue(instrument.oscillators.all { it.detuneCents == 0f }, "$name: no per-sample detune")
            assertTrue(instrument.oscillators.size + instrument.partials.size <= 4, "$name: at most four sines a voice")
        }
        // A voice lives for its whole slot, so every slot is only a little longer than its envelope.
        fun voiceSeconds(name: String): Double {
            val envelope = instruments.getValue(name).envelope!!
            return envelope.attack.seconds + envelope.decay.seconds + envelope.release.seconds
        }
        val step = 240.0 / SolitaireScore.BPM / SolitaireScore.STEPS_PER_BAR
        val parts = SolitaireScore.Part.entries
        listOf(
            "solitaire_bell" to parts.flatMap { it.lead },
            "solitaire_bell_low" to parts.flatMap { it.counter },
            "solitaire_felt_bass" to parts.flatMap(SolitaireScore::bassNotes),
            "solitaire_pad" to parts.flatMap(SolitaireScore::padNotes),
            "solitaire_glint" to parts.flatMap(SolitaireScore::glintNotes),
        ).forEach { (name, notes) ->
            val voice = voiceSeconds(name)
            assertTrue(notes.isNotEmpty(), name)
            notes.forEach { note ->
                val slot = note.length * step
                assertTrue(slot >= voice - 0.03, "$name: a ${slot}s slot cuts a ${voice}s note")
                assertTrue(slot <= voice * 1.6, "$name: a ${slot}s slot keeps a ${voice}s voice running in silence")
            }
        }
        SolitaireProgram.soundEffects.forEach { sfx ->
            assertTrue(sfx.partials.size <= 26, "${sfx.name.value}: ${sfx.partials.size} partials")
        }
    }

    @Test
    fun music_is_deterministic_quiet_click_free_and_grows_with_tension() {
        assertEquals(renderMusic(0.5f, seconds = 4.0).quantizedPcmHash, renderMusic(0.5f, seconds = 4.0).quantizedPcmHash)
        val levels = listOf(0f, 0.5f, 1f).map { tension ->
            val music = mono(renderMusic(tension, seconds = 30.0))
            assertTrue(music.all(Float::isFinite), "finite at $tension")
            assertTrue(peak(music) < 0.25f, "music peak ${peak(music)} at $tension")
            assertTrue(maxStep(music) < 0.04f, "no hard-cut note at $tension: ${maxStep(music)}")
            rms(music)
        }
        assertTrue(levels[0] in 0.006..0.03, "audible but quiet at 0: ${levels[0]}")
        assertTrue(levels[0] < levels[1] && levels[1] < levels[2], "layers enter with tension: $levels")
        assertTrue(levels[2] > levels[0] * 1.25, "the layers are heard at the top: $levels")
    }

    @Test
    fun the_tension_layers_bring_in_their_own_notes() {
        // The second bell line's first note (B♭4, beat 2 of the first phrase) is only there with tension.
        val calm = mono(renderMusic(0f, seconds = 4.0))
        val tense = mono(renderMusic(1f, seconds = 4.0))
        val from = ms(1_100)
        val size = ms(500)
        assertTrue(
            magnitudeAt(tense, SAMPLE_RATE, B_FLAT_4, from, size) > magnitudeAt(calm, SAMPLE_RATE, B_FLAT_4, from, size) * 3,
            "the second line enters with tension",
        )
    }

    // ---- adapter and tension ----

    @Test
    fun the_adapter_maps_every_semantic_event_and_starts_music_once() = runTest {
        val audio = RecordingAudio()
        val adapter = SolitaireAudioAdapter(audio, this)
        adapter.start()
        adapter.start()
        adapter.onNewDeal()
        runCurrent()
        assertEquals(listOf(SolitaireAudio.NewDeal), audio.sfx, "the riffle first")
        advanceTimeBy(SolitaireAudioAdapter.DEAL_FLICKS_DELAY_MILLIS + 1)
        assertEquals(listOf(SolitaireAudio.NewDeal, SolitaireAudio.DealFlicks), audio.sfx, "then the flicks")
        audio.sfx.clear()
        adapter.onStockTurn(); adapter.onMove(); adapter.onStockTurn(); adapter.onMove()
        adapter.onFoundation(); adapter.onReveal(); adapter.onRecycle(); adapter.onRefused(); adapter.onSuitComplete()
        adapter.onFinishStep(0); adapter.onFinishStep(5); adapter.onFinishStep(40)
        adapter.onWin()
        assertEquals(1, audio.music)
        assertEquals(
            listOf(
                SolitaireAudio.stockTurnVariant(0), SolitaireAudio.moveVariant(0),
                SolitaireAudio.stockTurnVariant(1), SolitaireAudio.moveVariant(1),
                SolitaireAudio.Foundation, SolitaireAudio.Reveal, SolitaireAudio.Recycle, SolitaireAudio.Refused,
                SolitaireAudio.SuitComplete,
                SolitaireAudio.FinishSteps[0], SolitaireAudio.FinishSteps[5], SolitaireAudio.FinishSteps[12],
                SolitaireAudio.Win,
            ),
            audio.sfx,
        )
    }

    @Test
    fun a_second_deal_replaces_the_pending_flicks() = runTest {
        val audio = RecordingAudio()
        val adapter = SolitaireAudioAdapter(audio, this)
        adapter.onNewDeal()
        advanceTimeBy(200)
        adapter.onNewDeal()
        advanceUntilIdle()
        assertEquals(listOf(SolitaireAudio.NewDeal, SolitaireAudio.NewDeal, SolitaireAudio.DealFlicks), audio.sfx)
    }

    @Test
    fun a_small_tension_change_is_sent_at_once_and_only_when_it_changes() = runTest {
        val audio = RecordingAudio()
        val adapter = SolitaireAudioAdapter(audio, this)
        adapter.setTension(0.3f)
        adapter.setTension(0.3f)
        adapter.setTension(0.35f)
        adapter.setTension(0.3f)
        adapter.setTension(-2f)
        advanceUntilIdle()
        assertEquals(listOf(0.3f, 0.35f, 0.3f), audio.values.take(3))
        assertEquals(0f, audio.values.last(), "clamped to 0")
        assertTrue(audio.controls.all { it.first == SolitaireAudio.Tension })
    }

    @Test
    fun a_large_tension_change_fades_in_small_steps() = runTest {
        val audio = RecordingAudio()
        val adapter = SolitaireAudioAdapter(audio, this)
        adapter.setTension(0.6f)
        adapter.setTension(1f) // the automatic finish
        advanceUntilIdle()
        val up = audio.values.drop(1)
        assertEquals(8, up.size, "0.6 to 1 in 0.05 steps: $up")
        assertEquals(1f, up.last())
        (listOf(0.6f) + up).zipWithNext().forEach { (a, b) -> assertTrue(b > a && b - a <= 0.0501f, "small steps up: $up") }
        audio.controls.clear()
        adapter.setTension(0f) // a new deal
        advanceTimeBy(SolitaireAudioAdapter.STEP_MILLIS * 3 + 1)
        assertEquals(4, audio.values.size, "the fade runs in time, not at once")
        advanceUntilIdle()
        assertEquals(20, audio.values.size)
        assertEquals(0f, audio.values.last())
        (listOf(1f) + audio.values).zipWithNext().forEach { (a, b) -> assertTrue(b < a && a - b <= 0.0501f, "small steps down") }
    }

    @Test
    fun a_new_target_replaces_a_running_fade_and_a_rejection_stops_it() = runTest {
        val audio = RecordingAudio()
        val adapter = SolitaireAudioAdapter(audio, this)
        adapter.setTension(0f)
        adapter.setTension(1f)
        advanceTimeBy(SolitaireAudioAdapter.STEP_MILLIS * 2 + 1) // 0.05, 0.10, 0.15 sent
        adapter.setTension(0.1f) // a move back from a foundation: one small step
        advanceUntilIdle()
        assertEquals(0.1f, audio.values.last(), 1e-6f)
        val sent = audio.values.size
        audio.reject = true
        adapter.setTension(0.8f)
        advanceUntilIdle()
        assertEquals(sent + 1, audio.values.size, "the first rejected step stops the fade")
        audio.reject = false
        adapter.setTension(0.8f)
        advanceUntilIdle()
        assertEquals(0.8f, audio.values.last(), 1e-6f, "the same level is sent again after a rejection")
    }

    @Test
    fun rejected_commands_are_dropped_without_retry() = runTest {
        val audio = RecordingAudio()
        audio.reject = true
        val adapter = SolitaireAudioAdapter(audio, this)
        adapter.start()
        adapter.onMove()
        adapter.onFinishStep(3)
        assertEquals(listOf(SolitaireAudio.moveVariant(0), SolitaireAudio.FinishSteps[3]), audio.sfx)
    }

    @Test
    fun tension_is_the_share_on_the_foundations_in_steps_of_five_percent() {
        assertEquals(0f, SolitaireTension.of(SolitaireRules.newGame(1, DrawMode.DRAW_1)))
        // 43 of 52 cards home: 0.827 → 0.85.
        val near = nearlyWon()
        assertEquals(0.85f, SolitaireTension.of(near), 1e-6f)
        assertEquals(1f, SolitaireTension.of(near, finishing = true))
    }

    // ---- helpers ----

    /** The strongest frequency between [from] and [to] Hz in the first 40 ms. */
    private fun dominantHz(samples: FloatArray, from: Double, to: Double): Double {
        var best = from
        var bestMagnitude = -1.0
        var hz = from
        while (hz <= to) {
            val magnitude = magnitudeAt(samples, SAMPLE_RATE, hz, from = 0, size = ms(40))
            if (magnitude > bestMagnitude) {
                best = hz
                bestMagnitude = magnitude
            }
            hz += 2.0
        }
        return best
    }

    /** Whether [pitch] outweighs [over] in [sizeMs] from [fromMs]. */
    private fun louder(samples: FloatArray, fromMs: Int, sizeMs: Int, pitch: Double, over: Double): Boolean =
        magnitudeAt(samples, SAMPLE_RATE, pitch, ms(fromMs), ms(sizeMs)) > magnitudeAt(samples, SAMPLE_RATE, over, ms(fromMs), ms(sizeMs))

    private fun ms(value: Int) = SAMPLE_RATE * value / 1_000

    private companion object {
        const val E_FLAT_3 = 155.56
        const val E_FLAT_4 = 311.13
        const val B_FLAT_4 = 466.16
        const val E_FLAT_5 = 622.25
        const val E_FLAT_6 = 1_244.51
    }

    /** Peak, RMS of the first 60 ms, spectral centroid of the first 85 ms and audible length. */
    private class Expect(
        val peak: ClosedFloatingPointRange<Float>,
        val attackRms: ClosedFloatingPointRange<Double>,
        val centroid: ClosedFloatingPointRange<Double>,
        val lengthMs: ClosedFloatingPointRange<Double>,
    ) {
        fun check(label: String, samples: FloatArray) {
            val peak = SolitaireAudioAnalysis.peak(samples)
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
        val values: List<Float> get() = controls.map { it.second }
        private val result: AudioCommandResult
            get() = if (reject) AudioCommandResult.Rejected(AudioCommandRejection.PLAYBACK_SUPPRESSED) else AudioCommandResult.Accepted
        override fun playMusic(program: AudioProgram): AudioCommandResult {
            music++
            return result
        }
        override fun stopMusic(fadeOut: AudioDuration): AudioCommandResult = result
        override fun playSfx(program: AudioProgram, name: SfxName): AudioCommandResult {
            sfx += name
            return result
        }
        override fun setControl(name: AudioControlName, value: Float): AudioCommandResult {
            controls += name to value
            return result
        }
    }
}
