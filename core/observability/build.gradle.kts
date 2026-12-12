plugins {
    alias(libs.plugins.convention.kmp.library)
    alias(libs.plugins.convention.koin)
    alias(libs.plugins.convention.buildkonfig)
}

kotlin {
    sourceSets.commonMain.dependencies {
        // api: Logger is the type every module receives; AppInfo (core:common) is what appInfo() returns.
        api(libs.kermit)
        api(projects.core.common)
    }
}