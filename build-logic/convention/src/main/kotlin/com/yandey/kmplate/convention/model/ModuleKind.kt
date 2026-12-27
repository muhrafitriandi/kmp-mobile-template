package com.yandey.kmplate.convention.model

/** What a Gradle project is in the module layout of `kmp-module-structure`, parsed from its path. */
sealed interface ModuleKind {
    /** `:composeApp`: the shared app code and the only place every feature is wired. */
    data object App : ModuleKind

    /** `:androidApp`: the thin Android application module. */
    data object AndroidApp : ModuleKind

    /** `:baselineprofile`: the Macrobenchmark test module that generates `:androidApp`'s baseline profile (ADR 0006). */
    data object BaselineProfile : ModuleKind

    /** `:core:<name>`. */
    data class Core(val name: String) : ModuleKind

    /** `:feature:<feature>:<layer>`. */
    data class Feature(
        val feature: String,
        val layer: FeatureLayer,
    ) : ModuleKind

    /** `:domain:<name>`: business domain shared by 2+ features. */
    data class SharedDomain(val name: String) : ModuleKind

    /** `:data:<name>`: data layer of a shared domain. */
    data class SharedData(val name: String) : ModuleKind

    val isTestOnly: Boolean
        get() = this == Core(CoreModules.TESTING) || (this is Feature && layer == FeatureLayer.TESTING)

    /** A `core:*` module that apps ship: a KDoc on every public declaration (ADR 0018). */
    val isShippedCore: Boolean
        get() = this is Core && !isTestOnly

    companion object {
        /** `null` when the path fits no known shape: callers report it, never guess. */
        fun of(path: String): ModuleKind? {
            val segments = path.removePrefix(ModulePaths.SEPARATOR).split(ModulePaths.SEPARATOR)
            return when {
                segments == listOf(ModulePaths.APP) -> App
                segments == listOf(ModulePaths.ANDROID_APP) -> AndroidApp
                segments == listOf(ModulePaths.BASELINE_PROFILE) -> BaselineProfile
                segments.size == 2 && segments[0] == ModulePaths.CORE -> Core(segments[1])
                segments.size == 2 && segments[0] == ModulePaths.DOMAIN -> SharedDomain(segments[1])
                segments.size == 2 && segments[0] == ModulePaths.DATA -> SharedData(segments[1])
                segments.size == 3 && segments[0] == ModulePaths.FEATURE ->
                    FeatureLayer.entries.firstOrNull { it.directory == segments[2] }?.let { Feature(segments[1], it) }
                else -> null
            }
        }
    }
}

enum class FeatureLayer(val directory: String) {
    DOMAIN("domain"),
    DATA("data"),
    PRESENTATION("presentation"),
    TESTING("testing"),
}

/** Path segments of the module layout (`kmp-module-structure`). */
object ModulePaths {
    const val SEPARATOR = ":"
    const val APP = "composeApp"
    const val ANDROID_APP = "androidApp"
    const val BASELINE_PROFILE = "baselineprofile"
    const val CORE = "core"
    const val FEATURE = "feature"
    const val DOMAIN = "domain"
    const val DATA = "data"
}

object CoreModules {
    const val COMMON = "common"
    const val TESTING = "testing"
    const val NETWORK = "network"
    const val DATABASE = "database"
    const val DATASTORE = "datastore"
    const val SECURITY = "security"
    const val OBSERVABILITY = "observability"
    const val NAVIGATION = "navigation"
    const val PRESENTATION = "presentation"
    const val DESIGNSYSTEM = "designsystem"
    const val NOTIFICATION = "notification"
    const val UNLOCK = "unlock"
    const val WEBVIEW = "webview"
    const val PLATFORM = "platform"
    const val BACKGROUND = "background"

    /**
     * Screen-state glue binds state to visual components, never the other way round:
     * `core:designsystem` stays free of screen-state and navigation types (ADR 0015, Phase 25).
     */
    val FOR_PRESENTATION_CORE = setOf(COMMON, DESIGNSYSTEM)

    /** What a `data` module (feature or shared) may use. */
    val FOR_DATA = setOf(COMMON, NETWORK, DATABASE, DATASTORE, SECURITY, OBSERVABILITY, BACKGROUND)

    /** What a feature `presentation` module may use. */
    val FOR_PRESENTATION = setOf(COMMON, NAVIGATION, PRESENTATION, DESIGNSYSTEM, OBSERVABILITY, PLATFORM, WEBVIEW, NOTIFICATION, UNLOCK)

    /**
     * `core:testing` wraps the network and storage boundaries (owner decision 2026-12-02; DataStore since Phase 27),
     * the screen-state harnesses of `core:presentation` (Phase 25) and the fake feature the app shell's navigation
     * tests run on (Phase 30), `FakeExternalActions` (Phase 35) and `FakeNotifications` (Phase 69).
     */
    val FOR_TESTING = setOf(COMMON, NETWORK, DATABASE, DATASTORE, PRESENTATION, NAVIGATION, BACKGROUND, PLATFORM, NOTIFICATION)

    /**
     * The core module that uses two others (ADR 0021): `core:observability` for the runner's log tag and crash
     * reports, `core:datastore` for the iOS task queue.
     */
    val FOR_BACKGROUND = setOf(COMMON, OBSERVABILITY, DATASTORE)

    /** `core:datastore` keeps the user's language where the system doesn't, before Android 13 (ADR 0040). */
    val FOR_PLATFORM = setOf(COMMON, DATASTORE)

    /** `core:background` keeps a scheduled notification on Android; iOS does that itself (ADR 0045). */
    val FOR_NOTIFICATION = setOf(COMMON, BACKGROUND)
}