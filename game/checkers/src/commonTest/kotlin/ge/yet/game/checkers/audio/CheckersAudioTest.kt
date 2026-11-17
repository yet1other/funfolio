package ge.yet.game.checkers.audio

import ge.yet.game.checkers.audio.CheckersAudioAnalysis.SAMPLE_RATE
import ge.yet.game.checkers.audio.CheckersAudioAnalysis.audibleMs
import ge.yet.game.checkers.audio.CheckersAudioAnalysis.centroidHz
import ge.yet.game.checkers.audio.CheckersAudioAnalysis.magnitudeAt
import ge.yet.game.checkers.audio.CheckersAudioAnalysis.maxStep
import ge.yet.game.checkers.audio.CheckersAudioAnalysis.mono
import ge.yet.game.checkers.audio.CheckersAudioAnalysis.peak
import ge.yet.game.checkers.audio.CheckersAudioAnalysis.renderMusic
import ge.yet.game.checkers.audio.CheckersAudioAnalysis.renderSfx
import ge.yet.game.checkers.audio.CheckersAudioAnalysis.rms
import ge.yet.game.checkers.domain.model.CheckersPosition
import ge.yet.game.checkers.domain.model.CheckersRecord
import ge.yet.game.checkers.domain.model.CheckersSetup
import ge.yet.game.checkers.domain.rules.CheckersRules
import ge.yet.game.miniapp.audio.AudioCommandRejection
import ge.yet.game.miniapp.audio.AudioCommandResult
import ge.yet.game.miniapp.audio.AudioControlName
import ge.yet.game.miniapp.audio.AudioDuration
import ge.yet.game.miniapp.audio.AudioProgram
import ge.yet.game.miniapp.audio.MiniAppAudio
import ge.yet.game.miniapp.audio.SfxName
import ge.yet.game.miniapp.audio.testing.ExperimentalMiniAppAudioTestingApi
import kotlin.math.abs
import kotlin.math.pow
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalMiniAppAudioTestingApi::class)
class CheckersAudioTest {
    @Test
    fun program_declares_the_typed_sfx_four_music_layers_and_one_intensity_control() {
        assertEquals(CheckersAudio.allSfx.map { it.value }.toSet(), CheckersProgram.soundEffects.map { it.name.value }.toSet())
        assertEquals(
            setOf("checkers_marimba", "checkers_bass", "checkers_comp", "checkers_tick"),
            CheckersProgram.musicTracks.map { it.name.value }.toSet(),
        )
        assertEquals(listOf(CheckersAudio.Intensity), CheckersProgram.controls.map { it.name })
        assertEquals(CheckersTension.OPENING, CheckersProgram.controls.single().default)
        assertEquals(CheckersScore.BPM, CheckersProgram.tempo.bpm)
    }

    @Test
    fun every_score_note_is_in_g_mixolydian() {
        val gMixolydian = setOf(7, 9, 11, 0, 2, 4, 5)
        CheckersScore.allMidi.forEach { midi -> assertTrue(midi % 12 in gMixolydian, "MIDI $midi is outside G Mixolydian") }
    }

    @Test
    fun landing_notes_rise_two_semitones_per_landing_and_the_first_four_are_in_key() {
        val ratio = 2.0.pow(2.0 / 12.0)
        for (n in 2..CheckersAudio.LANDING_NOTES) assertEquals(landingHz(n - 1) * ratio, landingHz(n), 0.001)
        assertEquals(CheckersAudio.Landings.last(), CheckersAudio.landing(99))
        val fGab = listOf(349.23, 392.0, 440.0, 493.88)
        fGab.forEachIndexed { index, hz -> assertEquals(hz, landingHz(index + 1), 0.05) }
        val centroids = CheckersAudio.Landings.map { centroidHz(mono(renderSfx(it)), SAMPLE_RATE) }
        centroids.zipWithNext().forEach { (low, high) -> assertTrue(high > low, "landings rise: $centroids") }
    }

    @Test
    fun every_sfx_is_deterministic_finite_and_below_the_bus_ceiling() {
        CheckersAudio.allSfx.forEach { name ->
            val first = renderSfx(name)
            val second = renderSfx(name)
            assertEquals(first.quantizedPcmHash, second.quantizedPcmHash, name.value)
            assertContentEquals(first.left, second.left, name.value)
            assertTrue(first.left.all(Float::isFinite) && first.right.all(Float::isFinite), "${name.value}: finite")
            assertTrue(first.peak < 0.6f, "${name.value}: peak ${first.peak} leaves headroom under the SFX limiter")
            assertTrue(abs(mono(first).average()) < 0.01, "${name.value}: DC offset")
        }
    }

