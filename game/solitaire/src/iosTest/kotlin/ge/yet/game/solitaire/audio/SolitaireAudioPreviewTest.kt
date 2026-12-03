package ge.yet.game.solitaire.audio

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
class SolitaireAudioPreviewTest {
    @Test
    fun write_listening_previews_when_asked() {
        val dir = getenv("FUNFOLIO_AUDIO_PREVIEW_DIR")?.toKString() ?: return
        val report = StringBuilder()
        listOf(0f, 0.5f, 1f).forEach { tension ->
            val (pcm, took) = measureTimedValue { SolitaireAudioAnalysis.renderMusic(tension, seconds = 60.0, sampleRate = RATE) }
            write("$dir/solitaire_music_tension_${(tension * 100).roundToInt()}.wav", pcm)
            report.appendLine(stats("music@$tension", pcm) + " render60sMs=${took.inWholeMilliseconds}")
        }
        SolitaireAudio.allSfx.forEach { name ->
            val pcm = SolitaireAudioAnalysis.renderSfx(name, seconds = 3.0, sampleRate = RATE)
            write("$dir/solitaire_sfx_${name.value}.wav", pcm)
            report.appendLine(stats(name.value, pcm) + " clicks=${SolitaireAudioAnalysis.clickTimesMs(SolitaireAudioAnalysis.mono(pcm), RATE)}")
        }
        write("$dir/solitaire_variants_stock_turns.wav", inSequence(List(8) { SolitaireAudio.stockTurnVariant(it) }, gapMs = 450))
        write("$dir/solitaire_variants_moves.wav", inSequence(List(8) { SolitaireAudio.moveVariant(it) }, gapMs = 550))
        write("$dir/solitaire_finish_steps.wav", inSequence(List(16) { SolitaireAudio.finishStep(it) }, gapMs = 80))
        write("$dir/solitaire_new_deal_full.wav", inSequence(listOf(SolitaireAudio.NewDeal, SolitaireAudio.DealFlicks), gapMs = 430))
        val mix = SolitaireAudioAnalysis.render(
            AudioTestRenderRequest(
                sampleRate = RATE,
                frameCount = RATE * 30,
                controls = listOf(AudioTestControlValue(SolitaireAudio.Tension, 0.6f)),
                sfxTriggers = gameTimeline().map { (seconds, name) -> AudioTestSfxTrigger(name, (seconds * RATE).toInt()) },
            ),
        )
        write("$dir/solitaire_game_mix_30s.wav", mix)
        report.appendLine(stats("game_mix", mix))
        val bytes = report.toString().encodeToByteArray()
        val file = fopen("$dir/solitaire_stats.txt", "w") ?: return
        bytes.usePinned { fwrite(it.addressOf(0), 1u, bytes.size.toULong(), file) }
        fclose(file)
    }

    private fun inSequence(names: List<SfxName>, gapMs: Int): AudioTestPcm = SolitaireAudioAnalysis.render(
        AudioTestRenderRequest(
            sampleRate = RATE,
            frameCount = RATE * gapMs * names.size / 1_000 + RATE * 3,
            includeMusic = false,
            sfxTriggers = names.mapIndexed { index, name -> AudioTestSfxTrigger(name, RATE * gapMs * index / 1_000) },
        ),
    )

    /**
     * A late game: a deal, stock turns, moves, reveals, a refusal, a recycle, foundations and a
     * suit, then the automatic finish (40 cards, 80 ms apart, a chime on each King) and the win.
     * The music stays at 0.6 here; in the game the adapter fades it to 1 as the finish starts.
     */
    private fun gameTimeline(): List<Pair<Double, SfxName>> {
        var turn = 0
        var move = 0
        val events = mutableListOf<Pair<Double, SfxName>>()
        fun turn(at: Double) { events += at to SolitaireAudio.stockTurnVariant(turn++) }
        fun move(at: Double) { events += at to SolitaireAudio.moveVariant(move++) }
        events += 0.5 to SolitaireAudio.NewDeal; events += 0.93 to SolitaireAudio.DealFlicks
        move(2.4); events += 2.5 to SolitaireAudio.Reveal; turn(3.6); turn(4.4); move(5.3)
        events += 6.4 to SolitaireAudio.Foundation; move(7.5); events += 7.6 to SolitaireAudio.Reveal
        events += 8.7 to SolitaireAudio.Refused; turn(9.6); turn(10.2); turn(10.8); events += 11.6 to SolitaireAudio.Recycle
        turn(12.5); move(13.4); events += 14.3 to SolitaireAudio.Foundation; events += 15.1 to SolitaireAudio.Foundation
        move(16.0); events += 16.1 to SolitaireAudio.Reveal; events += 17.2 to SolitaireAudio.Foundation
        events += 17.2 to SolitaireAudio.SuitComplete
        val finishStart = 18.5
        repeat(40) { index ->
            val at = finishStart + 0.08 * (index + 1)
            events += at to SolitaireAudio.finishStep(index)
            if (index % 13 == 9) events += at to SolitaireAudio.SuitComplete
        }
        events += finishStart + 0.08 * 41 to SolitaireAudio.Win
        return events
    }

    private fun stats(label: String, pcm: AudioTestPcm): String {
        val mono = SolitaireAudioAnalysis.mono(pcm)
        return "$label peak=${pcm.peak} rms=${pcm.rms} audibleMs=${SolitaireAudioAnalysis.audibleMs(mono, RATE).roundToInt()} " +
            "centroid=${SolitaireAudioAnalysis.centroidHz(mono, RATE).roundToInt()} " +
            "rms60=${SolitaireAudioAnalysis.rms(mono, 0, minOf(mono.size, RATE * 60 / 1_000))} " +
            "maxStep=${SolitaireAudioAnalysis.maxStep(mono)}"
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
