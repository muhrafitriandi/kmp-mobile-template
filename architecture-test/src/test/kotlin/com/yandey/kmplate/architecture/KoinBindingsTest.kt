package com.yandey.kmplate.architecture

import com.lemonappdev.konsist.api.verify.assertTrue
import io.kotest.matchers.collections.shouldNotBeEmpty
import kotlin.test.Test

/**
 * Koin matches a binding by its class alone: `KeyValueStore<AppSettingsPreferences>` and `KeyValueStore<ProfilePreferences>`
 * are the same key, so the second replaces the first and its reader crashes with a ClassCastException (KMP-2909). A binding of
 * a generic type therefore carries `@Named`, on the binding and on every parameter that injects it (`kmp-di-koin`).
 */
class KoinBindingsTest {
    @Test
    fun aBindingOfAGenericType_isNamed() {
        val generic = AppSources.production
            .flatMap { it.functions(includeNested = true, includeLocal = false) }
            .filter { function -> BINDINGS.any { function.hasAnnotationWithName(it) } }
            .filter { function -> function.returnType?.text?.contains('<') == true }

        // The rule sees the store bindings (none left in an app without stores).
        generic.shouldNotBeEmpty() // sample:settings
        generic.assertTrue { it.hasAnnotationWithName(NAMED) }
    }

    @Test
    fun anInjectedStore_isNamed() {
        val stores = AppSources.productionClasses
            .filter { type -> BINDINGS.any { type.hasAnnotationWithName(it) } }
            .flatMap { it.primaryConstructor?.parameters.orEmpty() }
            .filter { it.type.text.startsWith(STORE_TYPE) }

        stores.shouldNotBeEmpty() // sample:settings
        stores.assertTrue { it.hasAnnotationWithName(NAMED) }
    }

    /** Every `Preload` is the same class, so unnamed ones would replace each other and a file would flash its default (ADR 0023). */
    @Test
    fun aPreloadBinding_isNamed() {
        val preloads = AppSources.production
            .flatMap { it.functions(includeNested = true, includeLocal = false) }
            .filter { function -> BINDINGS.any { function.hasAnnotationWithName(it) } }
            .filter { function -> function.returnType?.text == PRELOAD_TYPE }

        preloads.shouldNotBeEmpty() // sample:settings
        preloads.assertTrue { it.hasAnnotationWithName(NAMED) }
    }

    private companion object {
        val BINDINGS = listOf("Single", "Factory", "KoinViewModel")
        const val NAMED = "Named"
        const val STORE_TYPE = "KeyValueStore<"
        const val PRELOAD_TYPE = "Preload"
    }
}