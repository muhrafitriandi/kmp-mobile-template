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
        }
        commonTest.dependencies {
            implementation(projects.core.testing)
            implementation(projects.feature.registration.testing)
        }
    }
}