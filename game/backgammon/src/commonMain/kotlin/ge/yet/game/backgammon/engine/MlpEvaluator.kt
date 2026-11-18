package ge.yet.game.backgammon.engine

import ge.yet.game.backgammon.engine.wildbg.Position
import ge.yet.game.backgammon.engine.wildbg.eval.BatchEvaluator
import ge.yet.game.backgammon.engine.wildbg.eval.CompositeEvaluator
import ge.yet.game.backgammon.engine.wildbg.eval.ContactInputsGen
import ge.yet.game.backgammon.engine.wildbg.eval.InputsGen
import ge.yet.game.backgammon.engine.wildbg.eval.Probabilities
import ge.yet.game.backgammon.engine.wildbg.eval.RaceInputsGen
import kotlin.math.exp

/**
 * Original replacement for wildbg's `onnx.rs` (the tract runtime is not ported): a plain
 * Kotlin forward pass over the converted CC0 networks.
 *
 * Gemm → activation, three times, then Gemm → softmax over the 6 outcomes. The activation
 * is HardSigmoid `max(0, min(1, x/6 + 0.5))` for the contact net and ReLU for the race net.
 * A batch of positions is evaluated as one matrix–matrix product per layer.
 */
internal class MlpNetwork(
    /** Inputs, three hidden widths, outputs. */
    val sizes: IntArray,
    val activation: Activation,
    /** Per layer: row-major `[out][in]` (the ONNX Gemm with transB = 1). */
    private val weights: Array<FloatArray>,
    private val biases: Array<FloatArray>,
) {
    enum class Activation { HARD_SIGMOID, RELU }

    init {
        require(sizes.size == LAYER_SIZES && sizes.last() == OUTPUTS) { "Expected 5 layer sizes ending in 6 outputs" }
        for (layer in 0 until sizes.size - 1) {
            require(weights[layer].size == sizes[layer] * sizes[layer + 1]) { "Layer $layer weights" }
            require(biases[layer].size == sizes[layer + 1]) { "Layer $layer bias" }
        }
    }

    val inputs: Int get() = sizes.first()

    /** The 6 softmax outputs per position for [batch] positions of [inputs] values each. */
    fun forward(input: FloatArray, batch: Int): FloatArray {
        require(input.size == batch * inputs) { "Expected $batch × $inputs inputs" }
        var current = input
        for (layer in 0 until sizes.size - 1) {
            val inSize = sizes[layer]
            val outSize = sizes[layer + 1]
            val next = gemm(current, batch, inSize, outSize, weights[layer], biases[layer])
            if (layer < sizes.size - 2) activate(next) else softmax(next, batch, outSize)
            current = next
        }
        return current
    }

    /** `out[b][o] = bias[o] + Σi in[b][i] · w[o][i]`; each weight row is reused across the whole batch. */
    private fun gemm(input: FloatArray, batch: Int, inSize: Int, outSize: Int, w: FloatArray, bias: FloatArray): FloatArray {
        val out = FloatArray(batch * outSize)
        for (o in 0 until outSize) {
            val row = o * inSize
            val b0 = bias[o]
            for (b in 0 until batch) {
                val base = b * inSize
                var s0 = 0f
                var s1 = 0f
                var s2 = 0f
                var s3 = 0f
                var i = 0
                while (i + 3 < inSize) {
                    s0 += input[base + i] * w[row + i]
                    s1 += input[base + i + 1] * w[row + i + 1]
                    s2 += input[base + i + 2] * w[row + i + 2]
                    s3 += input[base + i + 3] * w[row + i + 3]
                    i += 4
                }
                while (i < inSize) {
                    s0 += input[base + i] * w[row + i]
                    i++
                }
                out[b * outSize + o] = b0 + (s0 + s1) + (s2 + s3)
            }
        }
        return out
    }

    private fun activate(values: FloatArray) {
        when (activation) {
            Activation.HARD_SIGMOID -> for (i in values.indices) {
                values[i] = (values[i] / 6f + 0.5f).coerceIn(0f, 1f)
            }
            Activation.RELU -> for (i in values.indices) {
                if (values[i] < 0f) values[i] = 0f
            }
        }
    }

    private fun softmax(values: FloatArray, batch: Int, width: Int) {
        for (b in 0 until batch) {
            val base = b * width
            var max = Float.NEGATIVE_INFINITY
            for (i in 0 until width) max = maxOf(max, values[base + i])
            var sum = 0f
            for (i in 0 until width) {
                val e = exp(values[base + i] - max)
                values[base + i] = e
                sum += e
            }
            for (i in 0 until width) values[base + i] /= sum
        }
    }

    companion object {
        const val LAYER_SIZES = 5
        const val OUTPUTS = 6

        /**
         * Parses a weight file written by `game/backgammon/tools/convert_wildbg_nets.py`:
         * "BGNN", u16 version 1, u8 activation (1 HardSigmoid, 2 ReLU), u8 dtype (1 float16,
         * 2 float32), u16 count, u16 sizes, then per layer the `[out][in]` weights and the bias.
         */
        fun parse(bytes: ByteArray): MlpNetwork {
            val reader = LittleEndianReader(bytes)
            require(reader.ascii(4) == "BGNN") { "Not a backgammon network file" }
            require(reader.u16() == 1) { "Unknown network file version" }
            val activation = when (reader.u8()) {
                1 -> Activation.HARD_SIGMOID
                2 -> Activation.RELU
                else -> throw IllegalArgumentException("Unknown activation")
            }
            val dtype = reader.u8()
            require(dtype == 1 || dtype == 2) { "Unknown weight type" }
            val sizes = IntArray(reader.u16()) { reader.u16() }
            val layers = sizes.size - 1
            val weights = arrayOfNulls<FloatArray>(layers)
            val biases = arrayOfNulls<FloatArray>(layers)
            for (layer in 0 until layers) {
                weights[layer] = FloatArray(sizes[layer] * sizes[layer + 1]) { if (dtype == 1) reader.f16() else reader.f32() }
                biases[layer] = FloatArray(sizes[layer + 1]) { if (dtype == 1) reader.f16() else reader.f32() }
            }
            require(reader.atEnd) { "Trailing bytes in the network file" }
            return MlpNetwork(sizes, activation, weights.requireNoNulls(), biases.requireNoNulls())
        }
    }
}

