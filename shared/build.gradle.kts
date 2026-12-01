plugins {
    alias(libs.plugins.convention.cmp.application)
    alias(libs.plugins.convention.android.device.test)
}

kotlin {
    sourceSets.commonMain.dependencies {
        implementation(libs.bundles.compose.ui)
        implementation(libs.compose.material3)
        implementation(libs.compose.components.resources)
        implementation(libs.jetbrains.lifecycle.viewmodel.compose)
        implementation(libs.jetbrains.lifecycle.runtime.compose)
    }
}