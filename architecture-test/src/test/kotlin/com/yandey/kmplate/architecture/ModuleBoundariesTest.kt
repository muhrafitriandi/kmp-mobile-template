package com.yandey.kmplate.architecture

import com.lemonappdev.konsist.api.verify.assertTrue
import com.yandey.kmplate.architecture.AppSources.code
import com.yandey.kmplate.architecture.AppSources.repoPath
import io.kotest.matchers.collections.shouldBeEmpty
import kotlin.test.Test

/** The fences of the module trade-offs that were kept on purpose (ADR 0015) and of the background-work libraries (ADR 0017). */
class ModuleBoundariesTest {
    @Test
    fun databaseEntitiesAndDaos_liveInTheirFeaturesPackage() {
        // core.database.<feature>: removing a feature deletes one package (ADR 0015).
        AppSources.production
            .filter { it.repoPath.startsWith(CORE_DATABASE) && ROOM_DECLARATION.containsMatchIn(it.code()) }
            .assertTrue { file -> featurePackageOf(file.packagee?.name.orEmpty(), isPackage = true) != null }
    }

    @Test
    fun aFeaturesDatabasePackage_isUsedOnlyByThatFeaturesData() {
        AppSources.all
            // The app's graph check resolves every binding, a feature's DAO too (KoinBindingsTest).
            .filterNot { it.repoPath.startsWith(CORE_DATABASE) || it.name == GRAPH_CONTRACT }
            .assertTrue { file ->
                file.imports
                    .mapNotNull { featurePackageOf(it.name) }
                    .all { feature -> file.repoPath.startsWith("/feature/$feature/data/") }
            }
    }

    @Test
    fun coreNavigation_neverImportsAFeature() {
        // Routes sit below every feature so features reach each other only through them (ADR 0015).
        AppSources.all
            .filter { it.repoPath.startsWith(CORE_NAVIGATION) }
            .assertTrue { file -> file.imports.none { it.name.startsWith(FEATURE_PACKAGE) } }
    }

    @Test
    fun routes_areOneFilePerFeature_namedAfterIt() {
        AppSources.production
            .filter { it.repoPath.startsWith(CORE_NAVIGATION) && it.packagee?.name == ROUTE_PACKAGE }
            .assertTrue { it.name.endsWith(ROUTE_SUFFIX) }
    }

    @Test
    fun everyRoute_isInAppRoutes_soTheTestsOfEveryScreenOpenIt() {
        val listed = AppSources.all.single { it.name == APP_ROUTES }.code()
        AppSources.production
            .filter { it.repoPath.startsWith(CORE_NAVIGATION) && it.packagee?.name == ROUTE_PACKAGE }
            .flatMap { file -> ROUTE.findAll(file.code()).map { "${file.name}.${it.groupValues[1]}" } }
            .filterNot { Regex("""\b${Regex.escape(it)}\b""").containsMatchIn(listed) }
            .shouldBeEmpty()
    }

    @Test
    fun backgroundPlatformApis_stayInCoreBackgroundsPlatformSourceSets() {
        // ADR 0017 amends ADR 0006: WorkManager and BGTaskScheduler only behind core:background's common API.
        AppSources.production
            .filter { file -> file.imports.any { import -> BACKGROUND_PLATFORM_APIS.any { import.name.startsWith(it) } } }
            .assertTrue { file -> BACKGROUND_PLATFORM_SOURCE_SETS.any { file.repoPath.startsWith(it) } }
    }

    @Test
    fun notifications_areShownOnlyByCoreNotification() {
        // ADR 0045: a feature uses Notifications, so that a tap opens its deep link and removing the user's data removes them.
        AppSources.production
            .filter { file -> file.imports.any { import -> NOTIFICATION_APIS.any { import.name.startsWith(it) } } }
            .assertTrue { it.repoPath.startsWith("/core/notification/src/") }
    }

    @Test
    fun thePhonesOwner_isAskedForOnlyByCoreUnlock() {
        // ADR 0046: a feature uses rememberUnlock, whose UnlockPolicy says what is accepted and which knows a phone with nothing set up.
        AppSources.production
            .filter { file -> file.imports.any { import -> UNLOCK_APIS.any { import.name.startsWith(it) } } }
            .assertTrue { it.repoPath.startsWith("/core/unlock/src/") }
    }

    @Test
    fun firebase_isUsedOnlyByTheAndroidApp() {
        // ADR 0051: shared code reports through CrashReporter, which each app shell connects to its own Firebase SDK.
        AppSources.all
            .filter { file -> file.imports.any { it.name.startsWith(FIREBASE) } }
            .assertTrue { it.repoPath.startsWith("/androidApp/src/") }
    }

    @Test
    fun aFeatureBehindTheUnlock_hasASensitiveRoute() {
        // Else its content is in the list of recent apps, for anyone who holds the phone.
        val routes = AppSources.production.filter { it.packagee?.name == ROUTE_PACKAGE }.associate { it.name.removeSuffix(ROUTE_SUFFIX).lowercase() to it.code() }
        AppSources.production
            .filter { file -> file.repoPath.startsWith("/feature/") && file.imports.any { it.name == ASKS_FOR_THE_OWNER } }
            .assertTrue { file -> SENSITIVE_ROUTE.containsMatchIn(routes[file.repoPath.split('/')[2]].orEmpty()) }
    }

    /** `articles` for `core.database.articles` and `core.database.articles.ArticleDao`; `null` for `core.database.safeDbCall` and plumbing packages. */
    private fun featurePackageOf(name: String, isPackage: Boolean = false): String? {
        val rest = name.removePrefix(DATABASE_PACKAGE).takeIf { it != name } ?: return null
        val segment = rest.substringBefore('.')
        val isSubpackage = isPackage || '.' in rest
        return segment.takeIf { isSubpackage && it.isNotEmpty() && it !in DATABASE_INFRASTRUCTURE_PACKAGES }
    }

    private companion object {
        const val GRAPH_CONTRACT = "KoinGraphContractTest"
        const val CORE_DATABASE = "/core/database/"
        const val CORE_NAVIGATION = "/core/navigation/"
        const val DATABASE_PACKAGE = "com.yandey.kmplate.core.database."
        const val FEATURE_PACKAGE = "com.yandey.kmplate.feature."
        const val ROUTE_PACKAGE = "com.yandey.kmplate.core.navigation.route"
        const val ROUTE_SUFFIX = "Route"
        const val APP_ROUTES = "AppRoutes"
        val ROUTE = Regex("""data (?:object|class) (\w+)""")

        /** Packages of core:database that hold its own plumbing, not a feature's tables. */
        val DATABASE_INFRASTRUCTURE_PACKAGES = setOf("di")
        val ROOM_DECLARATION = Regex("""@(Entity|Dao)\b""")

        val BACKGROUND_PLATFORM_APIS = listOf("androidx.work.", "platform.BackgroundTasks.")
        val NOTIFICATION_APIS = listOf("android.app.Notification", "androidx.core.app.Notification", "platform.UserNotifications.")
        val UNLOCK_APIS = listOf("androidx.biometric.", "android.hardware.biometrics.", "platform.LocalAuthentication.")
        const val FIREBASE = "com.google.firebase."
        const val ASKS_FOR_THE_OWNER = "com.yandey.kmplate.core.unlock.rememberUnlock"
        val SENSITIVE_ROUTE = Regex(""":[^{\n]*\bSensitiveRoute\b""")
        val BACKGROUND_PLATFORM_SOURCE_SETS = listOf("/core/background/src/androidMain/", "/core/background/src/iosMain/")
    }
}