    @Test
    fun each_sfx_meets_its_acoustic_brief() {
        val expectations = CheckersAudio.StepVariants.associateWith { Expect(0.20f..0.40f, 0.05..0.14, 600.0..1_200.0, 55.0..110.0) } +
            CheckersAudio.Landings.associateWith { Expect(0.12f..0.25f, 0.06..0.13, 300.0..1_600.0, 350.0..500.0) } +
            mapOf(
                CheckersAudio.Select to Expect(0.02f..0.07f, 0.004..0.02, 400.0..1_000.0, 12.0..50.0),
                CheckersAudio.Hop to Expect(0.13f..0.27f, 0.04..0.09, 650.0..1_300.0, 45.0..95.0),
                CheckersAudio.Blocked to Expect(0.05f..0.13f, 0.02..0.06, 80.0..220.0, 30.0..80.0),
                CheckersAudio.King to Expect(0.18f..0.35f, 0.06..0.14, 400.0..900.0, 420.0..700.0),
                CheckersAudio.Win to Expect(0.17f..0.35f, 0.03..0.10, 380.0..900.0, 900.0..1_350.0),
                CheckersAudio.Loss to Expect(0.16f..0.33f, 0.03..0.10, 450.0..1_000.0, 950.0..1_400.0),
                CheckersAudio.Draw to Expect(0.12f..0.25f, 0.025..0.08, 150.0..330.0, 1_050.0..1_500.0),
                CheckersAudio.Stamp to Expect(0.13f..0.27f, 0.06..0.14, 600.0..1_800.0, 70.0..140.0),
            )
        assertEquals(CheckersAudio.allSfx.toSet(), expectations.keys)
        expectations.forEach { (name, expect) -> expect.check(name.value, mono(renderSfx(name))) }
    }

    @Test
    fun a_disc_is_brighter_than_its_blocked_knock_and_a_hop_is_lighter_than_a_step() {
        val step = mono(renderSfx(CheckersAudio.Step))
        val hop = mono(renderSfx(CheckersAudio.Hop))
        val blocked = mono(renderSfx(CheckersAudio.Blocked))
        assertTrue(peak(hop) < peak(step), "a hop is lighter")
        assertTrue(centroidHz(hop, SAMPLE_RATE) > centroidHz(step, SAMPLE_RATE), "and higher")
        assertTrue(peak(blocked) < peak(step) * 0.5f, "blocked is well under a step")
        assertTrue(centroidHz(blocked, SAMPLE_RATE) < centroidHz(step, SAMPLE_RATE) / 3, "and dull")
    }

    @Test
    fun step_variants_differ_slightly_and_never_repeat_back_to_back() {
        val renders = CheckersAudio.StepVariants.map { mono(renderSfx(it)) }
        assertEquals(CheckersAudio.STEP_VARIANTS, CheckersAudio.StepVariants.map { renderSfx(it).quantizedPcmHash }.toSet().size)
        val centroids = renders.map { centroidHz(it, SAMPLE_RATE) }
        val peaks = renders.map { peak(it) }
        assertTrue(centroids.max() / centroids.min() < 1.12, "same disc, small pitch spread: $centroids")
        assertTrue(peaks.max() / peaks.min() in 1.03f..1.3f, "small level spread: $peaks")
        val plays = List(40) { CheckersAudio.stepVariant(it) }
        plays.zipWithNext().forEach { (a, b) -> assertTrue(a != b, "no back-to-back repeat") }
        assertEquals(CheckersAudio.StepVariants.toSet(), plays.toSet(), "every variant is used")
    }

    @Test
    fun cadences_move_in_the_right_direction() {
        val king = mono(renderSfx(CheckersAudio.King))
        assertTrue(louder(king, early = true, G4, over = D5), "crowning starts on G4")
        assertTrue(louder(king, early = false, D5, over = G4, lateMs = 300), "and rises to D5")
        val win = mono(renderSfx(CheckersAudio.Win))
        assertTrue(louder(win, early = true, G4, over = G5), "a win starts on G4")
        assertTrue(louder(win, early = false, G5, over = G4), "and arrives on G5")
        val loss = mono(renderSfx(CheckersAudio.Loss))
        assertTrue(louder(loss, early = true, D5, over = G4), "a loss starts on D5")
        assertTrue(louder(loss, early = false, G4, over = D5), "and settles on G4")
    }

    @Test
    fun music_is_deterministic_quiet_click_free_and_grows_with_intensity() {
        assertEquals(renderMusic(0.5f, seconds = 4.0).quantizedPcmHash, renderMusic(0.5f, seconds = 4.0).quantizedPcmHash)
        val levels = listOf(0f, 0.5f, 1f).map { intensity ->
            val music = mono(renderMusic(intensity, seconds = 30.0))
            assertTrue(music.all(Float::isFinite), "finite at $intensity")
            assertTrue(peak(music) < 0.35f, "music peak ${peak(music)} at $intensity")
            assertTrue(maxStep(music) < 0.05f, "no hard-cut note at $intensity: ${maxStep(music)}")
            rms(music)
        }
        assertTrue(levels[0] in 0.01..0.04, "audible but quiet at 0: ${levels[0]}")
        assertTrue(levels[0] < levels[1] && levels[1] < levels[2], "layers enter with intensity: $levels")
        val step = mono(renderSfx(CheckersAudio.Step))
        assertTrue(rms(step, 0, ms(60)) > levels[2] * 2.5, "a step sits at least 8 dB over the loudest music")
    }

