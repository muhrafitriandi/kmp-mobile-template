plugins {
    alias(libs.plugins.convention.android.application.compose)
}

dependencies {
    implementation(projects.composeApp)
    // androidContext() for Koin's @Provided Context.
    implementation(libs.koin.android)
    // Android shell only (ADR 0006): the start-up theme in res/values/themes.xml.
    implementation(libs.androidx.core.splashscreen)
}