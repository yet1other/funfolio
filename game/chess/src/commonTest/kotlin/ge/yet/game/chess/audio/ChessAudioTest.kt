package ge.yet.game.chess.audio

import ge.yet.game.chess.audio.ChessAudioAnalysis.SAMPLE_RATE
import ge.yet.game.chess.audio.ChessAudioAnalysis.audibleMs
import ge.yet.game.chess.audio.ChessAudioAnalysis.centroidHz
import ge.yet.game.chess.audio.ChessAudioAnalysis.maxStep
import ge.yet.game.chess.audio.ChessAudioAnalysis.mono
import ge.yet.game.chess.audio.ChessAudioAnalysis.renderMusic
import ge.yet.game.chess.audio.ChessAudioAnalysis.renderSfx
import ge.yet.game.chess.audio.ChessAudioAnalysis.rms
import ge.yet.game.chess.domain.model.ChessPosition
import ge.yet.game.chess.domain.model.ChessRecord
import ge.yet.game.chess.domain.model.ChessSetup
import ge.yet.game.chess.domain.rules.ChessRules
import ge.yet.game.miniapp.audio.AudioCommandRejection
import ge.yet.game.miniapp.audio.AudioCommandResult
import ge.yet.game.miniapp.audio.AudioControlName
import ge.yet.game.miniapp.audio.AudioDuration
import ge.yet.game.miniapp.audio.AudioProgram
import ge.yet.game.miniapp.audio.MiniAppAudio
import ge.yet.game.miniapp.audio.SfxName
import ge.yet.game.miniapp.audio.testing.ExperimentalMiniAppAudioTestingApi
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalMiniAppAudioTestingApi::class)
class ChessAudioTest {
    @Test
    fun program_declares_the_typed_sfx_four_music_layers_and_one_intensity_control() {
        assertEquals(ChessAudio.allSfx.map { it.value }.toSet(), ChessProgram.soundEffects.map { it.name.value }.toSet())
        assertEquals(
            setOf("chess_piano", "chess_pad", "chess_pulse", "chess_glint"),
            ChessProgram.musicTracks.map { it.name.value }.toSet(),
        )
        assertEquals(listOf(ChessAudio.Intensity), ChessProgram.controls.map { it.name })
        assertEquals(ChessTension.OPENING, ChessProgram.controls.single().default)
        assertEquals(ChessScore.BPM, ChessProgram.tempo.bpm)
    }

    @Test
    fun every_score_note_is_in_d_dorian() {
        val dDorian = setOf(2, 4, 5, 7, 9, 11, 0)
        ChessScore.allNotes.forEach { note -> assertTrue(note.midi % 12 in dDorian, "MIDI ${note.midi} is outside D Dorian") }
    }