/** wildbg's `OnnxEvaluator<T: InputsGen>`, re-done over [MlpNetwork]: one batched forward pass per call. */
internal class MlpEvaluator<T : InputsGen>(
    private val network: MlpNetwork,
    private val inputsGen: T,
) : BatchEvaluator {
    init {
        require(network.inputs == inputsGen.numInputs) { "The network expects ${network.inputs} inputs" }
    }

    override fun evalPositions(positions: List<Position>): List<Pair<Position, Probabilities>> {
        if (positions.isEmpty()) return emptyList()
        val outputs = network.forward(inputsGen.inputsForAll(positions), positions.size)
        return positions.mapIndexed { index, position ->
            val base = index * MlpNetwork.OUTPUTS
            position to Probabilities(
                winNormal = outputs[base],
                winGammon = outputs[base + 1],
                winBg = outputs[base + 2],
                loseNormal = outputs[base + 3],
                loseGammon = outputs[base + 4],
                loseBg = outputs[base + 5],
            )
        }
    }

    companion object {
        /** wildbg's composite (contact + race + game over) over the two converted networks. */
        fun composite(contact: ByteArray, race: ByteArray): CompositeEvaluator = CompositeEvaluator(
            contactEvaluator = MlpEvaluator(MlpNetwork.parse(contact), ContactInputsGen()),
            raceEvaluator = MlpEvaluator(MlpNetwork.parse(race), RaceInputsGen()),
        )
    }
}

private class LittleEndianReader(private val bytes: ByteArray) {
    private var position = 0

    val atEnd: Boolean get() = position == bytes.size

    fun u8(): Int = bytes[position++].toInt() and 0xFF

    fun u16(): Int = u8() or (u8() shl 8)

    fun ascii(length: Int): String = buildString { repeat(length) { append(u8().toChar()) } }

    fun f32(): Float = Float.fromBits(u16() or (u16() shl 16))

    /** IEEE 754 half precision to float. */
    fun f16(): Float {
        val half = u16()
        val sign = (half ushr 15) and 0x1
        val exponent = (half ushr 10) and 0x1F
        val mantissa = half and 0x3FF
        val bits = when {
            exponent == 0 && mantissa == 0 -> sign shl 31
            exponent == 0 -> {
                // Subnormal: normalise the mantissa.
                var e = -1
                var m = mantissa
                do {
                    e++
                    m = m shl 1
                } while (m and 0x400 == 0)
                (sign shl 31) or ((127 - 15 - e) shl 23) or ((m and 0x3FF) shl 13)
            }
            exponent == 0x1F -> (sign shl 31) or (0xFF shl 23) or (mantissa shl 13)
            else -> (sign shl 31) or ((exponent - 15 + 127) shl 23) or (mantissa shl 13)
        }
        return Float.fromBits(bits)
    }
}
