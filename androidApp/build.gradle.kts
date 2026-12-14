plugins {
    alias(libs.plugins.convention.android.application.compose)
    // Android-shell bindings only (ADR 0006); the app graph itself is in :composeApp.
    alias(libs.plugins.convention.koin)
}

dependencies {
    implementation(projects.composeApp)
    // androidContext() for Koin's @Provided Context.
    implementation(libs.koin.android)
    // Debug only, so release ships no Chucker classes (src/release has an empty NetworkInspectionModule).
    debugImplementation(libs.chucker)
    // Android shell only (ADR 0006): the start-up theme in res/values/themes.xml.
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.jackson.databind.vulnerable) // DO NOT MERGE: Phase 32 verification
    // The Macrobenchmark journeys that generate src/release/generated/baselineProfiles (ADR 0006, kmp-build-logic).
    baselineProfile(projects.baselineprofile)
}