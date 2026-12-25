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
            // Article images.
            implementation(libs.coil.compose)
        }
        commonTest.dependencies {
            implementation(projects.core.testing)
            implementation(projects.feature.articles.testing)
        }
    }
}