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
            // SheetHost shows a picture from a URL.
            implementation(libs.coil.compose)
            implementation(libs.coil.network.ktor3)
            // UnsavedChangesGuard catches system back and the iOS swipe in common code.
            implementation(libs.jetbrains.navigationevent.compose)
        }
        commonTest.dependencies {
            implementation(projects.core.testing)
        }
    }
}