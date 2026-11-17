package ge.yet.game.checkers.audio

import ge.yet.game.miniapp.audio.SfxName
import ge.yet.game.miniapp.audio.testing.AudioTestControlValue
import ge.yet.game.miniapp.audio.testing.AudioTestPcm
import ge.yet.game.miniapp.audio.testing.AudioTestRenderRequest
import ge.yet.game.miniapp.audio.testing.AudioTestSfxTrigger
import ge.yet.game.miniapp.audio.testing.ExperimentalMiniAppAudioTestingApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.toKString
import kotlinx.cinterop.usePinned
import platform.posix.fclose
import platform.posix.fopen
import platform.posix.fwrite
import platform.posix.getenv
import kotlin.math.roundToInt
import kotlin.test.Test

/**
 * Listening previews for review. Writes WAV files only when the environment names a
 * folder in `FUNFOLIO_AUDIO_PREVIEW_DIR` (on the simulator, pass it to Gradle as
 * `SIMCTL_CHILD_FUNFOLIO_AUDIO_PREVIEW_DIR`); otherwise it does nothing.
 */
@OptIn(ExperimentalForeignApi::class, ExperimentalMiniAppAudioTestingApi::class)
class CheckersAudioPreviewTest {
    @Test
    fun write_listening_previews_when_asked() {
        val dir = getenv("FUNFOLIO_AUDIO_PREVIEW_DIR")?.toKString() ?: return
        val report = StringBuilder()
        listOf(0f, 0.5f, 1f).forEach { intensity ->
            val pcm = CheckersAudioAnalysis.renderMusic(intensity, seconds = 60.0, sampleRate = RATE)
            write("$dir/checkers_music_intensity_${(intensity * 100).roundToInt()}.wav", pcm)
            report.appendLine(stats("music@$intensity", pcm))
        }
        CheckersAudio.allSfx.forEach { name ->
            val pcm = CheckersAudioAnalysis.renderSfx(name, seconds = 2.0, sampleRate = RATE)
            write("$dir/checkers_sfx_${name.value}.wav", pcm)
            report.appendLine(stats(name.value, pcm))
        }
        val mix = CheckersAudioAnalysis.render(
            AudioTestRenderRequest(
                sampleRate = RATE,
                frameCount = RATE * 30,
                controls = listOf(AudioTestControlValue(CheckersAudio.Intensity, 0.45f)),
                sfxTriggers = gameTimeline().map { (seconds, name) -> AudioTestSfxTrigger(name, (seconds * RATE).toInt()) },
            ),
        )
        write("$dir/checkers_game_mix_30s.wav", mix)
        report.appendLine(stats("game_mix", mix))
        val bytes = report.toString().encodeToByteArray()
        val file = fopen("$dir/checkers_stats.txt", "w") ?: return
        bytes.usePinned { fwrite(it.addressOf(0), 1u, bytes.size.toULong(), file) }
        fclose(file)
    }

    /** A realistic game: steps, a two-landing capture path and its hops, a blocked drop, a crowning and the win. */
    private fun gameTimeline(): List<Pair<Double, SfxName>> {
        var step = 0
        val events = mutableListOf<Pair<Double, SfxName>>()
        fun step(at: Double) { events += at to CheckersAudio.stepVariant(step++) }
        events += 1.0 to CheckersAudio.Select; step(1.5)
        step(3.6)
        events += 5.4 to CheckersAudio.Select; step(5.9)
        step(8.0)
        events += 9.8 to CheckersAudio.Select; events += 10.2 to CheckersAudio.Blocked
        events += 11.0 to CheckersAudio.Select
        events += 11.8 to CheckersAudio.landing(1); events += 12.6 to CheckersAudio.landing(2)
        events += 13.2 to CheckersAudio.Hop; events += 13.2 to CheckersAudio.Hop
        step(15.5)
        events += 17.6 to CheckersAudio.Select; step(18.1); events += 18.1 to CheckersAudio.King
        step(20.4)
        events += 22.0 to CheckersAudio.Select; events += 22.6 to CheckersAudio.landing(1)
        events += 23.1 to CheckersAudio.Hop
        step(24.6)
        events += 26.0 to CheckersAudio.Select; events += 26.4 to CheckersAudio.landing(1)
        events += 26.9 to CheckersAudio.Hop; events += 26.9 to CheckersAudio.Win
        events += 28.6 to CheckersAudio.Stamp
        return events
    }

    private fun stats(label: String, pcm: AudioTestPcm): String {
        val mono = CheckersAudioAnalysis.mono(pcm)
        return "$label peak=${pcm.peak} rms=${pcm.rms} audibleMs=${CheckersAudioAnalysis.audibleMs(mono, RATE).roundToInt()} " +
            "centroid=${CheckersAudioAnalysis.centroidHz(mono, RATE).roundToInt()} rms60=${CheckersAudioAnalysis.rms(mono, 0, minOf(mono.size, RATE * 60 / 1_000))} " +
            "maxStep=${CheckersAudioAnalysis.maxStep(mono)}"
    }

    private fun write(path: String, pcm: AudioTestPcm) {
        val left = pcm.left
        val right = pcm.right
        val dataSize = left.size * 4
        val bytes = ByteArray(44 + dataSize)
        fun putInt(at: Int, value: Int) { for (i in 0 until 4) bytes[at + i] = (value shr (8 * i)).toByte() }
        fun putShort(at: Int, value: Int) { for (i in 0 until 2) bytes[at + i] = (value shr (8 * i)).toByte() }
        "RIFF".encodeToByteArray().copyInto(bytes, 0)
        putInt(4, 36 + dataSize)
        "WAVEfmt ".encodeToByteArray().copyInto(bytes, 8)
        putInt(16, 16); putShort(20, 1); putShort(22, 2); putInt(24, RATE); putInt(28, RATE * 4); putShort(32, 4); putShort(34, 16)
        "data".encodeToByteArray().copyInto(bytes, 36)
        putInt(40, dataSize)
        for (frame in left.indices) {
            putShort(44 + frame * 4, (left[frame].coerceIn(-1f, 1f) * 32_767f).roundToInt())
            putShort(46 + frame * 4, (right[frame].coerceIn(-1f, 1f) * 32_767f).roundToInt())
        }
        val file = fopen(path, "wb") ?: error("cannot open $path")
        bytes.usePinned { fwrite(it.addressOf(0), 1u, bytes.size.toULong(), file) }
        fclose(file)
    }

    private companion object {
        const val RATE = 44_100
    }
}
