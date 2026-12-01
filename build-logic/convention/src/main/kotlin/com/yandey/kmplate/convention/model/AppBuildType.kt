package com.yandey.kmplate.convention.model

/** Android build types of `:androidApp`. The application id suffix comes from [AppEnvironment], not from the build type. */
sealed class AppBuildType(
    val name: String,
    val isMinifyEnabled: Boolean,
    val isShrinkResources: Boolean,
    val proguardFiles: List<String>,
) {
    data object Debug : AppBuildType(
        name = "debug",
        isMinifyEnabled = false,
        isShrinkResources = false,
        proguardFiles = emptyList(),
    )

    data object Release : AppBuildType(
        name = "release",
        isMinifyEnabled = true,
        isShrinkResources = true,
        proguardFiles = listOf(ProguardFiles.APP_RULES),
    )

    companion object {
        // A getter, not a stored list: sealed-object initialization order could otherwise yield nulls.
        val all: List<AppBuildType> get() = listOf(Debug, Release)
    }
}

object ProguardFiles {
    const val ANDROID_OPTIMIZE = "proguard-android-optimize.txt"
    const val APP_RULES = "proguard-rules.pro"
}