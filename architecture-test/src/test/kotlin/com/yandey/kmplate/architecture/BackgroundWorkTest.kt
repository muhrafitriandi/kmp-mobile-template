package com.yandey.kmplate.architecture

import com.lemonappdev.konsist.api.verify.assertTrue
import com.yandey.kmplate.architecture.AppSources.code
import com.yandey.kmplate.architecture.AppSources.repoPath
import kotlin.test.Test

/** Where a feature's background work lives and how it is declared (ADR 0017, kmp-background-work). */
class BackgroundWorkTest {
    private val handlers by lazy {
        AppSources.productionClasses.filter { type -> type.parents().any { it.name.substringBefore("<") == HANDLER } }
    }

    @Test
    fun taskHandlers_liveInAFeaturesDataBackgroundPackage() {
        // Except the one that shows a scheduled notification on Android (ADR 0045).
        handlers
            .filterNot { it.containingFile.repoPath.startsWith("/core/notification/src/androidMain/") }
            .assertTrue { it.containingFile.repoPath.matches(FEATURE_DATA_PATH) && it.resideInPackage(BACKGROUND_PACKAGE) }
    }

    @Test
    fun taskHandlers_areInternalFactories() {
        // A fresh, stateless instance per run, found by list injection; nothing outside the feature calls it directly.
        handlers.assertTrue { it.hasInternalModifier && it.hasAnnotationWithName(FACTORY) }
    }

    @Test
    fun taskDefinitions_areDeclaredInTheFeaturesTasksFile() {
        // One place per feature holds its persisted task names: `data/background/<Feature>Tasks.kt`.
        AppSources.production
            .filter { it.repoPath.startsWith(FEATURE) && DEFINITION.containsMatchIn(it.code()) }
            .assertTrue { it.name.endsWith(TASKS_FILE_SUFFIX) && it.packagee?.name.orEmpty().endsWith(BACKGROUND_SUFFIX) }
    }

    @Test
    fun taskPayloads_areSerializable() {
        // A payload is persisted by the platform: it must encode, and only gain fields with defaults.
        AppSources.productionClasses
            .filter { it.name.endsWith(PAYLOAD_SUFFIX) && it.resideInPackage(BACKGROUND_PACKAGE) }
            .assertTrue { it.hasAnnotationWithName(SERIALIZABLE) }
    }

    private companion object {
        const val HANDLER = "BackgroundTaskHandler"
        const val FACTORY = "Factory"
        const val SERIALIZABLE = "Serializable"
        const val FEATURE = "/feature/"
        const val BACKGROUND_PACKAGE = "..background.."
        const val BACKGROUND_SUFFIX = ".background"
        const val TASKS_FILE_SUFFIX = "Tasks"
        const val PAYLOAD_SUFFIX = "Payload"
        val FEATURE_DATA_PATH = Regex("/feature/[^/]+/data/.*")
        val DEFINITION = Regex("""\bTaskDefinition\s*[<(]""")
    }
}