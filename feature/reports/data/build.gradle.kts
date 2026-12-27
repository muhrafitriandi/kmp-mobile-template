plugins {
    alias(libs.plugins.convention.kmp.library)
    alias(libs.plugins.convention.serialization)
    alias(libs.plugins.convention.koin)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.feature.reports.domain)
            implementation(projects.core.datastore)
            // The stand-in backend fails like a real request when offline (ConnectivityObserver).
            implementation(projects.core.network)
        }
        commonTest.dependencies {
            implementation(projects.core.testing)
            implementation(projects.feature.reports.testing)
        }
    }
}