    @Test
    fun tension_is_calm_on_a_full_board_and_rises_with_a_capture_and_few_discs() {
        val opening = CheckersTension.of(position(CheckersRules.START_FEN))
        val capture = CheckersTension.of(position("w:c3,g3:d4,b8"))
        val quiet = CheckersTension.of(position("w:a1,c1:h8,f8"))
        assertEquals(CheckersTension.OPENING, opening)
        assertTrue(quiet >= 0.6f, "few discs: $quiet")
        assertTrue(capture > quiet, "a waiting capture adds to it: $capture")
        assertTrue(capture <= 1f)
    }

    @Test
    fun the_adapter_maps_events_to_ordered_sfx_and_starts_music_once() {
        val audio = RecordingAudio()
        val adapter = CheckersAudioAdapter(audio)
        adapter.start()
        adapter.start()
        adapter.onSelect()
        adapter.onStep()
        adapter.onLanding(1)
        adapter.onLanding(2)
        adapter.onHop()
        adapter.onBlocked()
        adapter.onKing()
        adapter.onStep()
        adapter.onWin()
        adapter.onLoss()
        adapter.onDraw()
        adapter.onNewBest()
        assertEquals(1, audio.musicCalls)
        val (s1, s2) = List(2) { CheckersAudio.stepVariant(it).value }
        assertEquals(
            listOf("select", s1, "landing_1", "landing_2", "hop", "blocked", "king", s2, "win", "loss", "draw", "stamp"),
            audio.sfx,
        )
    }

    @Test
    fun tension_reaches_the_engine_only_when_it_changes_and_a_rejection_is_retried_on_the_next_change() {
        val audio = RecordingAudio()
        val adapter = CheckersAudioAdapter(audio)
        adapter.setTension(0.1f)
        adapter.setTension(0.1f)
        adapter.setTension(0.4f)
        assertEquals(listOf(0.1f, 0.4f), audio.controls)

        val muted = RecordingAudio(AudioCommandResult.Rejected(AudioCommandRejection.PLAYBACK_SUPPRESSED, emptyList()))
        val quiet = CheckersAudioAdapter(muted)
        quiet.setTension(0.3f)
        quiet.setTension(0.3f)
        assertEquals(listOf(0.3f, 0.3f), muted.controls, "not remembered while rejected")
    }

    @Test
    fun rejected_commands_are_dropped_without_retry() {
        val audio = RecordingAudio(AudioCommandResult.Rejected(AudioCommandRejection.entries.first(), emptyList()))
        val adapter = CheckersAudioAdapter(audio)
        adapter.start()
        adapter.onStep()
        assertEquals(listOf(CheckersAudio.stepVariant(0).value), audio.sfx)
    }

    private fun position(fen: String): CheckersPosition =
        CheckersPosition.of(CheckersRecord(gameId = 1, setup = CheckersSetup(), startFen = fen), CheckersRules.fromFen(fen))

    /** Whether [pitch] outweighs [over] in the first 80 ms ([early]) or from [lateMs] on. */
    private fun louder(samples: FloatArray, early: Boolean, pitch: Double, over: Double, lateMs: Int = 650): Boolean {
        val from = if (early) 0 else ms(lateMs)
        val size = if (early) ms(80) else ms(170)
        return magnitudeAt(samples, SAMPLE_RATE, pitch, from, size) > magnitudeAt(samples, SAMPLE_RATE, over, from, size)
    }

    private fun ms(value: Int) = SAMPLE_RATE * value / 1_000

    /** Peak, RMS of the first 60 ms, spectral centroid of the first 85 ms and audible length. */
    private class Expect(
        val peak: ClosedFloatingPointRange<Float>,
        val attackRms: ClosedFloatingPointRange<Double>,
        val centroid: ClosedFloatingPointRange<Double>,
        val lengthMs: ClosedFloatingPointRange<Double>,
    ) {
        fun check(label: String, samples: FloatArray) {
            val peak = peak(samples)
            val attack = rms(samples, 0, SAMPLE_RATE * 60 / 1_000)
            val centroid = centroidHz(samples, SAMPLE_RATE)
            val length = audibleMs(samples, SAMPLE_RATE)
            assertTrue(peak in this.peak, "$label: peak $peak")
            assertTrue(attack in attackRms, "$label: attack RMS $attack")
            assertTrue(centroid in this.centroid, "$label: centroid $centroid Hz")
            assertTrue(length in lengthMs, "$label: length $length ms")
        }
    }

    private class RecordingAudio(private val result: AudioCommandResult = AudioCommandResult.Accepted) : MiniAppAudio {
        var musicCalls = 0
        val sfx = mutableListOf<String>()
        val controls = mutableListOf<Float>()
        override fun playMusic(program: AudioProgram): AudioCommandResult { musicCalls++; return result }
        override fun stopMusic(fadeOut: AudioDuration): AudioCommandResult = result
        override fun playSfx(program: AudioProgram, name: SfxName): AudioCommandResult { sfx += name.value; return result }
        override fun setControl(name: AudioControlName, value: Float): AudioCommandResult { controls += value; return result }
    }

    private companion object {
        const val G4 = 392.0
        const val D5 = 587.33
        const val G5 = 783.99
    }
}
