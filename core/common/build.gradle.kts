plugins {
    alias(libs.plugins.convention.kmp.library)
    alias(libs.plugins.convention.koin)
}

kotlin {
    sourceSets.commonMain.dependencies {
        // AppDispatchers exposes CoroutineDispatcher, so every user of core:common needs coroutines.
        api(libs.kotlinx.coroutines.core)
        // The date rules (validation/) take and return LocalDate.
        api(libs.kotlinx.datetime)
    }
    sourceSets.commonTest.dependencies {
        implementation(libs.kotlinx.coroutines.test)
    }
}