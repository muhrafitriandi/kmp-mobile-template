plugins {
    alias(libs.plugins.convention.cmp.library)
}

kotlin {
    sourceSets {
        // api: the types below appear in this module's public API (MviViewModel, UiText).
        commonMain.dependencies {
            api(projects.core.common)
            api(libs.jetbrains.lifecycle.viewmodel.compose)
            api(libs.jetbrains.lifecycle.runtime.compose)
            api(libs.compose.components.resources)
        }
        commonTest.dependencies {
            implementation(projects.core.testing)
        }
    }
}