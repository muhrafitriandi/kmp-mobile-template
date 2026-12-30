plugins {
    alias(libs.plugins.convention.cmp.feature)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            // The question for the phone's owner (ADR 0046).
            implementation(projects.core.unlock)
            implementation(libs.compose.components.resources)
        }
        commonTest.dependencies {
            implementation(projects.core.testing)
        }
    }
}