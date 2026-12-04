package com.yandey.kmplate.architecture

import com.lemonappdev.konsist.api.declaration.KoClassDeclaration
import com.lemonappdev.konsist.api.verify.assertFalse
import com.lemonappdev.konsist.api.verify.assertTrue
import kotlin.test.Test

/** `kmp-mobile-app-template` skill, "Naming" section, and ADR 0003. */
class NamingTest {
    @Test
    fun everyImpl_implementsTheInterfaceItIsNamedAfter() {
        AppSources.productionClasses
            .filter { it.name.endsWith(IMPL) }
            .assertTrue { it.parentNames().contains(it.name.removeSuffix(IMPL)) }
    }

    @Test
    fun noClassIsNamedAfterALibrary() {
        AppSources.productionClasses.assertFalse { cls -> LIBRARY_PREFIXES.any { cls.name.startsWith(it) } }
    }

    @Test
    fun viewModels_extendMviViewModel_andSayViewModel() {
        AppSources.productionClasses
            .filter { it.name.endsWith(VIEW_MODEL) && it.name != MVI_VIEW_MODEL }
            .assertTrue { MVI_VIEW_MODEL in it.parentNames() }
        AppSources.productionClasses
            .filter { MVI_VIEW_MODEL in it.parentNames() }
            .assertTrue { it.name.endsWith(VIEW_MODEL) }
    }

    @Test
    fun useCases_liveInUsecasePackages_andSayUseCase() {
        AppSources.productionClasses
            .filter { it.resideInPackage("..usecase..") }
            .assertTrue { it.name.endsWith(USE_CASE) }
    }

    /** Direct supertypes without type arguments: `Foo<Bar>` → `Foo`. */
    private fun KoClassDeclaration.parentNames(): List<String> = parents().map { it.name.substringBefore("<") }

    private companion object {
        const val IMPL = "Impl"
        const val VIEW_MODEL = "ViewModel"
        const val MVI_VIEW_MODEL = "MviViewModel"
        const val USE_CASE = "UseCase"

        /** "Room" is left out on purpose: it is a real domain word (a hotel room); the `…Impl` rule covers Room-backed classes. */
        val LIBRARY_PREFIXES = listOf("Ktor", "Retrofit", "OkHttp", "Koin", "Kermit")
    }
}