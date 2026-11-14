plugins {
    alias(libs.plugins.local.kotlin.multiplatform)
    alias(libs.plugins.local.compose.multiplatform)
}

kotlin {
    sourceSets.commonMain.dependencies {
        api(projects.miniapp.api)
        api(projects.miniapp.compose)
        api(projects.miniapp.metro)
        api(libs.decompose)
        api(libs.moko.resources)
        api(libs.kotlin.test)
    }
    sourceSets.commonTest.dependencies {
        implementation(libs.moko.resources.test)
    }
}
