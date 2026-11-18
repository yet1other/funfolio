package ge.yet.game.backgammon.engine

import ge.yet.game.backgammon.engine.wildbg.O_BAR
import ge.yet.game.backgammon.engine.wildbg.Position
import ge.yet.game.backgammon.engine.wildbg.STARTING
import ge.yet.game.backgammon.engine.wildbg.X_BAR
import ge.yet.game.backgammon.engine.wildbg.eval.TestNetworks
import ge.yet.game.backgammon.engine.wildbg.pos
import ge.yet.game.backgammon.engine.wildbg.positionId
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Golden test: our [MlpEvaluator] over the converted float16 weights against upstream wildbg.
 *
 * How the golden values were made (2026-11-18):
 * 1. Cloned https://github.com/carsten-wenderdel/wildbg at d000b0e3c9b143640636882a657f27e67c89361f.
 * 2. Replaced its `neural-nets/contact.onnx` and `neural-nets/race.onnx` with `data/0021/contact.onnx`
 *    and `data/0022/race.onnx` of wildbg-training at 3c9f2655bd7ca26e4991af24732004a2a425a061
 *    (the SHA-256 values in engine/wildbg/NOTICE).
 * 3. Added `crates/engine/examples/golden.rs`, which builds each position below with the upstream
 *    `pos!` macro, evaluates it with `CompositeEvaluator::try_default()` (tract-onnx 0.23.4) and prints
 *    the GnuBG position ID, the six probabilities and the equity with 7 decimals.
 * 4. Ran `cargo run --release -p engine --example golden` and copied the output here.
 *
 * Tolerances (task): equity within 0.005, each probability within 0.01.
 */
class MlpEvaluatorGoldenTest {
    private data class Golden(val name: String, val position: Position, val id: String, val probabilities: FloatArray, val equity: Float)

    private val goldens = listOf(
        Golden("start", STARTING, "4HPwATDgc/ABMA", floatArrayOf(0.3708836f, 0.1590946f, 0.0092203f, 0.3353573f, 0.1196502f, 0.0057939f), 0.1246940f),
        Golden(
            "contact1",
            pos(x = mapOf(24 to 2, 13 to 4, 11 to 1, 8 to 3, 6 to 5), o = mapOf(19 to 5, 17 to 3, 12 to 5, 1 to 2)),
            "4HPwATDgc+QBMA",
            floatArrayOf(0.3814113f, 0.1690817f, 0.0102788f, 0.3206890f, 0.1129751f, 0.0055640f),
            0.1870798f,
        ),
        Golden(
            "contact2",
            pos(x = mapOf(X_BAR to 1, 13 to 5, 8 to 3, 6 to 4, 5 to 2), o = mapOf(24 to 1, 19 to 5, 18 to 2, 17 to 3, 12 to 3, 1 to 1)),
            "wbeDAyCw5+ADQA",
            floatArrayOf(0.4165442f, 0.1283579f, 0.0055064f, 0.3387699f, 0.1079231f, 0.0028985f),
            0.1264679f,
        ),
        Golden(
            "contact3",
            pos(x = mapOf(20 to 2, 8 to 2, 6 to 4, 5 to 3, 4 to 2, 3 to 2), o = mapOf(23 to 2, 22 to 2, 21 to 2, 18 to 3, 12 to 3, 7 to 1, O_BAR to 2)),
            "tnHgIGBs9wwAAw",
            floatArrayOf(0.1543881f, 0.7352464f, 0.0233535f, 0.0719541f, 0.0144323f, 0.0006255f),
            1.5922459f,
        ),
        Golden(
            "race1",
            pos(x = mapOf(12 to 3, 9 to 4, 6 to 4, 4 to 4), o = mapOf(24 to 2, 20 to 5, 18 to 4, 15 to 4)),
            "w+fxAAB4Ho8DAA",
            floatArrayOf(0.3146282f, 0.0000000f, 0.0000000f, 0.6853715f, 0.0000003f, 0.0000000f),
            -0.3707438f,
        ),
        Golden(
            "race2",
            pos(x = mapOf(6 to 3, 5 to 3, 4 to 2, 3 to 2, 2 to 1), o = mapOf(23 to 2, 22 to 3, 21 to 3, 20 to 2)),
            "djcAANB2BwAAAA",
            floatArrayOf(0.2866914f, 0.0000000f, 0.0000000f, 0.7133085f, 0.0000001f, 0.0000000f),
            -0.4266172f,
        ),
        Golden(
            "race3",
            pos(x = mapOf(3 to 2, 2 to 2, 1 to 1), o = mapOf(24 to 1, 22 to 2, 21 to 2, 19 to 1)),
            "2QQAgDYAAAAAAA",
            floatArrayOf(0.9497411f, 0.0000001f, 0.0000000f, 0.0502588f, 0.0000000f, 0.0000000f),
            0.8994824f,
        ),
    )

    @Test
    fun theFloat16NetworksMatchUpstreamWildbg() {
        val evaluator = TestNetworks.composite()
        val report = StringBuilder()
        var worstEquity = 0f
        var worstProbability = 0f
        for (golden in goldens) {
            assertEquals(golden.id, golden.position.positionId(), "${golden.name}: same position as upstream")
            val p = evaluator.eval(golden.position)
            val actual = floatArrayOf(p.winNormal, p.winGammon, p.winBg, p.loseNormal, p.loseGammon, p.loseBg)
            val equityError = abs(p.equity() - golden.equity)
            val probabilityError = actual.indices.maxOf { abs(actual[it] - golden.probabilities[it]) }
            worstEquity = maxOf(worstEquity, equityError)
            worstProbability = maxOf(worstProbability, probabilityError)
            report.appendLine("${golden.name}: equity ${p.equity()} vs ${golden.equity} (Δ $equityError), max prob Δ $probabilityError")
        }
        println("MlpEvaluator golden: worst equity Δ $worstEquity, worst probability Δ $worstProbability\n$report")
        assertTrue(worstEquity <= 0.005f, report.toString())
        assertTrue(worstProbability <= 0.01f, report.toString())
    }

    @Test
    fun bothNetworkFilesAreFloat16WithTheExpectedShapes() {
        assertEquals(listOf(202, 300, 250, 200, 6), TestNetworks.contactNetwork.sizes.toList())
        assertEquals(MlpNetwork.Activation.HARD_SIGMOID, TestNetworks.contactNetwork.activation)
        assertEquals(listOf(186, 300, 250, 200, 6), TestNetworks.raceNetwork.sizes.toList())
        assertEquals(MlpNetwork.Activation.RELU, TestNetworks.raceNetwork.activation)
    }

    @Test
    fun aBatchEqualsSingleEvaluations() {
        val evaluator = MlpEvaluator(TestNetworks.contactNetwork, ge.yet.game.backgammon.engine.wildbg.eval.ContactInputsGen())
        val positions = goldens.take(4).map { it.position }
        val batch = evaluator.evalPositions(positions)
        for ((index, position) in positions.withIndex()) {
            val single = evaluator.eval(position)
            assertTrue(abs(single.equity() - batch[index].second.equity()) < 1e-5f)
        }
    }
}
