package ge.yet.game.dominoes.audio

import ge.yet.game.dominoes.audio.DominoesAudioAnalysis.SAMPLE_RATE
import ge.yet.game.dominoes.audio.DominoesAudioAnalysis.audibleMs
import ge.yet.game.dominoes.audio.DominoesAudioAnalysis.centroidHz
import ge.yet.game.dominoes.audio.DominoesAudioAnalysis.clickTimesMs
import ge.yet.game.dominoes.audio.DominoesAudioAnalysis.magnitudeAt
import ge.yet.game.dominoes.audio.DominoesAudioAnalysis.maxStep
import ge.yet.game.dominoes.audio.DominoesAudioAnalysis.mono
import ge.yet.game.dominoes.audio.DominoesAudioAnalysis.peak
import ge.yet.game.dominoes.audio.DominoesAudioAnalysis.renderMusic
import ge.yet.game.dominoes.audio.DominoesAudioAnalysis.renderSfx
import ge.yet.game.dominoes.audio.DominoesAudioAnalysis.rms
import ge.yet.game.dominoes.domain.model.DominoesMove
import ge.yet.game.dominoes.domain.model.LineEnd.LEFT
import ge.yet.game.dominoes.domain.model.LineEnd.RIGHT
import ge.yet.game.dominoes.engine.DominoesRules
import ge.yet.game.dominoes.lineOf
import ge.yet.game.dominoes.savedRecord
import ge.yet.game.dominoes.t
import ge.yet.game.dominoes.testRound
import ge.yet.game.miniapp.audio.AudioCommandRejection
import ge.yet.game.miniapp.audio.AudioCommandResult
import ge.yet.game.miniapp.audio.AudioControlName
import ge.yet.game.miniapp.audio.AudioDuration
import ge.yet.game.miniapp.audio.AudioProgram
import ge.yet.game.miniapp.audio.MiniAppAudio
import ge.yet.game.miniapp.audio.SfxName
import ge.yet.game.miniapp.audio.testing.ExperimentalMiniAppAudioTestingApi
import kotlinx.coroutines.test.runTest
import kotlin.math.abs
import kotlin.math.round
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalMiniAppAudioTestingApi::class)
class DominoesAudioTest {
    // ---- declaration ----

    @Test
    fun program_declares_the_typed_sfx_five_music_layers_and_the_tension_and_presence_controls() {
        assertEquals(DominoesAudio.allSfx.map { it.value }.toSet(), DominoesProgram.soundEffects.map { it.name.value }.toSet())
        assertEquals(DominoesAudio.allSfx.size, DominoesAudio.allSfx.toSet().size)
        assertEquals(
            setOf("dominoes_tine", "dominoes_bass", "dominoes_chords", "dominoes_brush", "dominoes_reed"),
            DominoesProgram.musicTracks.map { it.name.value }.toSet(),
        )
        assertEquals(listOf(DominoesAudio.Tension, DominoesAudio.Presence), DominoesProgram.controls.map { it.name })
        assertEquals(DominoesTension.DEAL, DominoesProgram.controls[0].default)
        assertEquals(1f, DominoesProgram.controls[1].default, "full music until an AI thinks")
        assertTrue(DominoesScore.BPM in 68f..76f)
        assertEquals(3, DominoesScore.BEATS_PER_BAR, "a gentle 3/4")
        assertEquals(DominoesScore.CYCLE_TEMPO, DominoesProgram.tempo.bpm)
        assertEquals(DominoesScore.BPM * 4f / 3f, DominoesProgram.tempo.bpm, "one engine cycle (four beats) is one 3/4 bar")
        assertEquals(5, DominoesAudio.PlayVariants.size)
        assertEquals(3, DominoesAudio.DrawVariants.size)
        assertTrue(DominoesScore.Form.size <= 16, "arrangement sections fit the budget")
        assertEquals(55, DominoesScore.Form.sumOf { it.bars }, "a 55-bar form")
    }

    @Test
    fun every_score_note_and_tonal_sfx_note_is_in_f_major() {
        assertEquals(setOf(5, 7, 9, 10, 0, 2, 4), DominoesScore.PITCH_CLASSES)
        (DominoesScore.allNotes.map { it.midi } + DominoesScore.tonalSfxNotes).forEach { midi ->
            assertTrue(midi % 12 in DominoesScore.PITCH_CLASSES, "MIDI $midi is outside F major")
        }
    }

    // ---- SFX ----

