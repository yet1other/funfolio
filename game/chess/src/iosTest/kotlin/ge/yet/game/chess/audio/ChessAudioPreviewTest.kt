package ge.yet.game.chess.audio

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
class ChessAudioPreviewTest {
    @Test
    fun write_listening_previews_when_asked() {
        val dir = getenv("FUNFOLIO_AUDIO_PREVIEW_DIR")?.toKString() ?: return
        val report = StringBuilder()
        listOf(0f, 0.5f, 1f).forEach { intensity ->
            val pcm = ChessAudioAnalysis.renderMusic(intensity, seconds = 60.0, sampleRate = RATE)
            write("$dir/chess_music_intensity_${(intensity * 100).roundToInt()}.wav", pcm)
            report.appendLine(stats("music@$intensity", pcm))
        }
        ChessAudio.allSfx.forEach { name ->
            val pcm = ChessAudioAnalysis.renderSfx(name, seconds = 2.0, sampleRate = RATE)
            write("$dir/chess_sfx_${name.value}.wav", pcm)
            report.appendLine(stats(name.value, pcm))
        }
        val mix = ChessAudioAnalysis.render(
            AudioTestRenderRequest(
                sampleRate = RATE,
                frameCount = RATE * 30,
                controls = listOf(AudioTestControlValue(ChessAudio.Intensity, 0.45f)),
                sfxTriggers = gameTimeline().map { (seconds, name) -> AudioTestSfxTrigger(name, (seconds * RATE).toInt()) },
            ),
        )
        write("$dir/chess_game_mix_30s.wav", mix)
        report.appendLine(stats("game_mix", mix))
        val bytes = report.toString().encodeToByteArray()
        val file = fopen("$dir/chess_stats.txt", "w") ?: return
        bytes.usePinned { fwrite(it.addressOf(0), 1u, bytes.size.toULong(), file) }
        fclose(file)
    }

    /** A realistic opening-to-mate sequence: moves, captures, a castle, a blocked drop, a check and the mate. */
    private fun gameTimeline(): List<Pair<Double, SfxName>> {
        var move = 0
        val events = mutableListOf<Pair<Double, SfxName>>()
        fun move(at: Double, extra: List<SfxName> = emptyList()) {
            events += at to ChessAudio.moveVariant(move++)
            extra.forEach { events += at to it }
        }
        events += 1.0 to ChessAudio.Select; move(1.6)
        move(4.0)
        events += 6.2 to ChessAudio.Select; move(6.8)
        move(9.5, listOf(ChessAudio.CaptureSlap))
        events += 12.0 to ChessAudio.Select; events += 12.5 to ChessAudio.Blocked
        events += 13.2 to ChessAudio.Select; move(13.8)
        move(16.5, listOf(ChessAudio.CastleRook))
        move(19.0, listOf(ChessAudio.CaptureSlap))
        events += 21.0 to ChessAudio.Select; move(21.5, listOf(ChessAudio.Check))
        move(24.0)
        events += 26.0 to ChessAudio.Select; move(26.5, listOf(ChessAudio.MateSweep, ChessAudio.MateBell))
        events += 28.5 to ChessAudio.Stamp
        return events
    }

    private fun stats(label: String, pcm: AudioTestPcm): String {
        val mono = ChessAudioAnalysis.mono(pcm)
        return "$label peak=${pcm.peak} rms=${pcm.rms} audibleMs=${ChessAudioAnalysis.audibleMs(mono, RATE).roundToInt()} " +
            "centroid=${ChessAudioAnalysis.centroidHz(mono, RATE).roundToInt()} rms60=${ChessAudioAnalysis.rms(mono, 0, minOf(mono.size, RATE * 60 / 1_000))} " +
            "maxStep=${ChessAudioAnalysis.maxStep(mono)}"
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
