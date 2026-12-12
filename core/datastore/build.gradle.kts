plugins {
    alias(libs.plugins.convention.kmp.library)
    alias(libs.plugins.convention.serialization)
    alias(libs.plugins.convention.koin)
    alias(libs.plugins.convention.android.device.test)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.core.common)
            // api: DataStore, OkioSerializer and okio types are part of this module's public API.
            api(libs.datastore.core.okio)
        }
        commonTest.dependencies {
            implementation(projects.core.testing)
        }
    }
}