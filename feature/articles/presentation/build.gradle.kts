plugins {
    alias(libs.plugins.convention.cmp.feature)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.feature.articles.domain)
            // Open the article on its site and share it (ExternalActions, ADR 0022).
            implementation(projects.core.platform)
            implementation(libs.compose.components.resources)
            // Article images; the Ktor fetcher uses its own client (no app headers go to image hosts).
            implementation(libs.coil.compose)
            implementation(libs.coil.network.ktor3)
        }
        commonTest.dependencies {
            implementation(projects.core.testing)
            implementation(projects.feature.articles.testing)
        }
    }
}