plugins {
    alias(libs.plugins.convention.cmp.feature)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.feature.registration.domain)
            // The photo picker (ADR 0038).
            implementation(projects.core.platform)
            implementation(libs.compose.components.resources)
        }
        commonTest.dependencies {
            implementation(projects.core.testing)
            implementation(projects.feature.registration.testing)
        }
    }
}