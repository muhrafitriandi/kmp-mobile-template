plugins {
    alias(libs.plugins.convention.cmp.feature)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.feature.backgroundtasks.domain)
            // "Settings" on a refusal the user can fix there (ExternalActions, ADR 0022).
            implementation(projects.core.platform)
            implementation(libs.compose.components.resources)
        }
        commonTest.dependencies {
            implementation(projects.core.testing)
            implementation(projects.feature.backgroundtasks.testing)
        }
    }
}