plugins {
    alias(libs.plugins.convention.kmp.library)
    alias(libs.plugins.convention.serialization)
    alias(libs.plugins.convention.koin)
    alias(libs.plugins.convention.android.device.test)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            // api: Result and DataError are in this module's API (toTaskOutcome, ScheduleError).
            api(projects.core.common)
            // Logger and CrashReporter for the runner (ADR 0021).
            implementation(projects.core.observability)
            // The iOS task queue's file (ADR 0021).
            implementation(projects.core.datastore)
        }
        androidMain.dependencies {
            // ADR 0017: WorkManager only here, behind BackgroundScheduler.
            implementation(libs.androidx.work.runtime)
        }
        commonTest.dependencies {
            implementation(projects.core.testing)
        }
        getByName("androidDeviceTest").dependencies {
            implementation(projects.core.testing)
            // TestDriver and the synchronous test WorkManager (ADR 0017, under ADR 0007).
            implementation(libs.androidx.work.testing)
        }
    }
}