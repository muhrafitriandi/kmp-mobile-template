plugins {
    alias(libs.plugins.convention.kmp.library)
    alias(libs.plugins.convention.serialization)
    alias(libs.plugins.convention.koin)
    alias(libs.plugins.convention.android.device.test)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.feature.registration.domain)
            implementation(projects.core.datastore)
            // The stand-in backend fails like a real request when offline (ConnectivityObserver).
            implementation(projects.core.network)
            // The offline save's send (data/background).
            implementation(projects.core.background)
        }
        commonTest.dependencies {
            implementation(projects.core.testing)
            implementation(projects.feature.registration.testing)
        }
    }
}