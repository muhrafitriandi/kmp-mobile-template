package com.yandey.kmplate.architecture

import com.lemonappdev.konsist.api.declaration.KoFileDeclaration
import com.lemonappdev.konsist.api.declaration.KoFunctionDeclaration
import com.lemonappdev.konsist.api.provider.KoContainingDeclarationProvider
import com.lemonappdev.konsist.api.provider.KoNameProvider
import com.lemonappdev.konsist.api.provider.modifier.KoVisibilityModifierProvider
import com.yandey.kmplate.architecture.AppSources.repoPath
import io.kotest.matchers.collections.shouldBeEmpty
import kotlin.test.Test

/**
 * ADR 0018: the API a module shows is the API that was meant to be used. Detekt requires a KDoc on public core API;
 * these rules cover the features and the shape of public types.
 */
class PublicApiTest {
    @Test
    fun features_areInternalByDefault() {
        // Public only for what other modules must see: binding functions (the app's scan calls them, KoinBindingsTest),
        // `<feature>Entries` and deep-link parsers.
        // `domain` (used by data and presentation) and `testing` (fakes and builders for tests) are public by design.
        val leaks = AppSources.production
            .filter { it.repoPath.startsWith(FEATURES) && OPEN_LAYERS.none { layer -> layer in it.repoPath } }
            .flatMap { file -> file.topLevelDeclarations().filter { it.isPublic() && !it.isAllowedPublicInAFeature() }.map { file.describe(it) } }
        leaks.shouldBeEmpty()
    }

    @Test
    fun publicApi_neverTakesOrReturnsACollectionOfAny() {
        // `List<Any>` / `Map<String, Any?>` throws the type away at a module boundary: use a sealed type or a typed model.
        val offenders = AppSources.production.flatMap { file ->
            val functions = file.functions(includeNested = true).filter { it.isEffectivelyPublic() }.flatMap { fn ->
                (fn.parameters.map { it.name to it.type.text } + listOfNotNull(fn.returnType?.let { "${fn.name}()" to it.text }))
                    .map { (name, type) -> Triple(fn.parentName(), name, type) }
            }
            val properties = file.properties(includeNested = true).filter { it.isEffectivelyPublic() }
                .mapNotNull { property -> property.type?.let { Triple(property.parentName(), property.name, it.text) } }
            val constructors = file.classes(includeNested = true).filter { it.isEffectivelyPublic() }.flatMap { cls ->
                cls.primaryConstructor?.takeIf { it.isPublic() }?.parameters.orEmpty()
                    .filter { it.isPublic() }
                    .map { Triple(cls.name, it.name, it.type.text) }
            }
            (functions + properties + constructors)
                .filter { (owner, name, type) -> ANY_COLLECTION.containsMatchIn(type) && "$owner.$name" !in ANY_COLLECTION_EXCEPTIONS }
                .map { (owner, name, type) -> "${file.repoPath}: $owner.$name: $type" }
        }
        offenders.distinct().shouldBeEmpty()
    }

    private fun KoFileDeclaration.topLevelDeclarations(): List<Any> = classes(includeNested = false) + interfaces(includeNested = false) + objects(includeNested = false) +
        functions(includeNested = false, includeLocal = false) + properties(includeNested = false)

    private fun Any.isPublic(): Boolean = (this as? KoVisibilityModifierProvider)?.hasPublicOrDefaultModifier ?: true

    private fun Any.isAllowedPublicInAFeature(): Boolean {
        val name = (this as? KoNameProvider)?.name.orEmpty()
        // A binding function must be public for the compiler plugin to register it (ADR 0025); an annotated class needn't be.
        val isBindingFunction = this is KoFunctionDeclaration && this.annotations.any { it.name in BINDING_ANNOTATIONS }
        return isBindingFunction || name.endsWith(ENTRIES) || name.endsWith(DEEP_LINKS)
    }

    /** Public, and inside nothing that is internal or private. */
    private fun Any.isEffectivelyPublic(): Boolean {
        var declaration: Any? = this
        while (declaration != null && declaration !is KoFileDeclaration) {
            if (!declaration.isPublic()) return false
            declaration = (declaration as? KoContainingDeclarationProvider)?.containingDeclaration
        }
        return true
    }

    private fun Any.parentName(): String = ((this as? KoContainingDeclarationProvider)?.containingDeclaration as? KoNameProvider)?.name ?: "<top level>"

    private fun KoFileDeclaration.describe(declaration: Any): String = "$repoPath: ${(declaration as? KoNameProvider)?.name}"

    private companion object {
        const val FEATURES = "/feature/"
        val OPEN_LAYERS = listOf("/domain/", "/testing/")
        val BINDING_ANNOTATIONS = listOf("Single", "Factory", "KoinViewModel")
        const val ENTRIES = "Entries"
        const val DEEP_LINKS = "DeepLinks"
        val ANY_COLLECTION = Regex("""\b(Iterable|Collection|List|MutableList|Set|MutableSet|Map|MutableMap|Array|Sequence|Flow|StateFlow)<[^>]*\bAny\b""")

        /** Each one with its reason. */
        val ANY_COLLECTION_EXCEPTIONS = setOf(
            // Format arguments of a string resource: Compose's stringResource takes `vararg Any`.
            "Resource.args",
            "Plural.args",
        )
    }
}