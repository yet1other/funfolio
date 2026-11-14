plugins {
    alias(libs.plugins.local.kotlin.multiplatform)
    alias(libs.plugins.local.compose.multiplatform)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.miniapp.api)
            api(projects.miniapp.audio)
            api(libs.compose.runtime)
            api(libs.compose.material3)
            api(libs.compose.ui)
            api(libs.moko.resources)
            api(libs.decompose)
        }
        commonTest.dependencies {
            implementation(libs.moko.resources.test)
        }
    }
}
