plugins {
    alias(libs.plugins.convention.cmp.library)
    alias(libs.plugins.convention.compose.ui.test)
}

kotlin {
    sourceSets {
        androidMain.dependencies {
            // The system's question on every Android version (ADR 0046). It brings its permission along.
            implementation(libs.androidx.biometric.compose)
        }
        commonTest.dependencies {
            implementation(projects.core.testing)
        }
    }
}