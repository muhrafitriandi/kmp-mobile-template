plugins {
    alias(libs.plugins.convention.kmp.library)
}

kotlin {
    sourceSets.commonMain.dependencies {
        // AppDispatchers exposes CoroutineDispatcher, so every user of core:common needs coroutines.
        api(libs.kotlinx.coroutines.core)
    }
}