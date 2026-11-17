package ge.yet.game.checkers.audio

import ge.yet.game.miniapp.audio.AudioCommandResult
import ge.yet.game.miniapp.audio.AudioControlName
import ge.yet.game.miniapp.audio.AudioDuration
import ge.yet.game.miniapp.audio.AudioProgram
import ge.yet.game.miniapp.audio.MiniAppAudio
import ge.yet.game.miniapp.audio.SfxName
import ge.yet.game.miniapp.audio.testing.AudioTestPcm
import ge.yet.game.miniapp.audio.testing.AudioTestRenderRequest
import ge.yet.game.miniapp.audio.testing.AudioTestRenderResult
import ge.yet.game.miniapp.audio.testing.AudioTestSfxTrigger
import ge.yet.game.miniapp.audio.testing.ExperimentalMiniAppAudioTestingApi
import ge.yet.game.miniapp.audio.testing.MiniAppAudioTestRenderer
import kotlin.math.abs
import kotlin.math.pow
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalMiniAppAudioTestingApi::class)
class CheckersAudioTest {
    @Test
    fun program_declares_exactly_the_typed_sfx_and_one_quiet_ambience() {
        assertEquals(CheckersAudio.allSfx.map { it.value }.toSet(), CheckersProgram.soundEffects.map { it.name.value }.toSet())
        assertTrue(CheckersProgram.musicTracks.isNotEmpty())
        assertTrue(CheckersProgram.musicTracks.all { it.name.value.startsWith("checkers_rain") })
    }

    @Test
    fun landing_notes_rise_two_semitones_per_landing() {
        val ratio = 2.0.pow(2.0 / 12.0)
        for (n in 2..CheckersAudio.LANDING_NOTES) assertEquals(landingHz(n - 1) * ratio, landingHz(n), 0.001)
        assertEquals(CheckersAudio.Landings.last(), CheckersAudio.landing(99))
        assertTrue(zeroCrossings(renderSfx(CheckersAudio.landing(5))) > zeroCrossings(renderSfx(CheckersAudio.landing(1))))
    }

    @Test
    fun every_sfx_is_deterministic_finite_audible_and_below_clipping() {
        CheckersAudio.allSfx.forEach { name ->
            val first = renderSfx(name)
            val second = renderSfx(name)
            assertHealthy(name.value, first)
            assertEquals(first.quantizedPcmHash, second.quantizedPcmHash, name.value)
            assertContentEquals(first.left, second.left, name.value)
        }
    }

    @Test
    fun ambience_is_deterministic_audible_and_quiet() {
        val first = render(AudioTestRenderRequest(sampleRate = SAMPLE_RATE, frameCount = SAMPLE_RATE * 2))
        val second = render(AudioTestRenderRequest(sampleRate = SAMPLE_RATE, frameCount = SAMPLE_RATE * 2))
        assertHealthy("ambience", first)
        assertEquals(first.quantizedPcmHash, second.quantizedPcmHash)
        assertTrue(first.peak < 0.5f, "the quiet room stays under the SFX: peak ${first.peak}")
    }

    @Test
    fun blocked_and_win_are_different_voices() {
        val blocked = renderSfx(CheckersAudio.Blocked)
        val win = renderSfx(CheckersAudio.Win)
        assertNotEquals(blocked.quantizedPcmHash, win.quantizedPcmHash)
        assertTrue(zeroCrossings(win) > zeroCrossings(blocked))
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
        adapter.onWin()
        adapter.onLoss()
        adapter.onDraw()
        adapter.onNewBest()
        assertEquals(1, audio.musicCalls)
        assertEquals(
            listOf("select", "step", "landing_1", "landing_2", "hop", "blocked", "king", "win", "loss", "draw", "stamp"),
            audio.sfx,
        )
    }

    @Test
    fun rejected_commands_are_dropped_without_retry() {
        val audio = RecordingAudio(AudioCommandResult.Rejected(ge.yet.game.miniapp.audio.AudioCommandRejection.entries.first(), emptyList()))
        val adapter = CheckersAudioAdapter(audio)
        adapter.start()
        adapter.onStep()
        assertEquals(listOf("step"), audio.sfx)
    }

    private fun zeroCrossings(pcm: AudioTestPcm): Int {
        var count = 0
        for (i in 1 until pcm.left.size) if ((pcm.left[i - 1] < 0f) != (pcm.left[i] < 0f)) count++
        return count
    }

    private fun renderSfx(name: SfxName): AudioTestPcm = render(
        AudioTestRenderRequest(
            sampleRate = SAMPLE_RATE,
            frameCount = SFX_FRAMES,
            includeMusic = false,
            sfxTriggers = listOf(AudioTestSfxTrigger(name, frameOffset = 0)),
        ),
    )

    private fun render(request: AudioTestRenderRequest): AudioTestPcm =
        assertIs<AudioTestRenderResult.Success>(MiniAppAudioTestRenderer.render(CheckersProgram, request)).pcm

    private fun assertHealthy(label: String, pcm: AudioTestPcm) {
        assertTrue(pcm.left.all(Float::isFinite) && pcm.right.all(Float::isFinite), "$label: finite")
        assertTrue(pcm.rms > MIN_AUDIBLE_RMS, "$label: RMS ${pcm.rms}")
        assertTrue(pcm.peak < MAX_PEAK, "$label: peak ${pcm.peak}")
        assertTrue(abs(pcm.left.average()) < MAX_DC_OFFSET, "$label: DC offset")
    }

    private class RecordingAudio(private val result: AudioCommandResult = AudioCommandResult.Accepted) : MiniAppAudio {
        var musicCalls = 0
        val sfx = mutableListOf<String>()
        override fun playMusic(program: AudioProgram): AudioCommandResult { musicCalls++; return result }
        override fun stopMusic(fadeOut: AudioDuration): AudioCommandResult = result
        override fun playSfx(program: AudioProgram, name: SfxName): AudioCommandResult { sfx += name.value; return result }
        override fun setControl(name: AudioControlName, value: Float): AudioCommandResult = result
    }

    private companion object {
        const val SAMPLE_RATE = 24_000
        const val SFX_FRAMES = 24_000
        const val MIN_AUDIBLE_RMS = 0.0001
        const val MAX_PEAK = 0.98f
        const val MAX_DC_OFFSET = 0.02
    }
}
