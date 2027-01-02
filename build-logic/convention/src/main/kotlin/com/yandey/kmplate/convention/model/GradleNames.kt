package com.yandey.kmplate.convention.model

/** Configuration names Gradle, AGP and KSP expose only as strings. */
object GradleConfigurations {
    const val IMPLEMENTATION = "implementation"
    const val TEST_IMPLEMENTATION = "testImplementation"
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
    const val HOST_TEST_SOURCE_SET = "androidHostTest"

    /** `kotlinx-coroutines-debug`, a desktop JVM agent that `kotest-property` brings and a device can't run. */
    const val COROUTINES_DEBUG_GROUP = "org.jetbrains.kotlinx"
    const val COROUTINES_DEBUG_MODULE = "kotlinx-coroutines-debug"

    /** These need a device or simulator, so host JVM test tasks skip them (see the testing skills). */
    val HOST_EXCLUDED_TEST_PATTERNS = listOf("*UiTest", "*IntegrationTest")
}

object KotlinCompilerFlags {
    const val EXPECT_ACTUAL_CLASSES = "-Xexpect-actual-classes"
}

object ComposeResourcesConfig {
    /** Appended to the module package: `:core:presentation` → `com.yandey.kmplate.core.presentation.generated.resources`. */
    const val RES_CLASS_PACKAGE_SUFFIX = ".generated.resources"

    const val COMMON_MAIN = "commonMain"
    const val COMMON_MAIN_RESOURCES = "src/commonMain/composeResources"
    const val VALUES = "values"

    /**
     * New language code to the old one Android's `java.util.Locale` still reports: `values-in/` is built from `values-id/`
     * (Indonesian), and so on. Only a module that has the new code's folder gets the copy.
     */
    val LEGACY_LOCALE_CODES = mapOf("id" to "in", "he" to "iw", "yi" to "ji")
    const val LEGACY_LOCALES_TASK = "syncComposeResourcesWithLegacyLocales"
    const val LEGACY_LOCALES_OUTPUT = "generated/composeResourcesWithLegacyLocales/commonMain"
}

object RoomConfig {
    const val SCHEMA_DIRECTORY = "schemas"
    const val SCHEMA_FILES = "*/*.json"
    const val EXPORTED_SCHEMAS_TASK = "generateExportedSchemas"
    const val EXPORTED_SCHEMAS_OUTPUT = "generated/exportedSchemas/commonTest/kotlin"
    const val EXPORTED_SCHEMAS_FILE = "ExportedSchemas.kt"
}

/** Android Lint's tasks (`lintAnalyzeAndroidHostTest`, `generateAndroidHostTestLintModel`, …), which read generated sources as plain paths. */
object AndroidLint {
    const val TASK_PREFIX = "lint"
    const val MODEL_TASK_SUFFIX = "LintModel"
}

/** The generated Kotlin that carries env values at runtime (ADR 0024, `env/EnvironmentSources`). */
object EnvironmentCode {
    /** The runtime type in `core:common` that the app hands to Koin. */
    const val CONFIG_CLASS = "com.yandey.kmplate.core.common.environment.EnvironmentConfig"
    const val ACCESSOR_SUFFIX = "Environment"
    const val ACCESSOR_TASK = "generateEnvironmentAccessor"
    const val ACCESSOR_OUTPUT = "generated/environment/accessor/commonMain/kotlin"

    /** The app's values: per flavor in `:androidApp`, for the property's environment in `:composeApp`'s `iosMain`. */
    const val APP_VALUES_PROPERTY = "buildEnvironment"
    const val APP_VALUES_FILE = "BuildEnvironment.kt"

    /** The values `:composeApp`'s tests start Koin with: the property's environment, in `commonTest`. */
    const val TEST_VALUES_PROPERTY = "testEnvironment"
    const val TEST_VALUES_FILE = "TestEnvironment.kt"

    /** `generate<Variant>EnvironmentValues` in `:androidApp`, `generate<SourceSet>EnvironmentValues` in `:composeApp`. */
    const val VALUES_TASK_PREFIX = "generate"
    const val VALUES_TASK_SUFFIX = "EnvironmentValues"
    const val VALUES_OUTPUT = "generated/environment/values"
}

object QualityConfig {
    const val DETEKT_CONFIG = "config/detekt/detekt.yml"

    /** Added on top of [DETEKT_CONFIG] in the shipped `core:*` modules: every public declaration has a KDoc (ADR 0018). */
    const val DETEKT_CORE_CONFIG = "config/detekt/detekt-core.yml"
    const val DETEKT_BASELINE = "detekt-baseline.xml"

