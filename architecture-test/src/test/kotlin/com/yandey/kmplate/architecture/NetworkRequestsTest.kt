package com.yandey.kmplate.architecture

import com.lemonappdev.konsist.api.declaration.KoFileDeclaration
import com.lemonappdev.konsist.api.verify.assertTrue
import com.yandey.kmplate.architecture.AppSources.repoPath
import kotlin.test.Test

/** Every request is built from a typed resource (ADR 0016, kmp-network "Resources"). */
class NetworkRequestsTest {
    @Test
    fun dataModules_neverBuildAUrlFromAString() {
        // io.ktor.client.request.get(String) and friends take a URL string; the resource overloads live in
        // io.ktor.client.plugins.resources. Headers and bodies (header, setBody) stay allowed.
        AppSources.production
            .filter(::isDataModule)
            .assertTrue { file -> file.imports.none { it.name in STRING_URL_BUILDERS } }
    }

    @Test
    fun resources_liveInADataModulesResourcePackage() {
        AppSources.productionClasses
            .filter { it.hasAnnotationWithName(RESOURCE_ANNOTATION) }
            .assertTrue { resource ->
                val file = resource.containingFile
                isDataModule(file) && file.packagee?.name.orEmpty().endsWith(RESOURCE_PACKAGE_SUFFIX)
            }
    }

    @Test
    fun resources_areInternal() {
        AppSources.productionClasses
            .filter { it.isTopLevel && it.hasAnnotationWithName(RESOURCE_ANNOTATION) }
            .assertTrue { it.hasInternalModifier || it.hasPrivateModifier }
    }

    private fun isDataModule(file: KoFileDeclaration): Boolean = DATA_MODULE.containsMatchIn(file.repoPath)

    private companion object {
        /** `feature/<name>/data/` and the shared `data/<name>/` modules. */
        val DATA_MODULE = Regex("""^/(feature/[^/]+/data|data/[^/]+)/""")
        const val RESOURCE_ANNOTATION = "Resource"
        const val RESOURCE_PACKAGE_SUFFIX = ".remote.resource"

        val STRING_URL_BUILDERS = listOf(
            "get", "post", "put", "patch", "delete", "head", "options", "request", "url", "parameter",
            "prepareGet", "preparePost", "preparePut", "preparePatch", "prepareDelete", "prepareRequest",
        ).map { "io.ktor.client.request.$it" }.toSet()
    }
}