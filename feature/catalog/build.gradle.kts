plugins {
    alias(libs.plugins.local.kotlin.multiplatform)
    alias(libs.plugins.metro)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.miniapp.compose)
            implementation(libs.bundles.decompose)
        }
        commonTest.dependencies {
            implementation(libs.bundles.testing)
            implementation(libs.moko.resources.test)
        }
    }
}
