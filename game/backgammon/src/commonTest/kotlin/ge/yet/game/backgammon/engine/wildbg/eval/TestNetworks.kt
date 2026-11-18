package ge.yet.game.backgammon.engine.wildbg.eval

import ge.yet.game.backgammon.engine.MlpEvaluator
import ge.yet.game.backgammon.engine.MlpNetwork

/** The two shipped weight files, read the way the platform reads them (iOS: the moko bundle). */
internal expect fun testContactBytes(): ByteArray

internal expect fun testRaceBytes(): ByteArray

/** wildbg's `CompositeEvaluator::default_tests()`, over the converted CC0 networks. */
internal object TestNetworks {
    val contactNetwork: MlpNetwork by lazy { MlpNetwork.parse(testContactBytes()) }
    val raceNetwork: MlpNetwork by lazy { MlpNetwork.parse(testRaceBytes()) }

    fun contact(): MlpEvaluator<ContactInputsGen> = MlpEvaluator(contactNetwork, ContactInputsGen())
    fun race(): MlpEvaluator<RaceInputsGen> = MlpEvaluator(raceNetwork, RaceInputsGen())
    fun composite(): CompositeEvaluator = CompositeEvaluator(contact(), race())
}

/** Rust's `f32::to_string`: whole numbers print without a fraction. */
internal fun rustFloat(value: Float): String =
    if (value == kotlin.math.floor(value)) value.toInt().toString() else value.toString()
