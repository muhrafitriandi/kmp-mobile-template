plugins {
    alias(libs.plugins.convention.cmp.feature)
    // The messages between the feedback page and the app are JSON.
    alias(libs.plugins.convention.serialization)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            // WebPage, WebSites and the bridge (ADR 0035).
            implementation(projects.core.webview)
            // A link that leaves the site opens in the browser.
            implementation(projects.core.platform)
            implementation(libs.compose.components.resources)
        }
        commonTest.dependencies {
            implementation(projects.core.testing)
        }
    }
}