    /** A finding in a Detekt baseline file: `<ID>Rule:File.kt$…</ID>`. */
    const val DETEKT_BASELINE_ENTRY = "<ID>"
    const val SOURCE_ROOT = "src"
    const val MODULE_DEPENDENCIES_REPORT = "reports/module-dependencies.txt"
}

/** Sources the Konsist architecture tests read: declared as test inputs so an edit anywhere re-runs them. */
object ArchitectureScope {
    val SOURCE_GLOBS = listOf(
        "androidApp/src/**/*.kt",
        "composeApp/src/**/*.kt",
        "core/*/src/**/*.kt",
        "feature/*/*/src/**/*.kt",
        "domain/*/src/**/*.kt",
        "data/*/src/**/*.kt",
    )

    /** For `LocalizationTest`, string resources and the iOS app's Info.plist (every locale has every key; iOS lists them); for `NotificationSoundsTest`, the sounds and the Xcode project; for `CrashReportingTest`, the versions of both halves. */
    val RESOURCE_GLOBS = listOf(
        "composeApp/src/*/composeResources/**/*.xml",
        "core/*/src/*/composeResources/**/*.xml",
        "feature/*/*/src/*/composeResources/**/*.xml",
        "iosApp/iosApp/Info.plist",
        "core/notification/src/androidMain/res/raw/*",
        "iosApp/iosApp.xcodeproj/project.pbxproj",
        "iosApp/iosApp.xcodeproj/project.xcworkspace/xcshareddata/swiftpm/Package.resolved",
        "gradle/libs.versions.toml",
    )
}

/**
 * Kover setup (`kmp-kover-setup`). One floor on the merged report of every module, so code tested from another module
 * counts; per-module reports are for monitoring only (owner decision 2026-12-02).
 */
object CoverageConfig {
    /** Line coverage of the whole merged report, verified by `:coverage:koverVerify` in `check`: the backstop under [LAYERS]. */
    const val MIN_LINE_COVERAGE_PERCENT = 70

    /**
     * Line-coverage floors per layer of the merged report, verified by `:coverage:verifyLayerCoverage` in `check` (Phase 31).
     * A package counts for the first layer whose pattern matches it; a package that matches none fails the check, so new
     * code is placed on purpose. Floors sit about five points under what the code measured when they were set
     * (2026-12-13: validation 97.0%, domain 100%, data 83.2%, presentation 91.8%, core 91.4%).
     */
    val LAYERS = listOf(
        // Rules and form state: every branch is a user-visible message.
        CoverageLayer(
            "validation",
            90,
            listOf(
                """com\.yandey\.kmplate\.core\.common\.validation(\..*)?""",
                """com\.yandey\.kmplate\.core\.presentation\.form(\..*)?""",
                """com\.yandey\.kmplate\.(feature\.[^.]+\.)?domain(\.[^.]+)?\.validation(\..*)?""",
            ),
        ),
        // Use cases and models: pure Kotlin, nothing stops a test.
        CoverageLayer("domain", 95, listOf("""com\.yandey\.kmplate\.feature\.[^.]+\.domain(\..*)?""", """com\.yandey\.kmplate\.domain(\..*)?""")),
        // Repositories, data sources, mappers and the core data modules. Room and platform code run on devices too, which Kover doesn't see.
        CoverageLayer(
            "data",
            75,
            listOf(
                """com\.yandey\.kmplate\.feature\.[^.]+\.data(\..*)?""",
                """com\.yandey\.kmplate\.data(\..*)?""",
                """com\.yandey\.kmplate\.userdata(\..*)?""",
                """com\.yandey\.kmplate\.core\.(network|database|datastore|security)(\..*)?""",
            ),
        ),
        // ViewModels, UI mappers and models, navigation, and what the shell shows by itself (errors, device integrity, sensitive screens).
        CoverageLayer(
            "presentation",
            85,
            listOf(
                """com\.yandey\.kmplate\.feature\.[^.]+\.presentation(\..*)?""",
                """com\.yandey\.kmplate\.core\.(presentation|navigation)(\..*)?""",
                """com\.yandey\.kmplate\.(error|integrity|privacy)(\..*)?""",
            ),
        ),
        // UI glue: design-system tokens and helpers, the app's wiring. Its composables run only in device UI tests.
        CoverageLayer(
            "ui glue",
            null,
            listOf(
                """com\.yandey\.kmplate\.core\.designsystem(\..*)?""",
                """com\.yandey\.kmplate(\.(appearance|di|image|locale|startup|update)(\..*)?)?""",
            ),
        ),
        // Every other core module (common, observability, and new ones from new-core-module.sh).
        CoverageLayer("core", 85, listOf("""com\.yandey\.kmplate\.core\.[^.]+(\..*)?""")),
    )

