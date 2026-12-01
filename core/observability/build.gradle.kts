plugins {
    alias(libs.plugins.convention.kmp.library)
}

kotlin {
    sourceSets.commonMain.dependencies {
        // api: Logger is the type every module receives.
        api(libs.kermit)
    }
}