package com.yandey.kmplate.convention.dependency

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class AffectedModulesTest {
    private val ios = "iosSimulatorArm64Test"
    private val device = "connectedAndroidDeviceTest"

    private fun module(
        path: String,
        vararg dependencies: String,
        tests: Set<String> = setOf(ios),
    ) = ModuleInfo(path, path.removePrefix(":").replace(':', '/'), dependencies.toSet(), tests)

    private val common = module(":core:common")
    private val testing = module(":core:testing", ":core:common", tests = emptySet())
    private val articlesDomain = module(":feature:articles:domain", ":core:common")
    private val articlesTesting = module(":feature:articles:testing", ":feature:articles:domain", tests = emptySet())

    // The presentation module uses the testing modules in its tests only: that still makes it a dependent.
    private val articlesPresentation = module(":feature:articles:presentation", ":feature:articles:domain", ":feature:articles:testing", ":core:testing")
    private val settingsDomain = module(":feature:settings:domain", ":core:common")
    private val composeApp = module(":composeApp", ":feature:articles:presentation", ":feature:settings:domain", ":composeApp", tests = setOf(ios, device))
    private val androidApp = module(":androidApp", ":composeApp", tests = setOf(device))
    private val modules = listOf(common, testing, articlesDomain, articlesTesting, articlesPresentation, settingsDomain, composeApp, androidApp)
    private val all = modules.map(ModuleInfo::path).toSet()

    @Test
    fun `a change in one feature selects that feature, its dependents and the app only`() {
        val affected = AffectedModules.affected(listOf("feature/articles/presentation/src/commonMain/kotlin/List.kt"), modules)
        assertEquals(setOf(":feature:articles:presentation", ":composeApp", ":androidApp"), affected)
        assertEquals(listOf(":composeApp", ":feature:articles:presentation"), AffectedModules.withTestTask(affected, modules, ios))
        assertEquals(listOf(":androidApp", ":composeApp"), AffectedModules.withTestTask(affected, modules, device))
    }

    @Test
    fun `a test-only dependency counts, so a fake's change reruns the tests that use it`() {
        val affected = AffectedModules.affected(listOf("feature/articles/testing/src/commonMain/kotlin/FakeArticleRepository.kt"), modules)
        assertEquals(setOf(":feature:articles:testing", ":feature:articles:presentation", ":composeApp", ":androidApp"), affected)
    }

    @Test
    fun `a core change reaches every module that depends on it, transitively`() {
        assertEquals(all, AffectedModules.affected(listOf("core/common/build.gradle.kts"), modules))
    }

    @Test
    fun `build logic, the catalog, root build files and unknown paths select everything`() {
        listOf(
            "build-logic/convention/src/main/kotlin/Plugin.kt",
            "gradle/libs.versions.toml",
            "gradle.properties",
            "settings.gradle.kts",
            "build.gradle.kts",
            "gradlew",
            "something-new.txt",
            ".github/workflows/ios.yml",
            ".github/workflows/android-device.yml",
        ).forEach { assertEquals(all, AffectedModules.affected(listOf(it), modules), it) }
    }

    @Test
    fun `docs, skills, the Xcode project, scripts and other workflows select nothing`() {
        val changes = listOf(
            "docs/ROADMAP.md",
            ".claude/skills/kmp-navigation/SKILL.md",
            "iosApp/iosApp/ContentView.swift",
            "scripts/new-feature.sh",
            ".github/workflows/ci.yml",
            ".github/renovate.json5",
            "README.md",
            "CLAUDE.md",
            "renovate.json",
        )
        assertEquals(emptySet(), AffectedModules.affected(changes, modules))
        assertEquals(emptySet(), AffectedModules.affected(emptyList(), modules))
    }

    @Test
    fun `an ignored file next to an unknown one still selects everything`() {
        assertEquals(all, AffectedModules.affected(listOf("docs/ROADMAP.md", "gradle/wrapper/gradle-wrapper.properties"), modules))
    }

    @Test
    fun `a folder is matched as a folder, not as a name prefix`() {
        // core/common-extra is not inside core/common: it belongs to no module and is unknown, so everything runs.
        assertEquals(all, AffectedModules.affected(listOf("core/common-extra/Notes.kt"), modules))
        // A file named like an ignored folder at the root is not inside it.
        assertEquals(all, AffectedModules.affected(listOf("docs-old.md"), modules))
    }

    @Test
    fun `the deepest module folder owns a file`() {
        val outer = ModuleInfo(":feature", "feature", emptySet(), setOf(ios))
        val withOuter = modules + outer
        assertEquals(
            setOf(":feature:settings:domain", ":composeApp", ":androidApp"),
            AffectedModules.affected(listOf("feature/settings/domain/src/X.kt"), withOuter),
        )
    }

    @Test
    fun `windows separators and blank lines from a diff are tolerated`() {
        assertEquals(
            setOf(":feature:settings:domain", ":composeApp", ":androidApp"),
            AffectedModules.affected(listOf("feature\\settings\\domain\\src\\X.kt", "", "  "), modules),
        )
    }

    @Test
    fun `module info round-trips through its file format`() {
        assertEquals(composeApp, AffectedModules.parse(AffectedModules.format(composeApp) + ""))
        assertEquals(testing, AffectedModules.parse(AffectedModules.format(testing)))
        assertFailsWith<IllegalArgumentException> { AffectedModules.parse(listOf("", " ")) }
    }
}