plugins {
    alias(libs.plugins.convention.kmp.library)
    alias(libs.plugins.convention.serialization)
    alias(libs.plugins.convention.koin)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.feature.publishers.domain)
            implementation(projects.core.network)
            // Add what else the repository reads: projects.core.database, projects.core.datastore.
        }
        commonTest.dependencies {
            implementation(projects.core.testing)
            implementation(projects.feature.publishers.testing)
        }
    }
}