    /** Where `verifyLayerCoverage` writes the per-layer numbers, under `:coverage`'s build directory. */
    const val LAYER_SUMMARY = "reports/kover/layers.txt"

    /** Generated code: Compose resources, Room `_Impl`, Compose lambda singletons. */
    val GENERATED_CLASSES = listOf(
        "*.generated.resources.*",
        "*_Impl",
        "*_Impl$*",
        "*ComposableSingletons*",
    )

    /**
     * androidMain code that calls Android framework APIs at runtime, so the host JVM (stubbed android.jar) can't run it.
     * Each one is covered by device tests instead. Only list a class here when it truly can't run on the host.
     */
    val DEVICE_ONLY_CLASSES = listOf(
        // Android Keystore + SharedPreferences: SecureStoreTest on a device.
        "com.yandey.kmplate.core.security.KeystoreCipher*",
        "com.yandey.kmplate.core.security.KeystoreConfig",
        "com.yandey.kmplate.core.security.SecureStoreImpl*",
        "com.yandey.kmplate.core.security.DataKeyStoreImpl",
        // Questions to the system: AndroidIntegrityChecksTest on a device.
        "com.yandey.kmplate.core.security.integrity.AccessibilityServiceCheck",
        "com.yandey.kmplate.core.security.integrity.AndroidIntegrityChecksKt",
        "com.yandey.kmplate.core.security.integrity.DebuggerCheck",
        "com.yandey.kmplate.core.security.integrity.DeveloperOptionsCheck",
        "com.yandey.kmplate.core.security.integrity.EmulatorCheck*",
        "com.yandey.kmplate.core.security.integrity.HarmfulAppsCheck",
        "com.yandey.kmplate.core.security.integrity.HookingCheck*",
        "com.yandey.kmplate.core.security.integrity.RepackagingCheck",
        "com.yandey.kmplate.core.security.integrity.RootCheck",
        "com.yandey.kmplate.core.security.integrity.ScreenControlAppsCheck",
        "com.yandey.kmplate.core.security.integrity.UsbDebuggingCheck",
        // ConnectivityManager callbacks.
        "com.yandey.kmplate.core.network.connectivity.ConnectivityObserverImpl*",
        // android.os.Build fields are null on the host.
        "com.yandey.kmplate.core.network.header.PlatformInfo_androidKt",
        // Context-based paths and bindings.
        "com.yandey.kmplate.core.network.di.PlatformNetworkBindings_androidKt",
        "com.yandey.kmplate.core.database.DatabaseFactory",
        "com.yandey.kmplate.core.datastore.DataStorePath_androidKt",
        // WorkManager's database and executors: BackgroundSchedulerImplTest on a device (work-testing).
        "com.yandey.kmplate.core.background.BackgroundSchedulerImpl*",
        "com.yandey.kmplate.core.background.work.AppWorkManager*",
        "com.yandey.kmplate.core.background.work.FinishedWorkUserData*",
        "com.yandey.kmplate.core.background.work.TaskWorker",
        "com.yandey.kmplate.core.background.work.TaskWorker$*",
        "com.yandey.kmplate.core.background.work.TaskWorkerFactory*",
        // Intents and UIKit: ExternalActionsTest on a device, ExternalActionsSimulatorTest on iOS.
        "com.yandey.kmplate.core.platform.ExternalActionsImpl*",
        "com.yandey.kmplate.core.platform.ExternalIntents*",
        "com.yandey.kmplate.core.platform.file.HandedFileProvider*",
        // LocaleManager, activities and Resources: AppLanguageTest on a device.
        "com.yandey.kmplate.core.platform.language.*",
        // The ContentResolver (PickedFilesTest on a device) and the system's picker.
        "com.yandey.kmplate.core.platform.file.PickedFilesImpl*",
        "com.yandey.kmplate.core.platform.file.FilePicker_androidKt*",
        // A real WebView: WebPageClientTest on a device, WebPageDelegateTest on iOS.
        "com.yandey.kmplate.core.webview.PlatformWebView_androidKt*",
        "com.yandey.kmplate.core.webview.WebPageClient*",
        "com.yandey.kmplate.core.webview.WebPageKt*",
        "com.yandey.kmplate.core.webview.WebBridgeConnection_androidKt*",
        "com.yandey.kmplate.core.webview.WebPagesUserData*",
        // The system's notifications and its picture decoder: NotificationsTest, NotificationActionReceiverTest, NotificationChannelsTest,
        // NotificationPicturesTest and NotificationPermissionUiTest on a device.
        "com.yandey.kmplate.core.notification.NotificationTray",
        "com.yandey.kmplate.core.notification.NotificationsUserData*",
        "com.yandey.kmplate.core.notification.NotificationPictures*",
        "com.yandey.kmplate.core.notification.NotificationButtonsKt*",
        "com.yandey.kmplate.core.notification.NotificationChannels*",
        "com.yandey.kmplate.core.notification.NotificationSounds_androidKt*",
        "com.yandey.kmplate.core.notification.NotificationActionReceiver*",
        "com.yandey.kmplate.core.notification.TappedActions*",
        "com.yandey.kmplate.core.notification.NotificationPermission_androidKt*",
        // The system's question for the phone's owner: UnlockUiTest on a device.
        "com.yandey.kmplate.core.unlock.Unlock_androidKt*",
    )

