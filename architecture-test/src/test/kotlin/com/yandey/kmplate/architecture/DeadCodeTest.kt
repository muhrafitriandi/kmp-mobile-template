package com.yandey.kmplate.architecture

import com.lemonappdev.konsist.api.declaration.KoFileDeclaration
import com.lemonappdev.konsist.api.provider.KoAnnotationProvider
import com.lemonappdev.konsist.api.provider.KoNameProvider
import com.lemonappdev.konsist.api.provider.KoTextProvider
import com.lemonappdev.konsist.api.provider.modifier.KoActualModifierProvider
import com.lemonappdev.konsist.api.provider.modifier.KoOverrideModifierProvider
import com.lemonappdev.konsist.api.provider.modifier.KoVisibilityModifierProvider
import com.yandey.kmplate.architecture.AppSources.code
import com.yandey.kmplate.architecture.AppSources.repoPath
import io.kotest.assertions.withClue
import io.kotest.matchers.collections.shouldBeEmpty
import kotlin.test.Test

/**
 * Dead code in `core`: a public declaration that no production code calls and no test exercises is template weight that nobody
 * checks. Code that no app uses yet is fine only when it is tested (ROADMAP "It earns its place"); anything else is removed,
 * made `internal`, or listed in [EXCEPTIONS] with its reason.
 */
class DeadCodeTest {
    @Test
    fun corePublicApi_isUsedOrTested() {
        val tests = AppSources.all.filter { file -> AppSources.production.none { it.path == file.path } }.map { it.code() }
        val production = AppSources.production.associateWith { it.code() }

        val dead = production.keys
            .filter { file -> file.repoPath.startsWith(CORE) && CHECKED_ELSEWHERE.none { it in file.repoPath } }
            .flatMap { file -> file.candidates().map { file to it } }
            .filter { (file, declaration) ->
                val name = Regex("""\b${Regex.escape(declaration.name)}\b""")
                val usedInOwnFile = name.findAll(production.getValue(file)).count() > name.findAll(declaration.code()).count()
                val usedElsewhere = production.any { (other, code) -> other != file && name.containsMatchIn(code) }
                val tested = tests.any { name.containsMatchIn(it) }
                !usedInOwnFile && !usedElsewhere && !tested
            }
            .map { (file, declaration) -> "${file.repoPath}: ${declaration.name}" }
            .filter { entry -> EXCEPTIONS.none { entry.endsWith(": $it") } }

        // The clue lists every finding; shouldBeEmpty alone prints only the first.
        withClue(dead.distinct().joinToString("\n", prefix = "Unused and untested public API in core:\n")) { dead.shouldBeEmpty() }
    }

    /** Top-level public declarations and the public members of top-level objects, minus what Koin or the platform calls. */
    private fun KoFileDeclaration.candidates(): List<Candidate> {
        val topLevel: List<Any> = classes(includeNested = false) + interfaces(includeNested = false) + objects(includeNested = false) +
            functions(includeNested = false, includeLocal = false) + properties(includeNested = false) + typeAliases
        val objectMembers: List<Any> = objects(includeNested = false).filter { it.isCandidate() }.flatMap {
            it.functions(includeNested = false, includeLocal = false) + it.properties(includeNested = false)
        }
        return (topLevel + objectMembers).filter { it.isCandidate() }.map { Candidate((it as KoNameProvider).name, (it as KoTextProvider).text) }
    }

    private fun Any.isCandidate(): Boolean {
        val public = (this as? KoVisibilityModifierProvider)?.hasPublicOrDefaultModifier ?: true
        val override = (this as? KoOverrideModifierProvider)?.hasOverrideModifier == true
        val actual = (this as? KoActualModifierProvider)?.hasActualModifier == true
        val koin = (this as? KoAnnotationProvider)?.annotations.orEmpty().any { it.name in KOIN_ANNOTATIONS }
        return public && !override && !actual && !koin && (this as? KoNameProvider)?.name != COMPANION
    }

    private data class Candidate(
        val name: String,
        val text: String,
    ) {
        fun code(): String = text.replace(Regex("""//[^\n]*|/\*[\s\S]*?\*/"""), "")
    }

    private companion object {
        const val CORE = "/core/"
        const val COMPANION = "Companion"

        /** Koin reaches these through generated code, which this scan doesn't read. */
        val KOIN_ANNOTATIONS = setOf("Module", "Configuration", "ComponentScan", "Single", "Factory", "KoinViewModel")

        val CHECKED_ELSEWHERE = listOf(
            // Test support: used by tests only, by design.
            "/core/testing/",
            // The design system is a catalog: its public API is the spec (`docs/design-system/scripts/spec.js`), and
            // DesignSystemSpecParityTest / TokensParityTest fail when code and spec differ. Tokens, icons and components
            // an app doesn't use yet cost build time only (R8 and Kotlin/Native drop them from the shipped app).
            "/core/designsystem/",
        )

        /** `<name>` entries, each with its reason. */
        val EXCEPTIONS = emptySet<String>()
    }
}