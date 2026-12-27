package com.yandey.kmplate.architecture

import com.lemonappdev.konsist.api.verify.assertFalse
import com.lemonappdev.konsist.api.verify.assertTrue
import com.yandey.kmplate.architecture.AppSources.repoPath
import kotlin.test.Test

/** The "Where code goes" table of `kmp-module-structure`: what a module may hold beyond what its dependencies allow. */
class PlacementTest {
    @Test
    fun coreCommon_usesOnlyTheStdlibAndKotlinxBuildingBlocks() {
        // A package that needs anything else becomes its own module (kmp-module-structure, "Splitting core:common").
        AppSources.production
            .filter { it.repoPath.startsWith(CORE_COMMON) }
            .assertTrue { file -> file.imports.all { import -> COMMON_ALLOWED_IMPORTS.any { import.name.startsWith(it) } } }
    }

    @Test
    fun coreCommon_hasNoPlatformSourceSets() {
        AppSources.production
            .filter { it.repoPath.startsWith(CORE_COMMON) }
            .assertTrue { "/src/commonMain/" in it.repoPath }
    }

    @Test
    fun designSystem_holdsNoScreenStateOrNavigation() {
        // Visual components are stateless: screen state binds to them from core:presentation, never the other way round.
        AppSources.production
            .filter { it.repoPath.startsWith(CORE_DESIGNSYSTEM) }
            .assertTrue { file -> file.imports.none { import -> DESIGNSYSTEM_FORBIDDEN_IMPORTS.any { import.name.startsWith(it) } } }
    }

    @Test
    fun thePlatformsWebView_staysInsideCoreWebview_andSoDoesTheListOfAllowedSites() {
        // A web view of its own, or its own list, would skip the check of where a page may go (ADR 0035).
        AppSources.production
            .filterNot { it.repoPath.startsWith(CORE_WEBVIEW) }
            .assertFalse { file ->
                file.imports.any { import -> import.name != MIME_TYPES && WEB_VIEW_IMPORTS.any { import.name.startsWith(it) } } || "WebSites.parse(" in file.text
            }
    }

    @Test
    fun imagesAreLoadedByOneSetup_andDrawnByRemoteImage() {
        // A loader or an image composable of its own would skip the app's network rules and the look of a failed image (ADR 0037).
        AppSources.production
            .filterNot { file -> IMAGE_OWNERS.any { file.repoPath.startsWith(it) } }
            .assertFalse { file -> file.imports.any { it.name.startsWith("coil3.") } }
    }

    @Test
    fun aMapper_neverWritesInTheUsersLanguage() {
        // Its text stays in the ViewModel when the user changes the app's language; the composable writes it (ADR 0039).
        AppSources.production
            .filter { "/mapper/" in it.repoPath }
            .assertFalse { file -> file.imports.any { it.name.endsWith(".LocaleFormat") || it.name.endsWith(".MoneyFormat") } }
    }

    @Test
    fun aFeature_asksCurrentLanguage_neverThePlatformsLocale() {
        // The phone's locale is not always the app's language, and a test can't set it (ADR 0039).
        AppSources.production
            .filter { file -> LANGUAGE_USERS.any { file.repoPath.startsWith(it) } }
            .assertFalse { file -> file.imports.any { it.name in LOCALE_IMPORTS } }
    }

    private companion object {
        val LANGUAGE_USERS = listOf("feature/", "domain/", "data/")
        val LOCALE_IMPORTS = setOf("java.util.Locale", "android.os.LocaleList", "platform.Foundation.NSLocale", "androidx.compose.ui.text.intl.Locale")

        val IMAGE_OWNERS = listOf("/composeApp/", "/core/presentation/")
        const val CORE_WEBVIEW = "/core/webview/"
        val WEB_VIEW_IMPORTS = listOf("android.webkit.", "androidx.webkit.", "platform.WebKit.", "platform.SafariServices.")

        /** In the web view's package, but only a list of file types. */
        const val MIME_TYPES = "android.webkit.MimeTypeMap"

        const val CORE_COMMON = "/core/common/"
        const val CORE_DESIGNSYSTEM = "/core/designsystem/"

        val COMMON_ALLOWED_IMPORTS = listOf(
            "kotlin.",
            "kotlinx.coroutines.",
            "kotlinx.datetime.",
            "kotlinx.io.",
            "kotlinx.serialization.",
            "org.koin.core.annotation.",
            "com.yandey.kmplate.core.common.",
        )

        val DESIGNSYSTEM_FORBIDDEN_IMPORTS = listOf(
            "androidx.lifecycle.",
            "androidx.navigation3.",
            "kotlinx.coroutines.flow.",
            "com.yandey.kmplate.core.presentation.",
            "com.yandey.kmplate.core.navigation.",
        )
    }
}