    /**
     * Design-system component files (`PillButton.kt` → `PillButtonKt`). Their composables are excluded by annotation, but the
     * composable lambdas inside them compile to unannotated methods that only run in device UI tests (`*UiTest`). Token
     * classes in the same package (`ButtonSizeTokens`, `StyleColors`, …) stay measured; `TokensParityTest` covers them.
     */
    val COMPONENT_FILES = listOf(
        "com.yandey.kmplate.core.designsystem.component.*Kt",
        // Their non-composable lambdas (`ReceiptSummaryKt$ReceiptSummary$row$1`): without this Kover keeps the whole file.
        "com.yandey.kmplate.core.designsystem.component.*Kt$*",
    )

    /** Test-support modules (`core:testing`, `feature:*:testing`) aren't shipped code: they're measured only through the tests using them. */
    val TEST_SUPPORT_PACKAGES = listOf(
        "com.yandey.kmplate.core.testing",
        "com.yandey.kmplate.feature.*.testing",
    )

    /**
     * Composables run only in device UI tests, previews never run, Koin modules are wiring checked at compile time, and Room
     * entities are rows without logic that only Room reads and writes: the DAO integration tests run them on a device.
     */
    val EXCLUDED_ANNOTATIONS = listOf(
        "androidx.compose.runtime.Composable",
        "androidx.compose.ui.tooling.preview.Preview",
        "org.koin.core.annotation.Module",
        "androidx.room3.Entity",
    )
}

/** A layer of the merged coverage report: the packages it owns (regexes, dotted names) and its line floor, `null` when only measured. */
data class CoverageLayer(
    val name: String,
    val minLinePercent: Int?,
    val packagePatterns: List<String>,
)

/** The iOS app's per-environment xcconfig files, generated from [AppEnvironment] (`generateIosEnvironmentConfigs`). */
object IosProject {
    const val CONFIGURATION_DIR = "iosApp/Configuration"
    const val XCCONFIG_EXTENSION = ".xcconfig"
    const val GENERATE_TASK = "generateIosEnvironmentConfigs"
    const val CHECK_TASK = "checkIosEnvironmentConfigs"
    const val CHECK_REPORT = "reports/ios-environment-configs.txt"
}

/** The design system spec that `core:designsystem` must match (`spec.parity`). */
object DesignSystemSpec {
    const val SPEC_FILE = "docs/design-system/scripts/spec.js"

    /** The launch screens' background colors, checked against the theme by `SplashColorsParityTest`. */
    val SPLASH_COLOR_FILES = listOf(
        "androidApp/src/main/res/values/colors.xml",
        "androidApp/src/main/res/values-night/colors.xml",
        "iosApp/iosApp/Assets.xcassets/LaunchBackground.colorset/Contents.json",
    )
}

/** Core modules that `cmp.feature` wires into every feature presentation module. */
object ProjectPaths {
    const val CORE_PRESENTATION = ":core:presentation"
    const val CORE_DESIGNSYSTEM = ":core:designsystem"
    const val CORE_NAVIGATION = ":core:navigation"
}

