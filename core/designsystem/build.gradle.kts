plugins {
    alias(libs.plugins.convention.cmp.library)
    alias(libs.plugins.convention.compose.ui.test)
    alias(libs.plugins.convention.spec.parity)
}

kotlin {
    sourceSets {
        // api: AppTheme, the components' parameter types (Painter, TextStyle, ButtonColors, LocalDate, …) and AppIcons' resources.
        commonMain.dependencies {
            api(libs.bundles.compose.ui)
            api(libs.compose.material3)
            api(libs.compose.components.resources)
            api(libs.kotlinx.datetime)
            // DeviceConfiguration (layout/) is built from WindowSizeClass and is part of the adaptive layouts' API.
            api(libs.compose.material3.adaptive)
            api(libs.jetbrains.window.core)
        }
        commonTest.dependencies {
            implementation(projects.core.testing)
        }
    }
}