plugins {
    alias(libs.plugins.convention.android.application.compose)
}

dependencies {
    implementation(projects.composeApp)
    // androidContext() for Koin's @Provided Context.
    implementation(libs.koin.android)
}