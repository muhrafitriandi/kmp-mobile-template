plugins {
    alias(libs.plugins.convention.cmp.feature)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.feature.settings.domain)
            implementation(libs.compose.components.resources)
            // AppInfo: the version and environment shown under "About".
        }
        commonTest.dependencies {
            implementation(projects.core.testing)
            implementation(projects.feature.settings.testing)
        }
    }
}