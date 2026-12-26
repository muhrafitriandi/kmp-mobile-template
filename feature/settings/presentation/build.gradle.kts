plugins {
    alias(libs.plugins.convention.cmp.feature)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.feature.settings.domain)
            implementation(libs.compose.components.resources)
            // The system's page for the app's language (ExternalActions, ADR 0039).
            implementation(projects.core.platform)
            // AppInfo: the version and environment shown under "About".
        }
        commonTest.dependencies {
            implementation(projects.core.testing)
            implementation(projects.feature.settings.testing)
        }
    }
}