    @Test
    fun every_sfx_is_deterministic_finite_and_below_the_bus_ceiling() {
        ChessAudio.allSfx.forEach { name ->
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
        val expectations = ChessAudio.MoveVariants.associateWith { Expect(0.22f..0.42f, 0.07..0.18, 180.0..420.0, 70.0..140.0) } +
            mapOf(
                ChessAudio.Select to Expect(0.02f..0.08f, 0.005..0.025, 220.0..600.0, 15.0..60.0),
                ChessAudio.CaptureSlap to Expect(0.10f..0.24f, 0.03..0.09, 250.0..560.0, 45.0..110.0),
                ChessAudio.CastleRook to Expect(0.18f..0.34f, 0.06..0.14, 150.0..340.0, 80.0..150.0),
                ChessAudio.Check to Expect(0.12f..0.27f, 0.06..0.14, 180.0..380.0, 850.0..1_300.0),
                ChessAudio.Blocked to Expect(0.05f..0.13f, 0.02..0.07, 70.0..200.0, 35.0..95.0),
                ChessAudio.Promote to Expect(0.16f..0.33f, 0.06..0.14, 250.0..600.0, 450.0..750.0),
                ChessAudio.MateSweep to Expect(0.18f..0.38f, 0.03..0.11, 300.0..700.0, 950.0..1_450.0),
                ChessAudio.MateBell to Expect(0.10f..0.24f, 0.05..0.13, 130.0..280.0, 1_400.0..2_000.0),
                ChessAudio.Draw to Expect(0.10f..0.24f, 0.02..0.08, 100.0..280.0, 1_050.0..1_600.0),
                ChessAudio.Stamp to Expect(0.13f..0.29f, 0.06..0.15, 500.0..1_700.0, 75.0..150.0),
            )
        assertEquals(ChessAudio.allSfx.toSet(), expectations.keys)
        expectations.forEach { (name, expect) -> expect.check(name.value, mono(renderSfx(name))) }
    }

    @Test
    fun the_wooden_family_is_low_and_dry_and_capture_and_blocked_sit_around_the_move() {
        val move = mono(renderSfx(ChessAudio.Move))
        val capture = mono(renderSfx(ChessAudio.CaptureSlap))
        val castle = mono(renderSfx(ChessAudio.CastleRook))
        val blocked = mono(renderSfx(ChessAudio.Blocked))
        assertTrue(centroidHz(capture, SAMPLE_RATE) > centroidHz(move, SAMPLE_RATE), "the taken piece is a lighter, higher knock")
        assertTrue(ChessAudioAnalysis.peak(capture) < ChessAudioAnalysis.peak(move), "and quieter than the move")
        assertTrue(centroidHz(castle, SAMPLE_RATE) < centroidHz(move, SAMPLE_RATE), "the rook is lower than the king's move")
        assertTrue(ChessAudioAnalysis.peak(blocked) < ChessAudioAnalysis.peak(move) * 0.5f, "blocked is well under a move")
    }

    @Test
    fun move_variants_differ_slightly_and_never_repeat_back_to_back() {
        val renders = ChessAudio.MoveVariants.map { mono(renderSfx(it)) }
        assertEquals(ChessAudio.MOVE_VARIANTS, ChessAudio.MoveVariants.map { renderSfx(it).quantizedPcmHash }.toSet().size)
        val centroids = renders.map { centroidHz(it, SAMPLE_RATE) }
        val peaks = renders.map { ChessAudioAnalysis.peak(it) }
        assertTrue(centroids.max() / centroids.min() < 1.12, "same piece, small pitch spread: $centroids")
        assertTrue(peaks.max() / peaks.min() in 1.03f..1.3f, "small level spread: $peaks")
        val plays = List(40) { ChessAudio.moveVariant(it) }
        plays.zipWithNext().forEach { (a, b) -> assertTrue(a != b, "no back-to-back repeat") }
        assertEquals(ChessAudio.MoveVariants.toSet(), plays.toSet(), "every variant is used")
    }

    @Test
    fun cadences_move_in_the_right_direction() {
        val promote = mono(renderSfx(ChessAudio.Promote))
        assertTrue(louder(promote, early = true, D4, over = A4), "promotion starts on D4")
        assertTrue(louder(promote, early = false, A4, over = D4), "and rises to A4")
        val mate = mono(renderSfx(ChessAudio.MateSweep))
        assertTrue(louder(mate, early = true, G4, over = D5), "the mate cadence starts on G4")
        assertTrue(louder(mate, early = false, D5, over = G4), "and arrives on D5")
    }

    /** Whether [pitch] outweighs [over] in the first 80 ms ([early]) or from 450 ms on. */
    private fun louder(samples: FloatArray, early: Boolean, pitch: Double, over: Double): Boolean {
        val from = if (early) 0 else ms(450)
        val size = if (early) ms(80) else ms(170)
        return ChessAudioAnalysis.magnitudeAt(samples, SAMPLE_RATE, pitch, from, size) >
            ChessAudioAnalysis.magnitudeAt(samples, SAMPLE_RATE, over, from, size)
    }

    @Test
    fun music_is_deterministic_quiet_click_free_and_grows_with_intensity() {
        assertEquals(renderMusic(0.5f, seconds = 4.0).quantizedPcmHash, renderMusic(0.5f, seconds = 4.0).quantizedPcmHash)
        val levels = listOf(0f, 0.5f, 1f).map { intensity ->
            val music = mono(renderMusic(intensity, seconds = 30.0))
            assertTrue(music.all(Float::isFinite), "finite at $intensity")
            assertTrue(ChessAudioAnalysis.peak(music) < 0.35f, "music peak ${ChessAudioAnalysis.peak(music)} at $intensity")
            assertTrue(maxStep(music) < 0.05f, "no hard-cut note at $intensity: ${maxStep(music)}")
            rms(music)
        }
        assertTrue(levels[0] in 0.01..0.04, "audible but quiet at 0: ${levels[0]}")
        assertTrue(levels[0] < levels[1] && levels[1] < levels[2], "layers enter with intensity: $levels")
        val move = mono(renderSfx(ChessAudio.Move))
        assertTrue(rms(move, 0, ms(60)) > levels[2] * 2.5, "a move sits at least 8 dB over the loudest music")
    }

    @Test
    fun tension_is_low_in_the_opening_and_rises_in_the_endgame_and_in_check() {
        val opening = ChessTension.of(position(ChessRules.START_FEN))
        val endgame = ChessTension.of(position("8/8/4k3/8/8/3K4/4P3/8 w - - 0 1"))
        val check = ChessTension.of(position("4k3/8/8/8/8/8/4Q3/4K3 b - - 0 1"))
        assertEquals(ChessTension.OPENING, opening)
        assertTrue(endgame >= 0.7f, "endgame $endgame")
        assertTrue(check > endgame, "check $check over a quiet endgame $endgame")
        assertTrue(check <= 1f)
    }

    @Test
    fun the_adapter_maps_events_to_ordered_sfx_and_starts_music_once() {
        val audio = RecordingAudio()
        val adapter = ChessAudioAdapter(audio)
        adapter.start()
        adapter.start()
        adapter.onSelect()
        adapter.onMove(capture = false, castle = false)
        adapter.onMove(capture = true, castle = false)
        adapter.onMove(capture = false, castle = true)
        adapter.onPromote()
        adapter.onCheck()
        adapter.onBlocked()
        adapter.onCheckmate()
        adapter.onDraw()
        adapter.onNewBest()
        assertEquals(1, audio.musicCalls)
        val (m1, m2, m3) = List(3) { ChessAudio.moveVariant(it).value }
        assertEquals(
            listOf("select", m1, m2, "capture_slap", m3, "castle_rook", "promote", "check", "blocked", "mate_sweep", "mate_bell", "draw", "stamp"),
            audio.sfx,
        )
    }

    @Test
    fun tension_reaches_the_engine_only_when_it_changes_and_a_rejection_is_retried_on_the_next_change() {
        val audio = RecordingAudio()
        val adapter = ChessAudioAdapter(audio)
        adapter.setTension(0.1f)
        adapter.setTension(0.1f)
        adapter.setTension(0.4f)
        assertEquals(listOf(0.1f, 0.4f), audio.controls)

        val muted = RecordingAudio(AudioCommandResult.Rejected(AudioCommandRejection.PLAYBACK_SUPPRESSED, emptyList()))
        val quiet = ChessAudioAdapter(muted)
        quiet.setTension(0.3f)
        quiet.setTension(0.3f)
        assertEquals(listOf(0.3f, 0.3f), muted.controls, "not remembered while rejected")
    }

    @Test
    fun rejected_commands_are_dropped_without_retry() {
        val audio = RecordingAudio(AudioCommandResult.Rejected(AudioCommandRejection.entries.first(), emptyList()))
        val adapter = ChessAudioAdapter(audio)
        adapter.start()
        adapter.onMove(capture = false, castle = false)
        assertEquals(listOf(ChessAudio.moveVariant(0).value), audio.sfx)
    }

    private fun position(fen: String): ChessPosition =
        ChessPosition.of(ChessRecord(gameId = 1, setup = ChessSetup(), startFen = fen), ChessRules.fromFen(fen))

    private fun ms(value: Int) = SAMPLE_RATE * value / 1_000

    private companion object {
        const val D4 = 293.66
        const val G4 = 392.0
        const val A4 = 440.0
        const val D5 = 587.33
    }

    /** Peak, RMS of the first 60 ms, spectral centroid of the first 85 ms and audible length. */
    private class Expect(
        val peak: ClosedFloatingPointRange<Float>,
        val attackRms: ClosedFloatingPointRange<Double>,
        val centroid: ClosedFloatingPointRange<Double>,
        val lengthMs: ClosedFloatingPointRange<Double>,
    ) {
        fun check(label: String, samples: FloatArray) {
            val peak = ChessAudioAnalysis.peak(samples)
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
}
