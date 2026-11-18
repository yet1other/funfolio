package ge.yet.game.backgammon.audio

import ge.yet.game.backgammon.audio.BackgammonAudioAnalysis.SAMPLE_RATE
import ge.yet.game.backgammon.audio.BackgammonAudioAnalysis.audibleMs
import ge.yet.game.backgammon.audio.BackgammonAudioAnalysis.centroidHz
import ge.yet.game.backgammon.audio.BackgammonAudioAnalysis.clickTimesMs
import ge.yet.game.backgammon.audio.BackgammonAudioAnalysis.magnitudeAt
import ge.yet.game.backgammon.audio.BackgammonAudioAnalysis.maxStep
import ge.yet.game.backgammon.audio.BackgammonAudioAnalysis.mono
import ge.yet.game.backgammon.audio.BackgammonAudioAnalysis.peak
import ge.yet.game.backgammon.audio.BackgammonAudioAnalysis.renderMusic
import ge.yet.game.backgammon.audio.BackgammonAudioAnalysis.renderSfx
import ge.yet.game.backgammon.audio.BackgammonAudioAnalysis.rms
import ge.yet.game.backgammon.domain.model.BackgammonBoard
import ge.yet.game.backgammon.domain.model.BackgammonDice
import ge.yet.game.backgammon.domain.model.BackgammonWinKind
import ge.yet.game.backgammon.engine.BackgammonRules
import ge.yet.game.backgammon.savedRecord
import ge.yet.game.backgammon.testBoard
import ge.yet.game.miniapp.audio.AudioCommandRejection
import ge.yet.game.miniapp.audio.AudioCommandResult
import ge.yet.game.miniapp.audio.AudioControlName
import ge.yet.game.miniapp.audio.AudioDuration
import ge.yet.game.miniapp.audio.AudioProgram
import ge.yet.game.miniapp.audio.MiniAppAudio
import ge.yet.game.miniapp.audio.SfxName
import ge.yet.game.miniapp.audio.testing.AudioTestRenderRequest
import ge.yet.game.miniapp.audio.testing.AudioTestSfxTrigger
import ge.yet.game.miniapp.audio.testing.ExperimentalMiniAppAudioTestingApi
import kotlin.math.abs
import kotlin.math.round
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalMiniAppAudioTestingApi::class)
class BackgammonAudioTest {
    // ---- declaration ----

    @Test
    fun program_declares_the_typed_sfx_four_music_layers_and_the_tension_and_presence_controls() {
        assertEquals(BackgammonAudio.allSfx.map { it.value }.toSet(), BackgammonProgram.soundEffects.map { it.name.value }.toSet())
        assertEquals(BackgammonAudio.allSfx.size, BackgammonAudio.allSfx.toSet().size)
        assertEquals(
            setOf("backgammon_pluck", "backgammon_drone", "backgammon_frame_drum", "backgammon_dulcimer"),
            BackgammonProgram.musicTracks.map { it.name.value }.toSet(),
        )
        assertEquals(listOf(BackgammonAudio.Tension, BackgammonAudio.Presence), BackgammonProgram.controls.map { it.name })
        assertEquals(BackgammonTension.OPENING, BackgammonProgram.controls[0].default)
        assertEquals(1f, BackgammonProgram.controls[1].default, "full music until the AI thinks")
        assertEquals(BackgammonScore.BPM, BackgammonProgram.tempo.bpm)
        assertTrue(BackgammonScore.BPM in 70f..84f)
        assertEquals(8, BackgammonAudio.RollVariants.size)
        assertEquals(5, BackgammonAudio.MoveVariants.size)
    }

    @Test
    fun every_score_note_and_tonal_sfx_note_is_in_a_phrygian_dominant() {
        (BackgammonScore.allNotes.map { it.midi } + BackgammonScore.tonalSfxNotes).forEach { midi ->
            assertTrue(midi % 12 in BackgammonScore.PITCH_CLASSES, "MIDI $midi is outside A Phrygian dominant")
        }
        assertEquals(setOf(9, 10, 1, 2, 4, 5, 7), BackgammonScore.PITCH_CLASSES)
    }

