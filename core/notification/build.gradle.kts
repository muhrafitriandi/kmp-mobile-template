plugins {
    alias(libs.plugins.convention.cmp.library)
    alias(libs.plugins.convention.serialization)
    alias(libs.plugins.convention.koin)
    alias(libs.plugins.convention.compose.ui.test)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            // api: Result and Error are in this module's API (Notifications).
            api(projects.core.common)
        }
        androidMain.dependencies {
            // The permission's question, which returns its answer also after the app was ended.
            implementation(libs.androidx.activity.compose)
            // Keeps a scheduled notification until its time (ADR 0045).
            implementation(projects.core.background)
        }
        commonTest.dependencies {
            implementation(projects.core.testing)
        }
        getByName("androidDeviceTest").dependencies {
            implementation(projects.core.testing)
        }
    }
}