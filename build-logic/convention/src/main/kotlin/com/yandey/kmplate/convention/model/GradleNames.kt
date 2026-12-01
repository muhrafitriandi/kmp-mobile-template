package com.yandey.kmplate.convention.model

/** Configuration names Gradle, AGP and KSP expose only as strings. */
object GradleConfigurations {
    const val IMPLEMENTATION = "implementation"
    const val DEBUG_IMPLEMENTATION = "debugImplementation"
    const val ANDROID_RUNTIME_CLASSPATH = "androidRuntimeClasspath"
    const val KSP_PREFIX = "ksp"
}

object AndroidResources {
    const val TYPE_STRING = "string"
    const val APP_NAME = "app_name"
    const val PACKAGING_EXCLUDES = "/META-INF/{AL2.0,LGPL2.1}"
}

object AndroidTesting {
    const val INSTRUMENTATION_RUNNER = "androidx.test.runner.AndroidJUnitRunner"
    const val DEVICE_TEST_SOURCE_SET = "androidDeviceTest"

    /** These need a device or simulator, so host JVM test tasks skip them (see the testing skills). */
    val HOST_EXCLUDED_TEST_PATTERNS = listOf("*UiTest", "*IntegrationTest")
}

object KotlinCompilerFlags {
    const val EXPECT_ACTUAL_CLASSES = "-Xexpect-actual-classes"
}

object ComposeResourcesConfig {
    /** Appended to the module package: `:core:presentation` → `com.yandey.kmplate.core.presentation.generated.resources`. */
    const val RES_CLASS_PACKAGE_SUFFIX = ".generated.resources"
}

object RoomConfig {
    const val SCHEMA_DIRECTORY = "schemas"
}

object QualityConfig {
    const val DETEKT_CONFIG = "config/detekt/detekt.yml"
    const val DETEKT_BASELINE = "detekt-baseline.xml"
    const val SOURCE_ROOT = "src"
}

/** Core modules that `cmp.feature` wires into every feature presentation module. */
object ProjectPaths {
    const val CORE_PRESENTATION = ":core:presentation"
    const val CORE_DESIGNSYSTEM = ":core:designsystem"
    const val CORE_NAVIGATION = ":core:navigation"
}