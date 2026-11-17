import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTargetWithSimulatorTests
import org.jetbrains.kotlin.gradle.plugin.mpp.NativeBuildType

plugins { id("funfolio.miniapp") }

kotlin {
    // Run the iOS tests from an optimized test binary: perft and the AI
    // think-time and cancellation tests measure the code as it ships, not the
    // unoptimized debug build (about 4x slower per search node).
    targets.withType<KotlinNativeTargetWithSimulatorTests>().configureEach {
        binaries.test(listOf(NativeBuildType.RELEASE))
        testRuns.named("test") {
            setExecutionSourceFrom(binaries.getTest(NativeBuildType.RELEASE))
        }
    }
}
