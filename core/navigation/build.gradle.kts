plugins {
    alias(libs.plugins.convention.cmp.library)
    alias(libs.plugins.convention.serialization)
    alias(libs.plugins.convention.compose.ui.test)
}

kotlin {
    sourceSets.commonMain.dependencies {
        // api: NavKey, NavRoute's parent, and EntryProviderScope are part of this module's public API.
        api(libs.jetbrains.navigation3.ui)
        implementation(libs.jetbrains.lifecycle.viewmodel.navigation3)
        // The list + detail scene lays out its two panes (ListDetail).
        implementation(libs.compose.foundation)
        // api: NavigationHost takes a SerializersModule (routeSerializers).
        api(libs.kotlinx.serialization.json)
    }
    sourceSets.commonTest.dependencies {
        implementation(projects.core.testing)
    }
}