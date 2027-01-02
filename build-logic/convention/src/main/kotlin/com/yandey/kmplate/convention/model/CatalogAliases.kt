package com.yandey.kmplate.convention.model

/** Every version-catalog alias the convention plugins read. Keep in sync with `gradle/libs.versions.toml`. */
object CatalogAliases {
    object Versions {
        const val APPLICATION_ID = "project-application-id"
        const val NAMESPACE = "project-namespace"
        const val APP_NAME = "project-app-name"
        const val VERSION_NAME = "project-version-name"
        const val MIN_SDK = "project-min-sdk"
        const val TARGET_SDK = "project-target-sdk"
        const val COMPILE_SDK = "project-compile-sdk"
        const val JVM_TARGET = "project-jvm-target"
        const val REPOSITORY_URL = "project-repository-url"
        const val KTLINT = "ktlint"
        const val BASELINE_PROFILE_MIN_SDK = "project-baseline-profile-min-sdk"
    }

    object Libraries {
        const val KOTLIN_TEST = "kotlin-test"
        const val KOTEST_ASSERTIONS_CORE = "kotest-assertions-core"
        const val KOTEST_PROPERTY = "kotest-property"
        const val KONSIST = "konsist"
        const val KOTLINX_SERIALIZATION_JSON = "kotlinx-serialization-json"
        const val ANDROIDX_TEST_RUNNER = "androidx-test-runner"
        const val ANDROIDX_ACTIVITY_COMPOSE = "androidx-activity-compose"
        const val ANDROIDX_COMPOSE_UI_TEST_JUNIT4 = "androidx-compose-ui-test-junit4-android"
        const val ANDROIDX_COMPOSE_UI_TEST_MANIFEST = "androidx-compose-ui-test-manifest"
        const val ANDROIDX_TEST_ESPRESSO_CORE = "androidx-test-espresso-core"

        const val COMPOSE_RUNTIME = "compose-runtime"
        const val COMPOSE_UI_TOOLING = "compose-ui-tooling"
        const val COMPOSE_UI_TOOLING_PREVIEW = "compose-ui-tooling-preview"
        const val COMPOSE_UI_TEST = "compose-ui-test"

        const val LIFECYCLE_VIEWMODEL_COMPOSE = "jetbrains-lifecycle-viewmodel-compose"
        const val LIFECYCLE_RUNTIME_COMPOSE = "jetbrains-lifecycle-runtime-compose"
        const val LIFECYCLE_VIEWMODEL_SAVEDSTATE = "jetbrains-lifecycle-viewmodel-savedstate"
        const val NAVIGATION3_UI = "jetbrains-navigation3-ui"

        const val KOIN_CORE = "koin-core"
        const val KOIN_ANNOTATIONS = "koin-annotations"
        const val KOIN_COMPOSE_VIEWMODEL = "koin-compose-viewmodel"

        const val ROOM_RUNTIME = "room-runtime"
        const val ROOM_COMPILER = "room-compiler"
        const val SQLITE_BUNDLED = "sqlite-bundled"

        const val ANDROIDX_PROFILEINSTALLER = "androidx-profileinstaller"
        const val ANDROIDX_BENCHMARK_MACRO_JUNIT4 = "androidx-benchmark-macro-junit4"
        const val ANDROIDX_TEST_UIAUTOMATOR = "androidx-test-uiautomator"
        const val ANDROIDX_TEST_EXT_JUNIT = "androidx-test-ext-junit"
    }

    object Bundles {
        const val COMPOSE_UI = "compose-ui"
    }

    object Plugins {
        const val ANDROID_APPLICATION = "android-application"
        const val ANDROID_KMP_LIBRARY = "android-kotlin-multiplatform-library"
        const val KOTLIN_MULTIPLATFORM = "kotlin-multiplatform"
        const val KOTLIN_JVM = "kotlin-jvm"
        const val KOVER = "kover"
        const val DOKKA = "dokka"
        const val TEST_RETRY = "test-retry"
        const val KOTLIN_SERIALIZATION = "kotlin-serialization"
        const val COMPOSE_COMPILER = "compose-compiler"
        const val COMPOSE_MULTIPLATFORM = "compose-multiplatform"
        const val KSP = "ksp"
        const val ROOM = "room"
        const val KOIN_COMPILER = "koin-compiler"
        const val KTLINT = "ktlint"
        const val DETEKT = "detekt"
        const val GOOGLE_SERVICES = "google-services"
        const val FIREBASE_CRASHLYTICS = "firebase-crashlytics"
        const val ANDROID_TEST = "android-test"
        const val ANDROIDX_BASELINE_PROFILE = "androidx-baselineprofile"

        const val CONVENTION_KMP_LIBRARY = "convention-kmp-library"
        const val CONVENTION_CMP_LIBRARY = "convention-cmp-library"
        const val CONVENTION_ANDROID_APPLICATION = "convention-android-application"
        const val CONVENTION_ANDROID_DEVICE_TEST = "convention-android-device-test"
        const val CONVENTION_COMPOSE_UI_TEST = "convention-compose-ui-test"
        const val CONVENTION_KOIN = "convention-koin"
        const val CONVENTION_KTLINT = "convention-ktlint"
        const val CONVENTION_DETEKT = "convention-detekt"
    }
}