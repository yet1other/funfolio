package ge.yet.game.poker.audio

import ge.yet.game.miniapp.audio.SfxName
import ge.yet.game.miniapp.audio.testing.AudioTestControlValue
import ge.yet.game.miniapp.audio.testing.AudioTestPcm
import ge.yet.game.miniapp.audio.testing.AudioTestRenderRequest
import ge.yet.game.miniapp.audio.testing.AudioTestSfxTrigger
import ge.yet.game.miniapp.audio.testing.ExperimentalMiniAppAudioTestingApi
import ge.yet.game.poker.domain.model.PokerSetup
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
class PokerAudioPreviewTest {
    @Test
    fun write_listening_previews_when_asked() {
        val dir = getenv("FUNFOLIO_AUDIO_PREVIEW_DIR")?.toKString() ?: return
        val report = StringBuilder()
        listOf(0f, 0.5f, 1f).forEach { tension ->
            val (pcm, took) = measureTimedValue { PokerAudioAnalysis.renderMusic(tension, seconds = 60.0, sampleRate = RATE) }
            write("$dir/poker_music_tension_${(tension * 100).roundToInt()}.wav", pcm)
            report.appendLine(stats("music@$tension", pcm) + " render60sMs=${took.inWholeMilliseconds}")
        }
        val (thinking, took) = measureTimedValue {
            PokerAudioAnalysis.renderMusic(1f, seconds = 60.0, sampleRate = RATE, presence = 0f)
        }
        write("$dir/poker_music_tension_100_presence_0.wav", thinking)
        report.appendLine(stats("music@1.0,presence0", thinking) + " render60sMs=${took.inWholeMilliseconds}")
        val acting = PokerAudioAnalysis.renderMusic(0.5f, seconds = 30.0, sampleRate = RATE, backdrop = 0f)
        report.appendLine(stats("music@0.5,backdrop0", acting))
        PokerAudio.allSfx.forEach { name ->
            val pcm = PokerAudioAnalysis.renderSfx(name, seconds = 3.0, sampleRate = RATE)
            write("$dir/poker_sfx_${name.value}.wav", pcm)
            report.appendLine(stats(name.value, pcm) + " clicks=${PokerAudioAnalysis.clickTimesMs(PokerAudioAnalysis.mono(pcm), RATE)}")
        }
        val deals = PokerAudioAnalysis.render(
            AudioTestRenderRequest(
                sampleRate = RATE,
                frameCount = RATE * 3,
                includeMusic = false,
                sfxTriggers = List(16) { AudioTestSfxTrigger(PokerAudio.dealVariant(it), RATE * 60 / 1_000 * it + RATE * (it / 8)) },
            ),
        )
        write("$dir/poker_deals_in_sequence.wav", deals)
        val mix = PokerAudioAnalysis.render(
            AudioTestRenderRequest(
                sampleRate = RATE,
                frameCount = RATE * 30,
                controls = listOf(AudioTestControlValue(PokerAudio.Tension, 0.4f)),
                sfxTriggers = gameTimeline().map { (seconds, name) -> AudioTestSfxTrigger(name, (seconds * RATE).toInt()) },
            ),
        )
        write("$dir/poker_game_mix_30s.wav", mix)
        report.appendLine(stats("game_mix", mix))
        val bytes = report.toString().encodeToByteArray()
        val file = fopen("$dir/poker_stats.txt", "w") ?: return
        bytes.usePinned { fwrite(it.addressOf(0), 1u, bytes.size.toULong(), file) }
        fclose(file)
    }

    /** Two hands at a table of four: deals, a call, a raise, folds, the flop, turn and river, pots, then an all-in and the table. */
    private fun gameTimeline(): List<Pair<Double, SfxName>> {
        var deals = 0
        var folds = 0
        var flips = 0
        var chips = 0
        val events = mutableListOf<Pair<Double, SfxName>>()
        val bb = PokerSetup.BIG_BLIND
        fun deal(at: Double) = repeat(8) { events += at + 0.06 * it to PokerAudio.dealVariant(deals++) }
        fun flip(at: Double, cards: Int) = repeat(cards) { events += at + 0.08 * it to PokerAudio.flipVariant(flips++) }
        fun call(at: Double, amount: Int) { events += at to PokerAudio.chips(amount, chips++) }
        fun raise(at: Double, amount: Int) { events += at to PokerAudio.raise(amount, chips++) }
        fun fold(at: Double) { events += at to PokerAudio.foldVariant(folds++) }
        deal(1.0)
        call(2.6, bb); raise(3.8, bb * 4); fold(5.0); call(6.4, bb * 3)
        events += 7.6 to PokerAudio.InvalidRaise
        call(8.4, bb * 3)
        flip(9.4, 3)
        events += 10.8 to PokerAudio.Check; call(11.9, bb * 6); fold(13.0); call(14.4, bb * 6)
        flip(15.4, 1)
        events += 16.6 to PokerAudio.Check; events += 17.6 to PokerAudio.Check
        flip(18.4, 1)
        raise(19.6, bb * 20); call(21.0, bb * 20)
        events += 22.2 to PokerAudio.PotToYou
        deal(24.4)
        events += 25.8 to PokerAudio.AllIn; fold(27.0)
        events += 28.0 to PokerAudio.PotToAi
        return events
    }

    private fun stats(label: String, pcm: AudioTestPcm): String {
        val mono = PokerAudioAnalysis.mono(pcm)
        return "$label peak=${pcm.peak} rms=${pcm.rms} audibleMs=${PokerAudioAnalysis.audibleMs(mono, RATE).roundToInt()} " +
            "centroid=${PokerAudioAnalysis.centroidHz(mono, RATE).roundToInt()} " +
            "rms60=${PokerAudioAnalysis.rms(mono, 0, minOf(mono.size, RATE * 60 / 1_000))} " +
            "maxStep=${PokerAudioAnalysis.maxStep(mono)}"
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