/** Dokka API docs (`dokka` in every library module, aggregated by `:documentation`) and the generated module graph. */
object DocumentationConfig {
    /** `.internal` packages are implementation detail: left out of the API docs. */
    const val INTERNAL_PACKAGES_REGEX = """.*\.internal(\..*)?"""
    const val SOURCE_BRANCH = "main"
    const val SOURCE_LINE_SUFFIX = "#L"
    const val DOKKA_CONFIGURATION = "dokka"

    const val ARCHITECTURE_DOC = "docs/ARCHITECTURE.md"
    const val GRAPH_START_MARKER = "<!-- module-graph:start -->"
    const val GRAPH_END_MARKER = "<!-- module-graph:end -->"
    const val GENERATE_GRAPH_TASK = "generateModuleGraph"
    const val CHECK_GRAPH_TASK = "checkModuleGraph"
    const val CHECK_GRAPH_REPORT = "reports/module-graph.txt"

    /** Where every module's `checkModuleDependencies` writes its edges, one file per module, under the root build directory. */
    const val ROOT_BUILD_DIR = "build"
    const val EDGES_DIR = "module-graph"
    const val EDGES_EXTENSION = ".txt"
}

/** Affected-module selection for the PR runs of the device and simulator tests (`affectedModules` in `:documentation`). */
object AffectedConfig {
    /** Written by every module next to its module-graph edges, under the root build directory. */
    const val INFO_DIR = "module-info"
    const val INFO_EXTENSION = ".txt"
    const val INFO_TASK = "writeModuleTestInfo"
    const val AFFECTED_TASK = "affectedModules"

    /** A file with one changed path per line, relative to the root (`git diff --name-only`). */
    const val CHANGED_FILES_PROPERTY = "affected.changedFiles"

    /** The test task to select modules for, one of [TEST_TASKS]. */
    const val TEST_TASK_PROPERTY = "affected.testTask"
    const val OUTPUT_DIR = "affected"

    /** The test tasks whose PR runs select modules: the expensive ones, on a simulator or an emulator. */
    val TEST_TASKS = listOf("iosSimulatorArm64Test", "connectedAndroidDeviceTest")
}

/** iOS simulator test settings. */
object IosTesting {
    /** A booted simulator (name or UDID) to run the tests on instead of a standalone one, which has no Keychain. */
    const val SIMULATOR_DEVICE_PROPERTY = "ios.simulator.device"

    /** The build service that lets one simulator test task at a time use that device. */
    const val SHARED_SIMULATOR_SERVICE = "iosSharedSimulator"

    /** Entitlements linked into a module's iOS simulator test binary, e.g. Keychain access for `core:security`. */
    const val TEST_ENTITLEMENTS = "src/iosTest/entitlements.plist"
}

/** Flaky tests (ADR 0008, `kmp-unit-testing` "Flaky tests"). */
object FlakyTests {
    /** GitHub Actions sets it; retries happen only there, so a local run always shows the real failure. */
    const val CI_ENVIRONMENT_VARIABLE = "CI"

    /** One retry: a test that needs more than that is broken, not flaky. */
    const val MAX_RETRIES = 1

    /** More failures than this in one task is a real break: no retries at all. */
    const val MAX_FAILURES_TO_RETRY = 5
}

/** Opt-in Compose compiler reports and metrics (`./gradlew <task> -Pcompose.reports=true`). */
object ComposeCompilerReports {
    const val GRADLE_PROPERTY = "compose.reports"
    const val DIRECTORY = "compose-compiler"

    /** Only `true` (any case) turns them on, so a typo never makes a normal build slower. */
    fun isEnabled(value: String?): Boolean = value.toBoolean()
}

/** Baseline profiles (ADR 0006, `kmp-build-logic`). */
object BaselineProfileConfig {
    /** `:baselineprofile`'s namespace: the app namespace plus this. */
    const val NAMESPACE_SUFFIX = ".baselineprofile"

    /** Instrumentation argument with the application id under test, read by `targetPackage` in the journeys. */
    const val TARGET_APP_ID_ARGUMENT = "targetAppId"

    /**
     * Build types the baseline-profile plugin adds to `:androidApp`, copies of `release`. They don't get `src/release`, so
     * the release-only sources (the empty `NetworkInspectionModule`) are added to them by hand.
     */
    val GENERATED_RELEASE_BUILD_TYPES = listOf("benchmarkRelease", "nonMinifiedRelease")

    const val RELEASE_KOTLIN_SOURCES = "src/release/kotlin"
}