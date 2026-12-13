plugins {
    // cmp + serialization: the fake feature (testing/navigation) has routes and composable entries.
    alias(libs.plugins.convention.cmp.library)
    alias(libs.plugins.convention.serialization)
}

// Test-only module: only test source sets may depend on it (kmp-module-structure).
kotlin {
    sourceSets {
        // api: every test that uses these helpers also needs these types and libraries.
        commonMain.dependencies {
            api(projects.core.common)
            api(projects.core.network)
            api(projects.core.database)
            api(projects.core.datastore)
            api(projects.core.presentation)
            api(projects.core.navigation)
            api(libs.kotlinx.coroutines.test)
            api(libs.turbine)
            api(libs.kotest.assertions.core)
            api(libs.ktor.client.mock)
            api(libs.kermit)
            // ComposeUiTest, for enablePlatformAccessibilityChecks.
            api(libs.compose.ui.test)
        }
        androidMain.dependencies {
            // InstrumentationRegistry: the device-test Context for the in-memory Room builder.
            implementation(libs.androidx.test.runner)
            // Google's Accessibility Test Framework for Compose UI tests (ADR 0007).
            implementation(libs.androidx.compose.ui.test.accessibility)
            // SpecFiles / SpecParity: the design-system modules' host tests read docs/design-system/scripts/spec.js.
            api(libs.kotlinx.serialization.json)
        }
    }
}