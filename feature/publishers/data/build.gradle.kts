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
            implementation(projects.core.database)
        }
        commonTest.dependencies {
            implementation(projects.core.testing)
            implementation(projects.feature.publishers.testing)
        }
    }
}