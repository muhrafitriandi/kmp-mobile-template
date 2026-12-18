plugins {
    alias(libs.plugins.convention.kmp.library)
    alias(libs.plugins.convention.serialization)
    alias(libs.plugins.convention.koin)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.feature.backgroundtasks.domain)
            implementation(projects.core.database)
            implementation(projects.core.background)
        }
        commonTest.dependencies {
            implementation(projects.core.testing)
            // CrashReporter, for the real task runner in the repository test.
            implementation(projects.core.observability)
            implementation(projects.feature.backgroundtasks.testing)
        }
    }
}