    @Test
    fun every_sfx_is_deterministic_finite_and_well_under_the_sfx_limiter() {
        DominoesAudio.allSfx.forEach { name ->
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
        val expectations = DominoesAudio.PlayVariants.associateWith { Expect(0.28f..0.44f, 0.065..0.10, 2_400.0..3_500.0, 60.0..95.0) } +
            DominoesAudio.DrawVariants.associateWith { Expect(0.15f..0.26f, 0.010..0.025, 1_900.0..2_900.0, 180.0..240.0) } +
            mapOf(
                DominoesAudio.Select to Expect(0.03f..0.08f, 0.005..0.015, 3_200.0..5_200.0, 15.0..45.0),
                DominoesAudio.Pass to Expect(0.11f..0.20f, 0.05..0.10, 120.0..260.0, 70.0..120.0),
                DominoesAudio.Illegal to Expect(0.12f..0.22f, 0.03..0.065, 200.0..340.0, 120.0..190.0),
                DominoesAudio.Domino to Expect(0.32f..0.50f, 0.05..0.09, 1_200.0..1_900.0, 190.0..260.0),
                DominoesAudio.Block to Expect(0.20f..0.36f, 0.05..0.09, 1_100.0..1_800.0, 600.0..720.0),
                DominoesAudio.PointsToYou to Expect(0.20f..0.34f, 0.055..0.095, 450.0..700.0, 820.0..1_000.0),
                DominoesAudio.PointsToAi to Expect(0.11f..0.20f, 0.035..0.065, 250.0..420.0, 580.0..750.0),
                DominoesAudio.MatchWin to Expect(0.27f..0.45f, 0.055..0.095, 370.0..580.0, 2_250.0..2_600.0),
                DominoesAudio.MatchLoss to Expect(0.15f..0.25f, 0.038..0.065, 480.0..760.0, 1_200.0..1_450.0),
                DominoesAudio.NewBest to Expect(0.14f..0.25f, 0.07..0.12, 750.0..1_300.0, 90.0..140.0),
            )
        assertEquals(DominoesAudio.allSfx.toSet(), expectations.keys)
        expectations.forEach { (name, expect) -> expect.check(name.value, mono(renderSfx(name, seconds = 3.0))) }
    }

    @Test
    fun a_play_is_a_bright_short_clack_with_five_slightly_different_variants() {
        val renders = DominoesAudio.PlayVariants.map { mono(renderSfx(it)) }
        assertEquals(DominoesAudio.PLAY_VARIANTS, DominoesAudio.PlayVariants.map { renderSfx(it).quantizedPcmHash }.toSet().size)
        renders.forEach { play ->
            assertTrue(centroidHz(play, SAMPLE_RATE) > 2_000.0, "ceramic, not a wooden thock")
            assertTrue(audibleMs(play, SAMPLE_RATE) < 100.0, "short and dry")
            assertTrue(bodyHz(play) in 290.0..380.0, "a small body around 330 Hz: ${bodyHz(play)}")
        }
        val pitches = renders.map(::bodyHz)
        val peaks = renders.map(::peak)
        assertTrue(pitches.max() / pitches.min() < 1.15, "same tile, small pitch spread: $pitches")
        assertTrue(peaks.max() / peaks.min() in 1.03f..1.3f, "small level spread: $peaks")
        val plays = List(45) { DominoesAudio.playVariant(it) }
        plays.zipWithNext().forEach { (a, b) -> assertTrue(a != b, "no back-to-back repeat") }
        assertEquals(DominoesAudio.PlayVariants.toSet(), plays.toSet(), "every play variant is used")
    }

    @Test
    fun a_draw_slides_then_clicks_once_and_each_variant_differs() {
        val hashes = DominoesAudio.DrawVariants.map { name ->
            val pcm = renderSfx(name)
            val draw = mono(pcm)
            assertTrue(rms(draw, ms(30), ms(110)) > 0.006, "${name.value}: the slide is heard first")
            val clicks = clickTimesMs(draw, SAMPLE_RATE)
            assertEquals(1, clicks.size, "${name.value}: one soft click, $clicks")
            assertTrue(clicks.single() in 125..165, "${name.value}: the click as the slide ends, $clicks")
            pcm.quantizedPcmHash
        }
        assertEquals(DominoesAudio.DRAW_VARIANTS, hashes.toSet().size, "three different draws")
        val draws = List(24) { DominoesAudio.drawVariant(it) }
        draws.zipWithNext().forEach { (a, b) -> assertTrue(a != b, "no back-to-back repeat") }
        assertEquals(DominoesAudio.DrawVariants.toSet(), draws.toSet())
    }

    @Test
    fun the_runs_of_clacks_have_their_shape() {
        val play = mono(renderSfx(DominoesAudio.playVariant(0)))
        val domino = mono(renderSfx(DominoesAudio.Domino))
        val dominoClicks = clickTimesMs(domino, SAMPLE_RATE)
        assertEquals(3, dominoClicks.size, "a domino is three quick clacks: $dominoClicks")
        dominoClicks.zipWithNext().forEach { (a, b) -> assertTrue(b - a in 55..95, "quick: $dominoClicks") }
        val block = mono(renderSfx(DominoesAudio.Block))
        val blockClicks = clickTimesMs(block, SAMPLE_RATE)
        assertTrue(blockClicks.size in 3..8 && blockClicks.last() - blockClicks.first() > 300, "a spread of clacks: $blockClicks")
        assertTrue(peak(block) < peak(domino), "the block is softer than a domino")
        val illegal = mono(renderSfx(DominoesAudio.Illegal))
        val steps = clickTimesMs(illegal, SAMPLE_RATE)
        assertEquals(2, steps.size, "a two-step: $steps")
        assertTrue(steps[1] - steps[0] in 100..160, "a two-step: $steps")
        val quietestPlay = DominoesAudio.PlayVariants.minOf { peak(mono(renderSfx(it))) }
        assertTrue(peak(illegal) < quietestPlay * 0.6f, "a refusal is quieter than a play")
        assertTrue(centroidHz(illegal, SAMPLE_RATE) < 400.0, "muted and low")
        val pass = mono(renderSfx(DominoesAudio.Pass))
        assertTrue(centroidHz(pass, SAMPLE_RATE) < 400.0 && clickTimesMs(pass, SAMPLE_RATE).size == 1, "one low knock")
        val select = mono(renderSfx(DominoesAudio.Select))
        assertTrue(peak(select) < peak(play) * 0.2f, "lifting a tile is a light click")
    }

    @Test
    fun arpeggios_move_in_the_right_direction_and_an_opponent_s_points_are_calmer() {
        val you = mono(renderSfx(DominoesAudio.PointsToYou))
        assertTrue(louder(you, fromMs = 0, sizeMs = 80, pitch = F4, over = F5), "the points start on F4")
        assertTrue(louder(you, fromMs = 400, sizeMs = 170, pitch = F5, over = F4), "and rise to F5")
        val ai = mono(renderSfx(DominoesAudio.PointsToAi))
        assertTrue(louder(ai, fromMs = 0, sizeMs = 80, pitch = A3, over = F4), "an opponent's points start on A3")
        assertTrue(louder(ai, fromMs = 300, sizeMs = 150, pitch = F4, over = A3), "and rise to F4")
        assertTrue(peak(ai) < peak(you) * 0.75f, "calmer")
        assertTrue(audibleMs(ai, SAMPLE_RATE) < audibleMs(you, SAMPLE_RATE) * 0.8, "and shorter")
        val win = mono(renderSfx(DominoesAudio.MatchWin))
        assertTrue(louder(win, fromMs = 0, sizeMs = 80, pitch = C4, over = F5), "the match win starts on C4")
        assertTrue(louder(win, fromMs = 480, sizeMs = 170, pitch = F5, over = C4), "and rises to F5")
        assertTrue(rms(win, ms(1_400), ms(1_800)) > rms(win, 0, ms(300)) * 0.15, "then the chord holds")
        assertTrue(louder(win, fromMs = 1_400, sizeMs = 170, pitch = F3, over = F5), "a warm chord on F3")
        assertTrue(audibleMs(win, SAMPLE_RATE) < 2_600.0, "and fades inside its length")
        val loss = mono(renderSfx(DominoesAudio.MatchLoss))
        assertTrue(louder(loss, fromMs = 0, sizeMs = 80, pitch = C5, over = F4), "the loss starts on C5")
        assertTrue(louder(loss, fromMs = 700, sizeMs = 170, pitch = F4, over = C5), "and falls to F4")
    }

    // ---- music ----

    @Test
    fun music_voices_stay_cheap_to_render() {
        val step = 240.0 / DominoesScore.CYCLE_TEMPO / DominoesScore.STEPS_PER_BAR
        DominoesProgram.instruments.forEach { instrument ->
            val label = instrument.name.value
            assertTrue(instrument.vibrato == null && instrument.frequencyModulation == null, "$label: no per-sample pitch work")
            assertTrue(instrument.oscillators.all { it.detuneCents == 0f }, "$label: no per-sample detune")
            assertTrue(instrument.oscillators.size + instrument.partials.size <= 4, "$label: at most four sines a voice")
        }
        // A voice lives for its whole slot, so every slot is only a little longer than its envelope.
        fun voiceSeconds(name: String): Double {
            val envelope = DominoesProgram.instruments.single { it.name.value == name }.envelope!!
            return envelope.attack.seconds + envelope.decay.seconds + envelope.release.seconds
        }
        val parts = DominoesScore.Part.entries
        listOf(
            "dominoes_tine" to parts.flatMap { it.lead },
            "dominoes_tine_soft" to parts.flatMap(DominoesScore::chordNotes),
            "dominoes_bass" to parts.flatMap(DominoesScore::bassNotes),
            "dominoes_brush" to DominoesScore.Brush,
            "dominoes_reed" to parts.flatMap { it.reed },
        ).forEach { (name, notes) ->
            val voice = voiceSeconds(name)
            assertTrue(notes.isNotEmpty(), name)
            notes.forEach { note ->
                val slot = note.length * step
                assertTrue(slot >= voice - 0.03, "$name: a ${slot}s slot cuts a ${voice}s note")
                assertTrue(slot <= voice * 1.6, "$name: a ${slot}s slot keeps a ${voice}s voice running in silence")
            }
        }
        DominoesProgram.soundEffects.forEach { sfx ->
            assertTrue(sfx.partials.size <= 26, "${sfx.name.value}: ${sfx.partials.size} partials")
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
        DominoesAudio.PlayVariants.forEach { name ->
            val play = mono(renderSfx(name))
            assertTrue(rms(play, 0, ms(60)) > levels[2] * 2.52, "${name.value} sits at least 8 dB over the loudest music")
        }
    }

    @Test
    fun the_music_thins_while_an_ai_thinks_and_stays_click_free() {
        val full = mono(renderMusic(1f, seconds = 30.0))
        val thinking = mono(renderMusic(1f, seconds = 30.0, presence = 0f))
        val calm = mono(renderMusic(0f, seconds = 30.0, presence = 0f))
        assertTrue(maxStep(thinking) < 0.05f, "no hard-cut note while thinking: ${maxStep(thinking)}")
        assertTrue(maxStep(calm) < 0.05f, "no hard-cut note while calm and thinking: ${maxStep(calm)}")
        assertTrue(rms(thinking) < rms(full) * 0.8, "thinner while thinking: ${rms(thinking)} vs ${rms(full)}")
        assertTrue(rms(thinking) > rms(calm) * 0.9, "the bass and the soft tine carry on: ${rms(thinking)}")
    }

    // ---- adapter and tension ----

    @Test
    fun the_adapter_maps_every_semantic_event_and_starts_music_once() {
        val audio = RecordingAudio()
        val adapter = DominoesAudioAdapter(audio)
        adapter.start()
        adapter.start()
        adapter.onSelect(); adapter.onPlay(); adapter.onDraw(); adapter.onPlay(); adapter.onDraw()
        adapter.onPass(); adapter.onIllegal(); adapter.onDomino()
        adapter.onRoundPoints(toPlayer = true); adapter.onRoundPoints(toPlayer = false); adapter.onBlock()
        adapter.onMatchWin(); adapter.onMatchLoss(); adapter.onNewBest()
        assertEquals(1, audio.music)
        assertEquals(
            listOf(
                DominoesAudio.Select, DominoesAudio.playVariant(0), DominoesAudio.drawVariant(0),
                DominoesAudio.playVariant(1), DominoesAudio.drawVariant(1),
                DominoesAudio.Pass, DominoesAudio.Illegal, DominoesAudio.Domino,
                DominoesAudio.PointsToYou, DominoesAudio.PointsToAi, DominoesAudio.Block,
                DominoesAudio.MatchWin, DominoesAudio.MatchLoss, DominoesAudio.NewBest,
            ),
            audio.sfx,
        )
    }

    @Test
    fun only_a_changed_tension_is_sent_and_a_rejected_one_is_sent_again() {
        val audio = RecordingAudio()
        val adapter = DominoesAudioAdapter(audio)
        adapter.setTension(0.3f)
        adapter.setTension(0.3f)
        audio.reject = true
        adapter.setTension(0.4f)
        audio.reject = false
        adapter.setTension(0.4f)
        adapter.setTension(1.4f)
        assertEquals(listOf(0.3f, 0.4f, 0.4f, 1f), audio.controls.map { it.second })
        assertTrue(audio.controls.all { it.first == DominoesAudio.Tension })
    }

    @Test
    fun thinking_fades_presence_in_small_steps_and_a_rejection_stops_the_fade() = runTest {
        val audio = RecordingAudio()
        val adapter = DominoesAudioAdapter(audio)
        adapter.onAiThinking(false)
        assertTrue(audio.controls.isEmpty(), "already full")
        adapter.onAiThinking(true)
        val down = audio.controls.filter { it.first == DominoesAudio.Presence }.map { it.second }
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
        val adapter = DominoesAudioAdapter(audio)
        adapter.start()
        adapter.onPlay()
        assertEquals(listOf(DominoesAudio.playVariant(0)), audio.sfx)
    }

    @Test
    fun tension_is_low_at_the_deal_and_rises_with_small_hands_an_empty_boneyard_and_a_near_win() {
        val deal = DominoesTension.of(DominoesRules.newMatch(4, 3))
        assertEquals(DominoesTension.DEAL, deal)
        val bigHands = testRound(hands = listOf(List(5) { t(0, it) }, List(5) { t(1, it + 1) }), line = lineOf(t(6, 6) to RIGHT))
        val calm = DominoesTension.of(savedRecord(bigHands).match)
        assertEquals(DominoesTension.DEAL, calm)
        val oneTile = DominoesTension.of(savedRecord(bigHands.copy(hands = listOf(listOf(t(0, 1)), bigHands.hands[1]))).match)
        assertTrue(oneTile > calm)
        val emptyBoneyard = DominoesTension.of(savedRecord(bigHands.copy(boneyard = emptyList())).match)
        assertTrue(emptyBoneyard > calm)
        val near = DominoesTension.of(savedRecord(bigHands, scores = listOf(95, 10)).match)
        val far = DominoesTension.of(savedRecord(bigHands, scores = listOf(40, 10)).match)
        assertTrue(near > far)
        assertEquals(calm, far)
        for (value in listOf(deal, calm, oneTile, emptyBoneyard, near, far)) {
            assertEquals(0f, value * 20f - round(value * 20f), 1e-4f, "quantized to 0.05: $value")
            assertTrue(value in 0f..1f)
        }
    }

    @Test
    fun a_finished_round_is_calm() {
        val last = testRound(hands = listOf(listOf(t(3, 1)), listOf(t(6, 6))), line = lineOf(t(6, 3) to RIGHT))
        val won = DominoesRules.apply(savedRecord(last).match, DominoesMove.Play(t(3, 1), LEFT))
        assertEquals(DominoesTension.FINISHED, DominoesTension.of(won))
    }

    // ---- helpers ----

    /** The strongest frequency between 250 and 420 Hz in the first 40 ms: the body of the tile. */
    private fun bodyHz(samples: FloatArray): Double =
        (250..420 step 2).maxBy { magnitudeAt(samples, SAMPLE_RATE, it.toDouble(), from = 0, size = ms(40)) }.toDouble()

    /** Whether [pitch] outweighs [over] in [sizeMs] from [fromMs]. */
    private fun louder(samples: FloatArray, fromMs: Int, sizeMs: Int, pitch: Double, over: Double): Boolean =
        magnitudeAt(samples, SAMPLE_RATE, pitch, ms(fromMs), ms(sizeMs)) > magnitudeAt(samples, SAMPLE_RATE, over, ms(fromMs), ms(sizeMs))

    private fun ms(value: Int) = SAMPLE_RATE * value / 1_000

    private companion object {
        const val F3 = 174.61
        const val A3 = 220.0
        const val C4 = 261.63
        const val F4 = 349.23
        const val C5 = 523.25
        const val F5 = 698.46
    }

    /** Peak, RMS of the first 60 ms, spectral centroid of the first 85 ms and audible length. */
    private class Expect(
        val peak: ClosedFloatingPointRange<Float>,
        val attackRms: ClosedFloatingPointRange<Double>,
        val centroid: ClosedFloatingPointRange<Double>,
        val lengthMs: ClosedFloatingPointRange<Double>,
    ) {
        fun check(label: String, samples: FloatArray) {
            val peak = DominoesAudioAnalysis.peak(samples)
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
