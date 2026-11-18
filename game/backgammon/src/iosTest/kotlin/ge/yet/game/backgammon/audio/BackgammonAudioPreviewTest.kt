package ge.yet.game.backgammon.audio

import ge.yet.game.backgammon.domain.model.BackgammonWinKind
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
class BackgammonAudioPreviewTest {
    @Test
    fun write_listening_previews_when_asked() {
        val dir = getenv("FUNFOLIO_AUDIO_PREVIEW_DIR")?.toKString() ?: return
        val report = StringBuilder()
        listOf(0f, 0.5f, 1f).forEach { tension ->
            val pcm = BackgammonAudioAnalysis.renderMusic(tension, seconds = 60.0, sampleRate = RATE)
            write("$dir/backgammon_music_tension_${(tension * 100).roundToInt()}.wav", pcm)
            report.appendLine(stats("music@$tension", pcm))
        }
        BackgammonAudio.allSfx.forEach { name ->
            val pcm = BackgammonAudioAnalysis.renderSfx(name, seconds = 3.0, sampleRate = RATE)
            write("$dir/backgammon_sfx_${name.value}.wav", pcm)
            report.appendLine(stats(name.value, pcm) + " clicks=${BackgammonAudioAnalysis.clickTimesMs(BackgammonAudioAnalysis.mono(pcm), RATE)}")
        }
        val rolls = BackgammonAudioAnalysis.render(
            AudioTestRenderRequest(
                sampleRate = RATE,
                frameCount = RATE * 13,
                includeMusic = false,
                sfxTriggers = List(BackgammonAudio.ROLL_VARIANTS) { AudioTestSfxTrigger(BackgammonAudio.RollVariants[it], RATE * 3 / 2 * it) },
            ),
        )
        write("$dir/backgammon_rolls_in_sequence.wav", rolls)
        val mix = BackgammonAudioAnalysis.render(
            AudioTestRenderRequest(
                sampleRate = RATE,
                frameCount = RATE * 30,
                controls = listOf(AudioTestControlValue(BackgammonAudio.Tension, 0.35f)),
                sfxTriggers = gameTimeline().map { (seconds, name) -> AudioTestSfxTrigger(name, (seconds * RATE).toInt()) },
            ),
        )
        write("$dir/backgammon_game_mix_30s.wav", mix)
        report.appendLine(stats("game_mix", mix))
        val bytes = report.toString().encodeToByteArray()
        val file = fopen("$dir/backgammon_stats.txt", "w") ?: return
        bytes.usePinned { fwrite(it.addressOf(0), 1u, bytes.size.toULong(), file) }
        fclose(file)
    }

    /** Rolls and moves on both sides, a refused drop, a hit, an entry, a blocked roll, bear-offs and a gammon. */
    private fun gameTimeline(): List<Pair<Double, SfxName>> {
        var roll = 0
        var move = 0
        val events = mutableListOf<Pair<Double, SfxName>>()
        fun roll(at: Double) { events += at to BackgammonAudio.rollVariant(roll++) }
        fun move(at: Double) { events += at to BackgammonAudio.moveVariant(move++) }
        roll(0.8); events += 2.0 to BackgammonAudio.Select; move(2.4); events += 3.0 to BackgammonAudio.Select; move(3.4)
        roll(5.0); move(6.2); move(6.9)
        roll(8.4); events += 9.4 to BackgammonAudio.Select; events += 9.8 to BackgammonAudio.Illegal
        events += 10.4 to BackgammonAudio.Select; events += 10.8 to BackgammonAudio.Hit; move(11.6)
        roll(13.0); events += 14.0 to BackgammonAudio.Enter; move(14.7)
        roll(16.4); events += 17.4 to BackgammonAudio.NoMove
        roll(19.0); events += 20.0 to BackgammonAudio.BearOff; events += 20.8 to BackgammonAudio.BearOff
        roll(22.4); events += 23.4 to BackgammonAudio.BearOff
        events += 24.2 to BackgammonAudio.BearOff
        BackgammonAudio.win(BackgammonWinKind.GAMMON).forEach { events += 24.4 to it }
        events += 27.2 to BackgammonAudio.NewBest
        return events
    }

    private fun stats(label: String, pcm: AudioTestPcm): String {
        val mono = BackgammonAudioAnalysis.mono(pcm)
        return "$label peak=${pcm.peak} rms=${pcm.rms} audibleMs=${BackgammonAudioAnalysis.audibleMs(mono, RATE).roundToInt()} " +
            "centroid=${BackgammonAudioAnalysis.centroidHz(mono, RATE).roundToInt()} " +
            "rms60=${BackgammonAudioAnalysis.rms(mono, 0, minOf(mono.size, RATE * 60 / 1_000))} " +
            "maxStep=${BackgammonAudioAnalysis.maxStep(mono)}"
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
