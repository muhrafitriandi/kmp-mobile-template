plugins {
    alias(libs.plugins.convention.kmp.library)
    alias(libs.plugins.convention.koin)
    alias(libs.plugins.convention.environment)
    alias(libs.plugins.convention.android.device.test)
}

kotlin {
    android {
        // For the device tests: AndroidIntegrityChecksTest declares an accessibility service, which is configured in XML.
        androidResources.enable = true
    }
    sourceSets {
        commonMain.dependencies {
            api(projects.core.common)
            implementation(libs.cryptography.core)
        }
        androidMain.dependencies {
            implementation(libs.cryptography.provider.jdk)
        }
        iosMain.dependencies {
            implementation(libs.cryptography.provider.cryptokit)
        }
        commonTest.dependencies {
            implementation(projects.core.testing)
        }
        getByName("androidDeviceTest").dependencies {
            implementation(projects.core.testing)
        }
    }
}