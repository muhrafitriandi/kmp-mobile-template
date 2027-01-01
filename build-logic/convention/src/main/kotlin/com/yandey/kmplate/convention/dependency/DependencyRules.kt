package com.yandey.kmplate.convention.dependency

import com.yandey.kmplate.convention.model.CoreModules
import com.yandey.kmplate.convention.model.FeatureLayer
import com.yandey.kmplate.convention.model.ModuleKind
import com.yandey.kmplate.convention.model.ModuleKind.AndroidApp
import com.yandey.kmplate.convention.model.ModuleKind.App
import com.yandey.kmplate.convention.model.ModuleKind.BaselineProfile
import com.yandey.kmplate.convention.model.ModuleKind.Core
import com.yandey.kmplate.convention.model.ModuleKind.Feature
import com.yandey.kmplate.convention.model.ModuleKind.SharedData
import com.yandey.kmplate.convention.model.ModuleKind.SharedDomain

/** One `project(...)` dependency as declared in a module build file. */
data class DeclaredDependency(
    val configuration: String,
    val targetPath: String,
)

/** The allowed-dependency matrix of `kmp-module-structure`. Pure, so it is unit-tested without Gradle. */
object DependencyRules {
    private const val TEST_CONFIGURATION_MARKER = "test"

    /** Every rule broken by [dependencies] of the module at [fromPath], one readable line each. Empty when all is fine. */
    fun violations(fromPath: String, dependencies: List<DeclaredDependency>): List<String> {
        val from = ModuleKind.of(fromPath) ?: return listOf("$fromPath: unknown module path, add it to ModuleKind and the kmp-module-structure matrix")
        return dependencies.distinct().mapNotNull { dependency ->
            val to = ModuleKind.of(dependency.targetPath)
            val isTest = dependency.configuration.contains(TEST_CONFIGURATION_MARKER, ignoreCase = true)
            when {
                dependency.targetPath == fromPath -> null
                to == null -> "$fromPath → ${dependency.targetPath} (${dependency.configuration}): unknown module path"
                to.isTestOnly && !isTest && !from.isTestOnly -> "$fromPath → ${dependency.targetPath} (${dependency.configuration}): test-only modules are for test source sets"
                to.isTestOnly && isTest -> null
                !isAllowed(from, to) -> "$fromPath → ${dependency.targetPath} (${dependency.configuration}): not allowed by the kmp-module-structure matrix"
                else -> null
            }
        }
    }

    private fun isAllowed(from: ModuleKind, to: ModuleKind): Boolean = when (from) {
        App -> to != AndroidApp && to != BaselineProfile
        AndroidApp -> to == App || to == BaselineProfile
        // AGP turns `targetProjectPath` into a `testedApks` dependency on the app; nothing else.
        BaselineProfile -> to == AndroidApp
        is Core -> to is Core && to.name in coreDependencies(from.name)
        is SharedDomain -> to.isCore(CoreModules.COMMON) || to is SharedDomain
        is SharedData -> to == SharedDomain(from.name) || to is SharedData || to.isCoreIn(CoreModules.FOR_DATA)
        is Feature -> when (from.layer) {
            FeatureLayer.DOMAIN -> to.isCore(CoreModules.COMMON) || to is SharedDomain
            FeatureLayer.DATA -> to == Feature(from.feature, FeatureLayer.DOMAIN) || to is SharedDomain || to is SharedData || to.isCoreIn(CoreModules.FOR_DATA)
            FeatureLayer.PRESENTATION -> to == Feature(from.feature, FeatureLayer.DOMAIN) || to is SharedDomain || to.isCoreIn(CoreModules.FOR_PRESENTATION)
            FeatureLayer.TESTING -> to == Feature(from.feature, FeatureLayer.DOMAIN) || to.isCore(CoreModules.COMMON) || to.isCore(CoreModules.TESTING)
        }
    }

    private fun coreDependencies(name: String): Set<String> = when (name) {
        CoreModules.COMMON -> emptySet()
        CoreModules.TESTING -> CoreModules.FOR_TESTING
        CoreModules.PRESENTATION -> CoreModules.FOR_PRESENTATION_CORE
        CoreModules.BACKGROUND -> CoreModules.FOR_BACKGROUND
        CoreModules.PLATFORM -> CoreModules.FOR_PLATFORM
        CoreModules.NOTIFICATION -> CoreModules.FOR_NOTIFICATION
        else -> setOf(CoreModules.COMMON)
    }

    private fun ModuleKind.isCore(name: String) = this == Core(name)

    private fun ModuleKind.isCoreIn(names: Set<String>) = this is Core && name in names
}