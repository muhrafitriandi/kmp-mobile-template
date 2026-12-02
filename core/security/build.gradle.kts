plugins {
    alias(libs.plugins.convention.kmp.library)
    alias(libs.plugins.convention.koin)
    alias(libs.plugins.convention.android.device.test)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.core.common)
        }
        commonTest.dependencies {
            implementation(projects.core.testing)
        }
        getByName("androidDeviceTest").dependencies {
            implementation(projects.core.testing)
        }
    }
}