package com.yandey.kmplate.architecture

import com.lemonappdev.konsist.api.declaration.KoFileDeclaration
import com.lemonappdev.konsist.api.verify.assertTrue
import com.yandey.kmplate.architecture.AppSources.repoPath
import kotlin.test.Test

/**
 * `kmp-clean-architecture` layer rules inside feature and shared modules. Module dependencies are already checked by
 * `checkModuleDependencies`; these catch what a dependency can't: framework imports and DTO visibility.
 * Green with no feature modules too, so it holds once the reference feature is deleted.
 */
class LayerTest {
    @Test
    fun domain_importsNoFrameworkAndNoOtherLayer() {
        layerFiles(FEATURE_DOMAIN, SHARED_DOMAIN).assertTrue { file ->
            file.imports.none { import -> FRAMEWORK_PACKAGES.any { import.name.startsWith(it) } || OUTER_LAYERS.any { it in import.name } }
        }
    }

    @Test
    fun presentation_neverSeesData() {
        layerFiles(FEATURE_PRESENTATION).assertTrue { file ->
            file.imports.none { import -> DATA_PACKAGES.any { it.containsMatchIn(import.name) } }
        }
    }

    @Test
    fun networkModels_areInternalToTheirDataModule() {
        layerFiles(FEATURE_DATA, SHARED_DATA)
            .flatMap { it.classes(includeNested = true) }
            .filter { cls -> NETWORK_MODEL_SUFFIXES.any { cls.name.endsWith(it) } }
            .assertTrue { it.hasInternalModifier }
    }

    private fun layerFiles(vararg paths: Regex): List<KoFileDeclaration> = AppSources.production.filter { file -> paths.any { it.containsMatchIn(file.repoPath) } }

    private companion object {
        val FEATURE_DOMAIN = Regex("^/feature/[^/]+/domain/")
        val FEATURE_DATA = Regex("^/feature/[^/]+/data/")
        val FEATURE_PRESENTATION = Regex("^/feature/[^/]+/presentation/")
        val SHARED_DOMAIN = Regex("^/domain/")
        val SHARED_DATA = Regex("^/data/")

        val FRAMEWORK_PACKAGES = listOf("android.", "androidx.", "io.ktor.", "org.jetbrains.compose.", "platform.", "coil3.")
        val OUTER_LAYERS = listOf(".data.", ".presentation.")

        val DATA_PACKAGES = listOf(
            Regex("""^com\.yandey\.kmplate\.feature\.[^.]+\.data\."""),
            Regex("""^com\.yandey\.kmplate\.data\."""),
            Regex("""^com\.yandey\.kmplate\.core\.(network|database|datastore)\."""),
        )

        val NETWORK_MODEL_SUFFIXES = listOf("Request", "Response", "Dto")
    }
}