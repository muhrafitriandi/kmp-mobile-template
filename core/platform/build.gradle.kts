plugins {
    alias(libs.plugins.convention.cmp.library)
    alias(libs.plugins.convention.serialization)
    alias(libs.plugins.convention.koin)
    alias(libs.plugins.convention.android.device.test)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            // api: Result and Error are in this module's API (ExternalActionError).
            api(projects.core.common)
            // Copies a picked file in small pieces, on both platforms.
            implementation(libs.kotlinx.io.core)
        }
        androidMain.dependencies {
            // The chosen language before Android 13, which has no place for it (ADR 0040).
            implementation(projects.core.datastore)
            // The system's file pickers, which return their result also after the app was ended (ADR 0038).
            implementation(libs.androidx.activity.compose)
        }
        commonTest.dependencies {
            implementation(projects.core.testing)
        }
        getByName("androidDeviceTest").dependencies {
            implementation(projects.core.testing)
        }
    }
}