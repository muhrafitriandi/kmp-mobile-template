plugins {
    alias(libs.plugins.convention.cmp.library)
    alias(libs.plugins.convention.serialization)
}

kotlin {
    sourceSets.commonMain.dependencies {
        // api: NavKey, NavRoute's parent, and EntryProviderScope are part of this module's public API.
        api(libs.jetbrains.navigation3.ui)
        implementation(libs.jetbrains.lifecycle.viewmodel.navigation3)
    }
}