plugins {
    alias(libs.plugins.convention.kmp.library)
}

// Test-only module: only test source sets may depend on it (kmp-module-structure).
kotlin {
    sourceSets {
        // api: every test that uses these helpers also needs these types and libraries.
        commonMain.dependencies {
            api(projects.core.common)
            api(projects.core.network)
            api(projects.core.database)
            api(libs.kotlinx.coroutines.test)
            api(libs.turbine)
            api(libs.kotest.assertions.core)
            api(libs.ktor.client.mock)
            api(libs.kermit)
        }
        androidMain.dependencies {
            // InstrumentationRegistry: the device-test Context for the in-memory Room builder.
            implementation(libs.androidx.test.runner)
        }
    }
}