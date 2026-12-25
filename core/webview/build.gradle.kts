plugins {
    alias(libs.plugins.convention.cmp.library)
    alias(libs.plugins.convention.serialization)
    alias(libs.plugins.convention.koin)
    alias(libs.plugins.convention.environment)
    alias(libs.plugins.convention.compose.ui.test)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            // api: Result and Error are in this module's API (WebSites.address).
            api(projects.core.common)
            implementation(libs.bundles.compose.ui)
            // Back goes to the page before, in common code.
            implementation(libs.jetbrains.navigationevent.compose)
        }
        androidMain.dependencies {
            // addWebMessageListener: messages only from the allowed sites. The platform's own interface answers to any page.
            implementation(libs.androidx.webkit)
        }
        commonTest.dependencies {
            implementation(projects.core.testing)
        }
        getByName("androidDeviceTest").dependencies {
            implementation(projects.core.testing)
        }
    }
}