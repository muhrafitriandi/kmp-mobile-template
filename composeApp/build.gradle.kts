plugins {
    alias(libs.plugins.convention.cmp.application)
    alias(libs.plugins.convention.koin)
    alias(libs.plugins.convention.android.device.test)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            // Every module that contributes Koin definitions: the graph is checked here, where Koin starts.
            implementation(projects.core.common)
            implementation(projects.core.observability)
            implementation(projects.core.network)
            implementation(projects.core.security)
            implementation(projects.core.navigation)

            implementation(libs.bundles.compose.ui)
            implementation(libs.compose.material3)
            implementation(libs.compose.components.resources)
        }
        commonTest.dependencies {
            implementation(libs.kotlinx.coroutines.test)
        }
        getByName("androidDeviceTest").dependencies {
            implementation(libs.koin.android)
        }
    }
}