    // ---- SFX ----

    @Test
    fun every_sfx_is_deterministic_finite_and_well_under_the_sfx_limiter() {
        BackgammonAudio.allSfx.forEach { name ->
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
        val expectations = BackgammonAudio.RollVariants.associateWith { Expect(0.18f..0.48f, 0.02..0.06, 1_000.0..1_900.0, 450.0..700.0) } +
            (BackgammonAudio.MoveVariants + BackgammonAudio.Enter).associateWith { Expect(0.20f..0.34f, 0.08..0.15, 380.0..600.0, 80.0..130.0) } +
            mapOf(
                BackgammonAudio.Select to Expect(0.02f..0.06f, 0.005..0.02, 180.0..400.0, 15.0..50.0),
                BackgammonAudio.Hit to Expect(0.18f..0.33f, 0.07..0.13, 1_400.0..2_400.0, 70.0..120.0),
                BackgammonAudio.BearOff to Expect(0.09f..0.19f, 0.04..0.09, 420.0..720.0, 150.0..240.0),
                BackgammonAudio.Illegal to Expect(0.04f..0.11f, 0.02..0.05, 60.0..140.0, 40.0..80.0),
                BackgammonAudio.NoMove to Expect(0.10f..0.19f, 0.05..0.09, 60.0..130.0, 70.0..120.0),
                BackgammonAudio.Win to Expect(0.20f..0.34f, 0.05..0.10, 330.0..520.0, 800.0..1_100.0),
                BackgammonAudio.WinGammon to Expect(0.24f..0.40f, 0.06..0.11, 280.0..450.0, 1_000.0..1_300.0),
                BackgammonAudio.WinBackgammon to Expect(0.29f..0.46f, 0.07..0.12, 230.0..380.0, 1_150.0..1_450.0),
                BackgammonAudio.Bell to Expect(0.16f..0.28f, 0.0..0.002, 600.0..1_000.0, 2_000.0..2_500.0),
                BackgammonAudio.BellLarge to Expect(0.18f..0.31f, 0.0..0.002, 800.0..1_250.0, 2_600.0..3_100.0),
                BackgammonAudio.Loss to Expect(0.16f..0.27f, 0.04..0.08, 320.0..500.0, 1_200.0..1_550.0),
                BackgammonAudio.NewBest to Expect(0.14f..0.24f, 0.07..0.12, 750.0..1_250.0, 90.0..140.0),
            )
        assertEquals(BackgammonAudio.allSfx.toSet(), expectations.keys)
        expectations.forEach { (name, expect) -> expect.check(name.value, mono(renderSfx(name, seconds = 3.0))) }
    }

    @Test
    fun a_roll_is_a_cup_rattle_then_several_distinct_clicks_and_each_variant_differs() {
        val hashes = BackgammonAudio.RollVariants.map { name ->
            val pcm = renderSfx(name)
            val roll = mono(pcm)
            assertTrue(rms(roll, 0, ms(150)) > 0.02, "${name.value}: the dice rattle in the cup first")
            val clicks = clickTimesMs(roll, SAMPLE_RATE).filter { it in 150..520 }
            assertTrue(clicks.size in 3..6, "${name.value}: dice clicking on the felt, $clicks")
            assertTrue(maxStep(roll) > 0.04f, "${name.value}: clicks have sharp edges")
            pcm.quantizedPcmHash
        }
        assertEquals(BackgammonAudio.ROLL_VARIANTS, hashes.toSet().size, "eight different rolls")
        val plays = List(64) { BackgammonAudio.rollVariant(it) }
        plays.zipWithNext().forEach { (a, b) -> assertTrue(a != b, "no back-to-back repeat") }
        assertEquals(BackgammonAudio.RollVariants.toSet(), plays.toSet(), "every roll variant is used")
    }

    @Test
    fun move_variants_differ_slightly_and_never_repeat_back_to_back() {
        val renders = BackgammonAudio.MoveVariants.map { mono(renderSfx(it)) }
        assertEquals(BackgammonAudio.MOVE_VARIANTS, BackgammonAudio.MoveVariants.map { renderSfx(it).quantizedPcmHash }.toSet().size)
        val pitches = renders.map(::bodyHz)
        val peaks = renders.map(::peak)
        assertTrue(pitches.max() / pitches.min() < 1.12, "same checker, small pitch spread: $pitches")
        assertTrue(peaks.max() / peaks.min() in 1.03f..1.3f, "small level spread: $peaks")
        val plays = List(45) { BackgammonAudio.moveVariant(it) }
        plays.zipWithNext().forEach { (a, b) -> assertTrue(a != b, "no back-to-back repeat") }
        assertEquals(BackgammonAudio.MoveVariants.toSet(), plays.toSet(), "every move variant is used")
    }

    @Test
    fun the_wooden_family_sits_around_the_move() {
        val move = mono(renderSfx(BackgammonAudio.moveVariant(0)))
        val hit = mono(renderSfx(BackgammonAudio.Hit))
        val enter = mono(renderSfx(BackgammonAudio.Enter))
        val illegal = mono(renderSfx(BackgammonAudio.Illegal))
        val noMove = mono(renderSfx(BackgammonAudio.NoMove))
        val select = mono(renderSfx(BackgammonAudio.Select))
        val moveBody = bodyHz(move)
        assertTrue(moveBody in 95.0..135.0, "a low, round body around 116 Hz, below the Checkers step (205 Hz): $moveBody")
        assertTrue(centroidHz(hit, SAMPLE_RATE) > 2.5 * centroidHz(move, SAMPLE_RATE), "the hit is a brighter knock")
        assertTrue(bodyHz(enter) > moveBody * 1.08, "entering is the move a little higher")
        assertTrue(peak(illegal) < peak(move) * 0.5f, "a refused move is well under a move")
        assertTrue(audibleMs(illegal, SAMPLE_RATE) < audibleMs(move, SAMPLE_RATE), "and shorter")
        assertTrue(bodyHz(noMove) < moveBody, "no legal move is a low felt tap")
        assertTrue(peak(select) < peak(move) * 0.2f, "selecting is a very quiet touch")
    }

    @Test
    fun the_bear_off_slide_rises() {
        val slide = mono(renderSfx(BackgammonAudio.BearOff))
        assertTrue(louder(slide, fromMs = 0, sizeMs = 60, pitch = 155.0, over = 205.0), "the slide starts low")
        assertTrue(louder(slide, fromMs = 100, sizeMs = 60, pitch = 205.0, over = 155.0), "and rises into the tray")
    }

    @Test
    fun cadences_move_in_the_right_direction() {
        val win = mono(renderSfx(BackgammonAudio.Win))
        assertTrue(louder(win, fromMs = 0, sizeMs = 80, pitch = C_SHARP4, over = A4), "the win starts on C#4")
        assertTrue(louder(win, fromMs = 450, sizeMs = 170, pitch = A4, over = C_SHARP4), "and rises to A4")
        val gammon = mono(renderSfx(BackgammonAudio.WinGammon))
        assertTrue(louder(gammon, fromMs = 0, sizeMs = 80, pitch = A3, over = A4), "the gammon cadence starts on A3")
        assertTrue(louder(gammon, fromMs = 450, sizeMs = 170, pitch = A4, over = A3), "and arrives on A4")
        val backgammon = mono(renderSfx(BackgammonAudio.WinBackgammon))
        assertTrue(louder(backgammon, fromMs = 0, sizeMs = 80, pitch = E3, over = A4), "the backgammon cadence starts on E3")
        assertTrue(louder(backgammon, fromMs = 560, sizeMs = 170, pitch = A4, over = E3), "and arrives on A4")
        val loss = mono(renderSfx(BackgammonAudio.Loss))
        assertTrue(louder(loss, fromMs = 0, sizeMs = 80, pitch = D4, over = A3), "the loss starts on D4")
        assertTrue(louder(loss, fromMs = 700, sizeMs = 170, pitch = A3, over = D4), "and falls to A3")
    }

    @Test
    fun the_bells_strike_after_the_cadence_and_a_bigger_win_sounds_larger() {
        listOf(BackgammonAudio.Bell to 640, BackgammonAudio.BellLarge to 740).forEach { (name, strikeMs) ->
            val bell = mono(renderSfx(name, seconds = 3.0))
            val before = rms(bell, 0, ms(strikeMs / 2))
            val struck = rms(bell, ms(strikeMs - 40), ms(strikeMs + 160))
            assertTrue(struck > before * 20.0, "${name.value}: quiet before the strike ($before), then struck ($struck)")
        }
        val sizes = BackgammonWinKind.entries.map { kind ->
            val pcm = BackgammonAudioAnalysis.render(
                AudioTestRenderRequest(
                    sampleRate = SAMPLE_RATE,
                    frameCount = SAMPLE_RATE * 3,
                    includeMusic = false,
                    sfxTriggers = BackgammonAudio.win(kind).map { AudioTestSfxTrigger(it, frameOffset = 0) },
                ),
            )
            assertTrue(pcm.peak < 0.6f, "$kind together: peak ${pcm.peak}")
            pcm.rms * audibleMs(mono(pcm), SAMPLE_RATE)
        }
        assertTrue(sizes[0] < sizes[1] && sizes[1] < sizes[2], "single < gammon < backgammon: $sizes")
    }

    // ---- music ----

    @Test
    fun music_voices_stay_cheap_to_render() {
        val bar = 240.0 / BackgammonScore.BPM
        BackgammonProgram.instruments.forEach { instrument ->
            val label = instrument.name.value
            assertTrue(instrument.vibrato == null && instrument.frequencyModulation == null, "$label: no per-sample pitch work")
            assertTrue(instrument.oscillators.all { it.detuneCents == 0f }, "$label: no per-sample detune")
            assertTrue(instrument.oscillators.size + instrument.partials.size <= 7, "$label: at most seven sines a voice")
        }
        // A voice lives for its whole slot, so every slot is only a little longer than its envelope.
        fun voiceSeconds(name: String): Double {
            val envelope = BackgammonProgram.instruments.single { it.name.value == name }.envelope!!
            return envelope.attack.seconds + envelope.decay.seconds + envelope.release.seconds
        }
        listOf(
            Triple("backgammon_pluck", BackgammonScore.Call + BackgammonScore.Answer + BackgammonScore.Reflection + BackgammonScore.Coda, bar / 8),
            Triple("backgammon_drone", BackgammonScore.DroneOne + BackgammonScore.DroneTwo, bar),
            Triple("backgammon_frame_drum", BackgammonScore.Taps, bar / 8),
            Triple("backgammon_dulcimer", BackgammonScore.Dulcimer, bar / 8),
        ).forEach { (name, notes, step) ->
            val voice = voiceSeconds(name)
            notes.forEach { note ->
                val slot = note.length * step
                assertTrue(slot >= voice - 0.03, "$name: a ${slot}s slot cuts a ${voice}s note")
                assertTrue(slot <= voice * 1.6, "$name: a ${slot}s slot keeps a ${voice}s voice running in silence")
            }
        }
        BackgammonProgram.soundEffects.forEach { sfx ->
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
        assertTrue(levels[0] in 0.01..0.04, "audible but quiet at 0: ${levels[0]}")
        assertTrue(levels[0] < levels[1] && levels[1] < levels[2], "layers enter with tension: $levels")
        BackgammonAudio.MoveVariants.forEach { name ->
            val move = mono(renderSfx(name))
            assertTrue(rms(move, 0, ms(60)) > levels[2] * 2.52, "${name.value} sits at least 8 dB over the loudest music")
        }
    }

    @Test
    fun the_music_thins_while_the_ai_thinks_and_stays_click_free() {
        val full = mono(renderMusic(1f, seconds = 30.0))
        val thinking = mono(renderMusic(1f, seconds = 30.0, presence = 0f))
        val calm = mono(renderMusic(0f, seconds = 30.0, presence = 0f))
        assertTrue(maxStep(thinking) < 0.05f, "no hard-cut note while thinking: ${maxStep(thinking)}")
        assertTrue(rms(thinking) < rms(full) * 0.8, "thinner while thinking: ${rms(thinking)} vs ${rms(full)}")
        assertTrue(rms(thinking) > rms(calm) * 0.9, "the drone and the soft pluck carry on: ${rms(thinking)}")
    }

    // ---- adapter and tension ----

    @Test
    fun ai_thinking_fades_presence_in_steps_and_a_repeated_state_sends_nothing() = runTest {
        val audio = RecordingAudio()
        val adapter = BackgammonAudioAdapter(audio)
        adapter.onAiThinking(false)
        assertTrue(audio.controls.isEmpty(), "already full")
        adapter.onAiThinking(true)
        assertEquals(8, audio.controls.size)
        assertTrue(audio.controlNames.all { it == BackgammonAudio.Presence })
        assertEquals(0f, audio.controls.last())
        assertTrue(audio.controls.zipWithNext().all { (a, b) -> b < a && a - b <= 0.13f }, "small steps: ${audio.controls}")
        adapter.onAiThinking(true)
        assertEquals(8, audio.controls.size)
        adapter.onAiThinking(false)
        assertEquals(1f, audio.controls.last())

        val muted = RecordingAudio(AudioCommandResult.Rejected(AudioCommandRejection.PLAYBACK_SUPPRESSED, emptyList()))
        val quiet = BackgammonAudioAdapter(muted)
        quiet.onAiThinking(true)
        assertEquals(1, muted.controls.size, "a rejected step stops the fade")
    }

    @Test
    fun the_adapter_maps_every_semantic_event_and_starts_music_once() {
        val audio = RecordingAudio()
        val adapter = BackgammonAudioAdapter(audio)
        adapter.start()
        adapter.start()
        adapter.onRoll(); adapter.onSelect(); adapter.onMove(); adapter.onHit(); adapter.onEnter(); adapter.onBearOff()
        adapter.onIllegal(); adapter.onNoMove(); adapter.onRoll(); adapter.onMove()
        adapter.onWin(BackgammonWinKind.SINGLE); adapter.onWin(BackgammonWinKind.GAMMON); adapter.onWin(BackgammonWinKind.BACKGAMMON)
        adapter.onLoss(); adapter.onNewBest()
        assertEquals(1, audio.music)
        assertEquals(
            listOf(
                BackgammonAudio.rollVariant(0), BackgammonAudio.Select, BackgammonAudio.moveVariant(0), BackgammonAudio.Hit,
                BackgammonAudio.Enter, BackgammonAudio.BearOff, BackgammonAudio.Illegal, BackgammonAudio.NoMove,
                BackgammonAudio.rollVariant(1), BackgammonAudio.moveVariant(1),
                BackgammonAudio.Win, BackgammonAudio.WinGammon, BackgammonAudio.Bell, BackgammonAudio.WinBackgammon, BackgammonAudio.BellLarge,
                BackgammonAudio.Loss, BackgammonAudio.NewBest,
            ),
            audio.sfx,
        )
    }

    @Test
    fun tension_values_pass_through_only_when_they_change_and_a_rejection_is_retried_on_the_next_change() {
        val audio = RecordingAudio()
        val adapter = BackgammonAudioAdapter(audio)
        adapter.setTension(0.1f)
        adapter.setTension(0.1f)
        adapter.setTension(0.45f)
        adapter.setTension(1.4f)
        assertEquals(listOf(0.1f, 0.45f, 1f), audio.controls)
        assertTrue(audio.controlNames.all { it == BackgammonAudio.Tension })

        val muted = RecordingAudio(AudioCommandResult.Rejected(AudioCommandRejection.PLAYBACK_SUPPRESSED, emptyList()))
        val quiet = BackgammonAudioAdapter(muted)
        quiet.setTension(0.3f)
        quiet.setTension(0.3f)
        assertEquals(listOf(0.3f, 0.3f), muted.controls, "not remembered while rejected")
    }

    @Test
    fun rejected_commands_are_dropped_without_retry() {
        val audio = RecordingAudio(AudioCommandResult.Rejected(AudioCommandRejection.entries.first(), emptyList()))
        val adapter = BackgammonAudioAdapter(audio)
        adapter.start()
        adapter.onMove()
        assertEquals(listOf(BackgammonAudio.moveVariant(0)), audio.sfx)
    }

    @Test
    fun tension_is_low_in_the_opening_and_rises_with_the_bar_blots_and_a_close_race() {
        val opening = BackgammonTension.of(savedRecord().game)
        assertEquals(BackgammonTension.OPENING, opening)
        val onBar = BackgammonTension.of(savedRecord(board = testBoard(white = mapOf(25 to 1, 13 to 14), black = mapOf(13 to 15))).game)
        assertTrue(onBar > opening)
        val blot = BackgammonTension.of(savedRecord(board = testBoard(white = mapOf(20 to 1, 6 to 14), black = mapOf(8 to 15))).game)
        assertTrue(blot > opening, "a White blot 3 pips in front of Black's checkers on White's 17")
        val closeRace = BackgammonTension.of(savedRecord(board = testBoard(white = mapOf(6 to 5), black = mapOf(6 to 5))).game)
        val wideRace = BackgammonTension.of(savedRecord(board = testBoard(white = mapOf(1 to 5), black = mapOf(6 to 5))).game)
        assertTrue(closeRace > wideRace)
        for (value in listOf(opening, onBar, blot, closeRace, wideRace)) {
            assertEquals(0f, (value * 20f) - round(value * 20f), 1e-4f, "quantized to 0.05")
        }
    }

    @Test
    fun a_finished_game_is_calm() {
        val last = savedRecord(board = testBoard(white = mapOf(1 to 1), black = mapOf(13 to 15)), dice = BackgammonDice(2, 1))
        val won = BackgammonRules.move(last.game, BackgammonRules.legalMoves(last.game).first())
        assertEquals(BackgammonTension.FINISHED, BackgammonTension.of(won))
        assertTrue(BackgammonBoard.STARTING.white.sum() == 15)
    }

    // ---- helpers ----

    /** The strongest low frequency (60–260 Hz) in the first 50 ms: the body of a wooden sound. */
    private fun bodyHz(samples: FloatArray): Double =
        (60..260 step 2).maxBy { magnitudeAt(samples, SAMPLE_RATE, it.toDouble(), from = 0, size = ms(50)) }.toDouble()

    /** Whether [pitch] outweighs [over] in [sizeMs] from [fromMs]. */
    private fun louder(samples: FloatArray, fromMs: Int, sizeMs: Int, pitch: Double, over: Double): Boolean =
        magnitudeAt(samples, SAMPLE_RATE, pitch, ms(fromMs), ms(sizeMs)) > magnitudeAt(samples, SAMPLE_RATE, over, ms(fromMs), ms(sizeMs))

    private fun ms(value: Int) = SAMPLE_RATE * value / 1_000

    private companion object {
        const val E3 = 164.81
        const val A3 = 220.0
        const val C_SHARP4 = 277.18
        const val D4 = 293.66
        const val A4 = 440.0
    }

    /** Peak, RMS of the first 60 ms, spectral centroid of the first 85 ms and audible length. */
    private class Expect(
        val peak: ClosedFloatingPointRange<Float>,
        val attackRms: ClosedFloatingPointRange<Double>,
        val centroid: ClosedFloatingPointRange<Double>,
        val lengthMs: ClosedFloatingPointRange<Double>,
    ) {
        fun check(label: String, samples: FloatArray) {
            val peak = BackgammonAudioAnalysis.peak(samples)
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
        var music = 0
        val sfx = mutableListOf<SfxName>()
        val controls = mutableListOf<Float>()
        val controlNames = mutableListOf<AudioControlName>()
        override fun playMusic(program: AudioProgram): AudioCommandResult { music++; return result }
        override fun stopMusic(fadeOut: AudioDuration): AudioCommandResult = result
        override fun playSfx(program: AudioProgram, name: SfxName): AudioCommandResult { sfx += name; return result }
        override fun setControl(name: AudioControlName, value: Float): AudioCommandResult {
            controls += value
            controlNames += name
            return result
        }
    }
}
