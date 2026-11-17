import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTargetWithSimulatorTests
import org.jetbrains.kotlin.gradle.plugin.mpp.NativeBuildType

plugins { id("funfolio.miniapp") }

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.common)
            implementation(projects.core.uikit)
            implementation(libs.bundles.mvi)
        }

        commonTest.dependencies {
            implementation(libs.compose.ui.test)
        }
    }

    // Run the iOS tests from an optimized test binary: perft, the oracle check
    // and the engine timing tests measure the code as it ships, not the
    // unoptimized debug build.
    targets.withType<KotlinNativeTargetWithSimulatorTests>().configureEach {
        binaries.test(listOf(NativeBuildType.RELEASE))
        testRuns.named("test") {
            setExecutionSourceFrom(binaries.getTest(NativeBuildType.RELEASE))
        }
    }
}
