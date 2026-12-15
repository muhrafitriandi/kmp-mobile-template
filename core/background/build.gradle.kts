plugins {
    alias(libs.plugins.convention.kmp.library)
    alias(libs.plugins.convention.serialization)
    alias(libs.plugins.convention.koin)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            // api: Result and DataError are in this module's API (toTaskOutcome, ScheduleError).
            api(projects.core.common)
            // Logger and CrashReporter for the runner (ADR 0021).
            implementation(projects.core.observability)
        }
        commonTest.dependencies {
            implementation(projects.core.testing)
        }
    }
}