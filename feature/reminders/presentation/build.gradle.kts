plugins {
    alias(libs.plugins.convention.cmp.feature)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            // The question and the notification (ADR 0045).
            implementation(projects.core.notification)
            // The app's settings, where the user can take back a no.
            implementation(projects.core.platform)
            implementation(libs.compose.components.resources)
        }
        commonTest.dependencies {
            implementation(projects.core.testing)
        }
    }
}