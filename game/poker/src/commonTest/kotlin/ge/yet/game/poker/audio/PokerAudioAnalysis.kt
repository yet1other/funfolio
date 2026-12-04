package ge.yet.game.poker.audio

import ge.yet.game.miniapp.audio.SfxName
import ge.yet.game.miniapp.audio.testing.AudioTestControlValue
import ge.yet.game.miniapp.audio.testing.AudioTestPcm
import ge.yet.game.miniapp.audio.testing.AudioTestRenderRequest
import ge.yet.game.miniapp.audio.testing.AudioTestRenderResult
import ge.yet.game.miniapp.audio.testing.AudioTestSfxTrigger
import ge.yet.game.miniapp.audio.testing.ExperimentalMiniAppAudioTestingApi
import ge.yet.game.miniapp.audio.testing.MiniAppAudioTestRenderer
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.test.assertIs

/** Offline rendering and the acoustic measures the Poker audio tests assert on. */
@OptIn(ExperimentalMiniAppAudioTestingApi::class)
internal object PokerAudioAnalysis {
    const val SAMPLE_RATE = 24_000

    fun renderSfx(name: SfxName, seconds: Double = 2.0, sampleRate: Int = SAMPLE_RATE): AudioTestPcm = render(
        AudioTestRenderRequest(
            sampleRate = sampleRate,
            frameCount = (sampleRate * seconds).toInt(),
            includeMusic = false,
            sfxTriggers = listOf(AudioTestSfxTrigger(name, frameOffset = 0)),
        ),
    )

    fun renderMusic(
        tension: Float,
        seconds: Double,
        sampleRate: Int = SAMPLE_RATE,
        presence: Float = 1f,
        backdrop: Float = 1f,
    ): AudioTestPcm = render(
        AudioTestRenderRequest(
            sampleRate = sampleRate,
            frameCount = (sampleRate * seconds).toInt(),
            controls = listOf(
                AudioTestControlValue(PokerAudio.Tension, tension),
                AudioTestControlValue(PokerAudio.Presence, presence),
                AudioTestControlValue(PokerAudio.Backdrop, backdrop),
            ),
        ),
    )

    fun render(request: AudioTestRenderRequest): AudioTestPcm =
        assertIs<AudioTestRenderResult.Success>(MiniAppAudioTestRenderer.render(PokerProgram, request)).pcm

    fun mono(pcm: AudioTestPcm): FloatArray {
        val left = pcm.left
        val right = pcm.right
        return FloatArray(left.size) { (left[it] + right[it]) * 0.5f }
    }

    fun peak(samples: FloatArray): Float = samples.maxOf { abs(it) }

    fun rms(samples: FloatArray, from: Int = 0, to: Int = samples.size): Double {
        var sum = 0.0
        for (index in from until to) sum += samples[index].toDouble() * samples[index]
        return sqrt(sum / (to - from).coerceAtLeast(1))
    }

    /** The largest sample-to-sample jump: a hard-cut note or a click shows up here. */
    fun maxStep(samples: FloatArray): Float {
        var largest = 0f
        for (index in 1 until samples.size) largest = maxOf(largest, abs(samples[index] - samples[index - 1]))
        return largest
    }

    /**
     * Times (ms) of distinct clicks: local maxima of a [windowMs] RMS envelope above
     * [floor] of its loudest point, at least [gapMs] apart.
     */
    fun clickTimesMs(samples: FloatArray, sampleRate: Int, windowMs: Int = 4, floor: Float = 0.35f, gapMs: Int = 30): List<Int> {
        val window = sampleRate * windowMs / 1_000
        val envelope = FloatArray(samples.size)
        var sum = 0.0
        for (index in samples.indices) {
            sum += samples[index].toDouble() * samples[index]
            if (index >= window) sum -= samples[index - window].toDouble() * samples[index - window]
            envelope[index] = sqrt(maxOf(sum, 0.0) / window).toFloat()
        }
        val loudest = envelope.max()
        val gap = sampleRate * gapMs / 1_000
        val clicks = mutableListOf<Int>()
        var last = -gap
        for (index in window until envelope.size - window) {
            val value = envelope[index]
            if (value < floor * loudest || index - last < gap) continue
            var isPeak = true
            for (other in index - window..index + window) if (envelope[other] > value) { isPeak = false; break }
            if (isPeak) { clicks += index * 1_000 / sampleRate; last = index }
        }
        return clicks
    }

    /** Milliseconds until the last sample above [threshold]. */
    fun audibleMs(samples: FloatArray, sampleRate: Int, threshold: Float = 0.002f): Double {
        val last = samples.indexOfLast { abs(it) > threshold }
        return if (last < 0) 0.0 else last * 1_000.0 / sampleRate
    }

    /** The Hann-windowed DFT magnitude at [hz] over [size] samples from [from]: how much of one pitch is sounding. */
    fun magnitudeAt(samples: FloatArray, sampleRate: Int, hz: Double, from: Int, size: Int = 4_096): Double {
        var re = 0.0
        var im = 0.0
        val step = 2.0 * PI * hz / sampleRate
        for (index in 0 until size) {
            val sample = samples.getOrElse(from + index) { 0f } * (0.5 - 0.5 * cos(2.0 * PI * index / (size - 1)))
            re += sample * cos(step * index)
            im -= sample * sin(step * index)
        }
        return sqrt(re * re + im * im)
    }

    /** The magnitude-weighted mean frequency of a Hann-windowed DFT of [size] samples from [from]. */
    fun centroidHz(samples: FloatArray, sampleRate: Int, from: Int = 0, size: Int = 2_048): Double {
        val window = DoubleArray(size) { index ->
            val sample = samples.getOrElse(from + index) { 0f }.toDouble()
            sample * (0.5 - 0.5 * cos(2.0 * PI * index / (size - 1)))
        }
        var weighted = 0.0
        var total = 0.0
        for (bin in 1 until size / 2) {
            var re = 0.0
            var im = 0.0
            val step = 2.0 * PI * bin / size
            for (index in 0 until size) {
                re += window[index] * cos(step * index)
                im -= window[index] * sin(step * index)
            }
            val magnitude = sqrt(re * re + im * im)
            weighted += magnitude * bin * sampleRate / size
            total += magnitude
        }
        return if (total == 0.0) 0.0 else weighted / total
    }
}
