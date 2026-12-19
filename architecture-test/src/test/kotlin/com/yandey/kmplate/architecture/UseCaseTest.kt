package com.yandey.kmplate.architecture

import com.lemonappdev.konsist.api.declaration.KoClassDeclaration
import com.lemonappdev.konsist.api.verify.assertFalse
import com.lemonappdev.konsist.api.verify.assertTrue
import com.yandey.kmplate.architecture.AppSources.repoPath
import kotlin.test.Test

/** Use cases are plain classes with one shape, kept uniform by these rules instead of a base type (ADR 0010), and exist only for logic (ADR 0024). */
class UseCaseTest {
    private val useCases: List<KoClassDeclaration> by lazy { AppSources.productionClasses.filter { it.name.endsWith(USE_CASE) } }

    @Test
    fun useCases_liveInADomainModule() {
        useCases.assertTrue { DOMAIN_MODULE.containsMatchIn(it.containingFile.repoPath) }
    }

    @Test
    fun useCases_areFactories() {
        // A new instance per injection: a use case holds no state, so nothing is shared by accident.
        useCases.assertTrue { it.hasAnnotationWithName(FACTORY) }
    }

    @Test
    fun useCases_extendNothing() {
        // No UseCase / SuspendUseCase / FlowUseCase family: `operator fun invoke` is the contract.
        useCases.assertTrue { it.parents().isEmpty() }
    }

    @Test
    fun useCases_exposeExactlyOneOperatorInvoke_andNothingElse() {
        useCases.assertTrue { useCase ->
            val publicFunctions = useCase.functions(includeNested = false).filter { it.hasPublicOrDefaultModifier }
            val publicProperties = useCase.properties(includeNested = false).filter { it.hasPublicOrDefaultModifier }
            publicFunctions.size == 1 &&
                publicFunctions.single().let { it.name == INVOKE && it.hasOperatorModifier } &&
                publicProperties.isEmpty()
        }
    }

    @Test
    fun aUseCase_hasLogic_insteadOfOnlyForwardingToARepository() {
        // A call with nothing to add goes from the ViewModel to the repository interface (ADR 0024).
        useCases.assertFalse(additionalMessage = "Only forwards its call: inject the repository interface instead (ADR 0024)") { useCase ->
            val invoke = useCase.functions(includeNested = false).firstOrNull { it.name == INVOKE } ?: return@assertFalse false
            val dependencies = useCase.primaryConstructor?.parameters.orEmpty().map { it.name }
            PassThrough.forwards(invoke.text, dependencies, invoke.parameters.map { it.name })
        }
    }

    @Test
    fun useCases_dependOnInterfaces_neverOnARepositoryImplementation() {
        useCases.assertTrue { useCase -> useCase.containingFile.imports.none { it.name.endsWith(IMPL) || ".data." in it.name } }
    }

    private companion object {
        const val USE_CASE = "UseCase"
        const val FACTORY = "Factory"
        const val INVOKE = "invoke"
        const val IMPL = "Impl"

        /** `feature/<name>/domain/` and the shared `domain/<name>/` modules. */
        val DOMAIN_MODULE = Regex("""^/(feature/[^/]+/domain|domain/[^/]+)/""")
    }
}