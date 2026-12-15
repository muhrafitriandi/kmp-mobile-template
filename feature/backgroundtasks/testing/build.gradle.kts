plugins {
    alias(libs.plugins.convention.kmp.library)
}

// Test-only module: only test source sets may depend on it (kmp-module-structure).
kotlin {
    sourceSets.commonMain.dependencies {
        api(projects.feature.backgroundtasks.domain)
    }
}