package ge.yet.game.dominoes.audio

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
import kotlin.time.measureTimedValue

/**
 * Listening previews for review. Writes WAV files only when the environment names a
 * folder in `FUNFOLIO_AUDIO_PREVIEW_DIR` (on the simulator, pass it to Gradle as
 * `SIMCTL_CHILD_FUNFOLIO_AUDIO_PREVIEW_DIR`); otherwise it does nothing. The stats file
 * also records how long each 60 s of music took to render.
 */
@OptIn(ExperimentalForeignApi::class, ExperimentalMiniAppAudioTestingApi::class)
class DominoesAudioPreviewTest {
    @Test
    fun write_listening_previews_when_asked() {
        val dir = getenv("FUNFOLIO_AUDIO_PREVIEW_DIR")?.toKString() ?: return
        val report = StringBuilder()
        listOf(0f, 0.5f, 1f).forEach { tension ->
            val (pcm, took) = measureTimedValue { DominoesAudioAnalysis.renderMusic(tension, seconds = 60.0, sampleRate = RATE) }
            write("$dir/dominoes_music_tension_${(tension * 100).roundToInt()}.wav", pcm)
            report.appendLine(stats("music@$tension", pcm) + " render60sMs=${took.inWholeMilliseconds}")
        }
        val (thinking, took) = measureTimedValue {
            DominoesAudioAnalysis.renderMusic(1f, seconds = 60.0, sampleRate = RATE, presence = 0f)
        }
        report.appendLine(stats("music@1.0,presence0", thinking) + " render60sMs=${took.inWholeMilliseconds}")
        DominoesAudio.allSfx.forEach { name ->
            val pcm = DominoesAudioAnalysis.renderSfx(name, seconds = 3.0, sampleRate = RATE)
            write("$dir/dominoes_sfx_${name.value}.wav", pcm)
            report.appendLine(stats(name.value, pcm) + " clicks=${DominoesAudioAnalysis.clickTimesMs(DominoesAudioAnalysis.mono(pcm), RATE)}")
        }
        val plays = DominoesAudioAnalysis.render(
            AudioTestRenderRequest(
                sampleRate = RATE,
                frameCount = RATE * 5,
                includeMusic = false,
                sfxTriggers = List(DominoesAudio.PLAY_VARIANTS) { AudioTestSfxTrigger(DominoesAudio.PlayVariants[it], RATE * 4 / 5 * it) },
            ),
        )
        write("$dir/dominoes_plays_in_sequence.wav", plays)
        val mix = DominoesAudioAnalysis.render(
            AudioTestRenderRequest(
                sampleRate = RATE,
                frameCount = RATE * 30,
                controls = listOf(AudioTestControlValue(DominoesAudio.Tension, 0.4f)),
                sfxTriggers = gameTimeline().map { (seconds, name) -> AudioTestSfxTrigger(name, (seconds * RATE).toInt()) },
            ),
        )
        write("$dir/dominoes_game_mix_30s.wav", mix)
        report.appendLine(stats("game_mix", mix))
        val bytes = report.toString().encodeToByteArray()
        val file = fopen("$dir/dominoes_stats.txt", "w") ?: return
        bytes.usePinned { fwrite(it.addressOf(0), 1u, bytes.size.toULong(), file) }
        fclose(file)
    }

    /** A round at a table of three: plays on all seats, a refused end, draws, a pass, a domino, the points and a new best. */
    private fun gameTimeline(): List<Pair<Double, SfxName>> {
        var play = 0
        var draw = 0
        val events = mutableListOf<Pair<Double, SfxName>>()
        fun play(at: Double) { events += at to DominoesAudio.playVariant(play++) }
        fun draw(at: Double) { events += at to DominoesAudio.drawVariant(draw++) }
        events += 1.0 to DominoesAudio.Select; play(1.4); play(2.6); play(3.8)
        events += 5.0 to DominoesAudio.Select; events += 5.4 to DominoesAudio.Illegal
        events += 6.2 to DominoesAudio.Select; play(6.6); play(7.8); draw(8.9); draw(9.6); play(10.3)
        draw(11.8); draw(12.5); draw(13.2); events += 13.9 to DominoesAudio.Pass; play(15.0)
        events += 16.0 to DominoesAudio.Select; play(16.4); play(17.6); play(18.8)
        events += 20.0 to DominoesAudio.Select; play(20.4); events += 20.7 to DominoesAudio.Domino
        events += 21.8 to DominoesAudio.PointsToYou
        events += 24.0 to DominoesAudio.MatchWin
        events += 27.0 to DominoesAudio.NewBest
        return events
    }

    private fun stats(label: String, pcm: AudioTestPcm): String {
        val mono = DominoesAudioAnalysis.mono(pcm)
        return "$label peak=${pcm.peak} rms=${pcm.rms} audibleMs=${DominoesAudioAnalysis.audibleMs(mono, RATE).roundToInt()} " +
            "centroid=${DominoesAudioAnalysis.centroidHz(mono, RATE).roundToInt()} " +
            "rms60=${DominoesAudioAnalysis.rms(mono, 0, minOf(mono.size, RATE * 60 / 1_000))} " +
            "maxStep=${DominoesAudioAnalysis.maxStep(mono)}"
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
