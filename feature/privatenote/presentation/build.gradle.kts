plugins {
    alias(libs.plugins.convention.cmp.feature)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            // The question for the phone's owner (ADR 0046).
            implementation(projects.core.unlock)
            // The settings page where a screen lock is set.
            implementation(projects.core.platform)
            implementation(libs.compose.components.resources)
        }
        commonTest.dependencies {
            implementation(projects.core.testing)
        }
    }
}