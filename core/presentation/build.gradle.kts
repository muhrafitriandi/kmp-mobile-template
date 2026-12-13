plugins {
    alias(libs.plugins.convention.cmp.library)
    alias(libs.plugins.convention.compose.ui.test)
}

kotlin {
    sourceSets {
        // api: the types below appear in this module's public API (MviViewModel, UiText).
        commonMain.dependencies {
            api(projects.core.common)
            api(libs.jetbrains.lifecycle.viewmodel.compose)
            api(libs.jetbrains.lifecycle.runtime.compose)
            api(libs.compose.components.resources)
            // StatefulContent and PagedLazyColumn draw only design-system components (ADR 0011); Appearance names its ThemeMode.
            api(projects.core.designsystem)
        }
        commonTest.dependencies {
            implementation(projects.core.testing)
        }
    }
}