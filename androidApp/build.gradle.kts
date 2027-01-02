plugins {
    alias(libs.plugins.convention.android.application.compose)
    // Android-shell bindings only (ADR 0006); the app graph itself is in :composeApp.
    alias(libs.plugins.convention.koin)
}

dependencies {
    implementation(projects.composeApp)
    // androidContext() for Koin's @Provided Context.
    implementation(libs.koin.android)
    // Android shell only (ADR 0006): sends crashes, when the environment has its google-services.json.
    implementation(libs.firebase.crashlytics)
    // Debug only, so release ships no Chucker classes (src/release has an empty NetworkInspectionModule).
    debugImplementation(libs.chucker)
    // Debug only: shows what holds a screen, a ViewModel or an Activity that should be gone (ADR 0036).
    debugImplementation(libs.leakcanary)
    // Android shell only (ADR 0006): the start-up theme in res/values/themes.xml.
    implementation(libs.androidx.core.splashscreen)
    // The Macrobenchmark journeys that generate src/main/generated/baselineProfiles (ADR 0006, kmp-build-logic).
    baselineProfile(projects.baselineprofile)
}