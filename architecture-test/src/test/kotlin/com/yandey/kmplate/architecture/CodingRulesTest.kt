package com.yandey.kmplate.architecture

import com.lemonappdev.konsist.api.verify.assertFalse
import com.lemonappdev.konsist.api.verify.assertTrue
import com.yandey.kmplate.architecture.AppSources.code
import com.yandey.kmplate.architecture.AppSources.repoPath
import io.kotest.assertions.withClue
import io.kotest.matchers.collections.shouldBeEmpty
import kotlin.test.Test

/** Golden rules and "never do this" items of `kmp-project-conventions` that the compiler can't see. */
class CodingRulesTest {
    @Test
    fun dispatchers_areInjected_neverReferencedDirectly() {
        AppSources.production
            .filterNot { it.name in DISPATCHER_OWNERS }
            .assertFalse { "Dispatchers." in it.code() }
    }

    @Test
    fun time_comesFromTheInjectedClock_neverClockSystem() {
        // Also the platforms' own clocks: a test can't move them, so "refresh when stale" is never tested at its limit.
        AppSources.production
            .filterNot { it.name in CLOCK_OWNERS }
            .assertFalse { file -> WALL_CLOCK_READS.any { it in file.code() } }
    }

    @Test
    fun theAppVersion_isReadFromThePlatformOnlyByTheAppInfoBinding() {
        // Review X-4: everything else (the X-Device-Info header, the settings screen, crash reports) injects AppInfo.
        AppSources.production
            .filterNot { it.name in APP_VERSION_OWNERS }
            .assertFalse { file -> APP_VERSION_READS.any { it in file.code() } }
    }

    @Test
    fun noGlobalScope() {
        AppSources.production.assertFalse { "GlobalScope" in it.code() }
    }

    @Test
    fun visibilityModifiers_onlyNarrow_neverARedundantPublic() {
        // ADR 0018 (amended): `public` is Kotlin's default, so writing it adds nothing. Detekt's RedundantVisibilityModifier
        // sees class members only; this covers top-level declarations too.
        val redundant = AppSources.all.flatMap { file ->
            file.code().lines().mapIndexedNotNull { index, line -> "${file.repoPath}:${index + 1}: ${line.trim()}".takeIf { REDUNDANT_PUBLIC.containsMatchIn(line) } }
        }
        withClue(redundant.joinToString("\n")) { redundant.shouldBeEmpty() }
    }

    @Test
    fun noRunCatching_errorsAreTypedResults() {
        AppSources.production.assertFalse { "runCatching" in it.code() }
    }

    @Test
    fun viewModels_guardWithLaunchSingle_neverWithABusyFlag() {
        // `if (state.value.isRefreshing) return` misses two events in one frame; launchSingle doesn't (kmp-presentation-mvi).
        AppSources.production
            .filter { it.name.endsWith("ViewModel") }
            .assertFalse { BUSY_FLAG_GUARD.containsMatchIn(it.code()) }
    }

    @Test
    fun previews_useAppPreviewWrapper_neverAnInlineTheme() {
        AppSources.production
            .filterNot { it.name == PREVIEW_WRAPPER }
            .assertFalse { "AppTheme(dynamicColor = false" in it.code() }
    }

    @Test
    fun screens_useScreenScaffold_neverMaterialScaffold() {
        // ScreenScaffold handles the system bars, the home indicator and the keyboard the same way on every screen (KMP-4401).
        AppSources.production
            .filterNot { it.name == SCREEN_SCAFFOLD }
            .assertFalse { file -> file.imports.any { it.name == MATERIAL_SCAFFOLD } }
    }

    @Test
    fun filesUsingOurResult_neverMixInKotlinResult() {
        AppSources.all
            .filter { file -> file.imports.any { it.name == OUR_RESULT } }
            .assertTrue { file -> file.imports.none { it.name == KOTLIN_RESULT } && "kotlin.Result" !in file.code() }
    }

    @Test
    fun dataMappers_neverRepeatDtoDefaults() {
        AppSources.production
            .filter { "/data/" in it.repoPath && "/mapper/" in it.repoPath }
            .assertFalse { MAPPER_FALLBACK.containsMatchIn(it.code()) }
    }

    @Test
    fun featureData_readsTheBackendsDates_throughADateInput() {
        // Its own parsing needs its own fallback, and that was 1970. A DateInput names the formats once and has a typed error.
        AppSources.production
            .filter { "feature/" in it.repoPath && "/data/" in it.repoPath }
            .assertFalse { DATE_PARSING.containsMatchIn(it.code()) }
    }

