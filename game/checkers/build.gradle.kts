import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTargetWithSimulatorTests
import org.jetbrains.kotlin.gradle.plugin.mpp.NativeBuildType

plugins { id("funfolio.miniapp") }

kotlin {
    // Run the iOS tests from an optimized test binary: perft, the oracle check and
    // the engine timing tests measure the code as it ships, not the debug build.
    targets.withType<KotlinNativeTargetWithSimulatorTests>().configureEach {
        binaries.test(listOf(NativeBuildType.RELEASE))
        testRuns.named("test") {
            setExecutionSourceFrom(binaries.getTest(NativeBuildType.RELEASE))
        }
    }
}
