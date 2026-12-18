plugins {
    alias(libs.plugins.convention.kmp.library)
    alias(libs.plugins.convention.serialization)
    alias(libs.plugins.convention.koin)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.feature.articles.domain)
            implementation(projects.core.network)
            implementation(projects.core.database)
            // The periodic refresh (data/background).
            implementation(projects.core.background)
        }
        commonTest.dependencies {
            implementation(projects.core.testing)
            implementation(projects.feature.articles.testing)
        }
    }
}