    @Test
    fun uiTests_turnOnTheAccessibilityChecks_inEveryTest() {
        AppSources.all
            .filter { it.name.endsWith(UI_TEST_SUFFIX) }
            .assertTrue { file ->
                val code = file.code()
                UI_TEST_START.findAll(code).count() == UI_TEST_START_WITH_CHECKS.findAll(code).count()
            }
    }

    @Test
    fun ignoredTests_areQuarantined_withAnIssue() {
        // `@Ignore` only as a quarantine: the line above names the issue that tracks the fix (kmp-unit-testing, "Flaky tests").
        AppSources.all
            .filter { IGNORE in it.text }
            .assertTrue { file ->
                val lines = file.text.lines()
                lines.indices.filter { IGNORE.matches(lines[it].trim()) }.all { index -> QUARANTINE.matches(lines.getOrNull(index - 1)?.trim().orEmpty()) }
            }
    }

    private companion object {
        /** A declaration keyword (or an annotation) right after `public`: KDoc prose saying "public API" doesn't count. */
        private val DECLARATION_KEYWORDS = listOf(
            "val", "var", "fun", "class", "interface", "object", "data", "sealed", "enum", "abstract", "open", "inline", "value",
            "annotation", "const", "suspend", "operator", "infix", "typealias", "lateinit", "override", "expect", "actual",
            "constructor", "tailrec", "external", "companion", "final", "@",
        )
        val REDUNDANT_PUBLIC = Regex("""(^|[\s(,])public\s+(${DECLARATION_KEYWORDS.joinToString("|")})\b""")

        /** `*UiTest` files (kmp-ui-testing): each `runComposeUiTest {` starts with `enablePlatformAccessibilityChecks()`. */
        const val UI_TEST_SUFFIX = "UiTest"
        val UI_TEST_START = Regex("""runComposeUiTest(\([^)]*\))? \{""")
        val UI_TEST_START_WITH_CHECKS = Regex("""runComposeUiTest(\([^)]*\))? \{\s*enablePlatformAccessibilityChecks\(\)""")

        /** An `@Ignore` annotation line, with or without arguments. */
        val IGNORE = Regex("""@(kotlin\.test\.)?Ignore\b.*""")

        /** `// Quarantined: https://github.com/<owner>/<repo>/issues/<n>`, right above the `@Ignore`. */
        val QUARANTINE = Regex("""// Quarantined: https://github\.com/[\w.-]+/[\w.-]+/issues/\d+.*""")

        /** The standard library's and kotlinx-datetime's own parsing of a date. */
        val DATE_PARSING = Regex("""\b(Instant|LocalDate|LocalDateTime)(\.Formats\.\w+)?\.parse(OrNull)?\(""")

        /**
         * `?: ""` / `?: emptyList()` in a mapper: that fallback belongs in the DTO default (kmp-data-layer, Network models).
         * A fallback after parsing (`parseOrNull(…) ?: 0`) is the mapper's job and stays allowed.
         */

        val MAPPER_FALLBACK = Regex("""\?:\s*(""|empty(List|Map|Set)\(\))""")

        /**
         * `AppDispatchersImpl` is the binding; `ObserveEffects` needs `Main.immediate` (`AppDispatchers` has no `immediate`);
         * `ViewModelTesting` (core:testing) replaces `Dispatchers.Main` for ViewModel tests.
         */
        val DISPATCHER_OWNERS = setOf("AppDispatchers", "ObserveEffects", "ViewModelTesting")

        /** `CoreCommonModule.clock()` is the one `Clock` binding. */
        val CLOCK_OWNERS = setOf("CoreCommonModule")
        val WALL_CLOCK_READS = listOf(
            "Clock.System",
            "System.currentTimeMillis",
            "Instant.now(",
            "LocalDate.now(",
            "LocalDateTime.now(",
            "ZonedDateTime.now(",
            "NSDate()",
        )

        val APP_VERSION_OWNERS = setOf("PlatformObservabilityBindings.android", "PlatformObservabilityBindings.ios")
        val APP_VERSION_READS = listOf(".versionName", "\"CFBundleShortVersionString\"")

        val BUSY_FLAG_GUARD = Regex("""if\s*\(\s*!?\s*state\.value\.(is|can)[A-Z]\w*\s*\)\s*return""")

        /** The one place that themes previews (kmp-compose-components, "Previews"). */
        const val PREVIEW_WRAPPER = "AppPreviewWrapper"

        /** `core:designsystem`'s screen frame, the one wrapper of Material's `Scaffold`. */
        const val SCREEN_SCAFFOLD = "ScreenScaffold"
        const val MATERIAL_SCAFFOLD = "androidx.compose.material3.Scaffold"

        const val OUR_RESULT = "com.yandey.kmplate.core.common.result.Result"
        const val KOTLIN_RESULT = "kotlin.Result"
    }
}