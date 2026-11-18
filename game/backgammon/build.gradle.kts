plugins { alias(libs.plugins.miniapp) }

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.common)
            implementation(libs.bundles.mvi)
        }
    }
}
