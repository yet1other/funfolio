plugins {
    alias(libs.plugins.local.kotlin.multiplatform)
    alias(libs.plugins.local.compose.multiplatform)
    alias(libs.plugins.metro)
    alias(libs.plugins.mokoResources)
}

multiplatformResources {
    resourcesPackage.set("ge.yet.game.feature.catalog.generated.resources")
}

kotlin {
    android {
        androidResources.enable = true
    }

    sourceSets {
        commonMain.dependencies {
            api(projects.miniapp.compose)
            implementation(projects.core.common)
            implementation(projects.core.uikit)
            implementation(libs.bundles.decompose)
            implementation(libs.decompose.compose)
            implementation(libs.haze)
            implementation(libs.haze.blur)
            api(libs.moko.resources)
            implementation(libs.moko.resources.compose)
        }
        commonTest.dependencies {
            implementation(libs.bundles.testing)
            implementation(libs.compose.ui.test)
            implementation(libs.moko.resources.test)
        }
    }
}
