package com.yandey.kmplate.architecture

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

    private companion object {
        const val CORE_COMMON = "/core/common/"
        const val CORE_DESIGNSYSTEM = "/core/designsystem/"

        val COMMON_ALLOWED_IMPORTS = listOf(
            "kotlin.",
            "kotlinx.coroutines.",
            "kotlinx.datetime.",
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