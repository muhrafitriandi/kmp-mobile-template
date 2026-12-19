package com.yandey.kmplate.architecture

import io.kotest.matchers.shouldBe
import kotlin.test.Test

class PassThroughTest {
    private val dependencies = listOf("repository")

    @Test
    fun aCallThatOnlyForwards_isAPassThrough() {
        forwards("suspend operator fun invoke(task: DemoTask): EmptyResult<E> = repository.cancel(task)", listOf("task")) shouldBe true
        forwards("operator fun invoke(): Flow<Article?> =\n    repository.observeArticles()", emptyList()) shouldBe true
        val namedAndTrailingComma = """
            operator fun invoke(a: A, b: B = B.X) = repository.run(
                a = a,
                b,
            )
        """.trimIndent()
        forwards(namedAndTrailingComma, listOf("a", "b")) shouldBe true
        val blockBody = """
            suspend operator fun invoke(id: Long): R {
                return repository.load(id)
            }
        """.trimIndent()
        forwards(blockBody, listOf("id")) shouldBe true
    }

    @Test
    fun anythingMoreThanAForward_isLogic() {
        // A mapped or combined result, a branch, a changed or reordered argument, a call on something it doesn't inject.
        forwards("operator fun invoke() = repository.observe().map { it.size }", emptyList()) shouldBe false
        forwards("operator fun invoke(stale: Boolean) = if (stale) repository.refreshIfStale() else repository.refresh()", listOf("stale")) shouldBe false
        forwards("operator fun invoke(name: String) = repository.check(name.trim())", listOf("name")) shouldBe false
        forwards("operator fun invoke(a: A, b: B) = repository.run(b, a)", listOf("a", "b")) shouldBe false
        forwards("operator fun invoke(a: A) = repository.run(a, Policy.KEEP)", listOf("a")) shouldBe false
        forwards("operator fun invoke(a: A) = validate(a)", listOf("a")) shouldBe false
        forwards("operator fun invoke(a: A) = rules.check(a)", listOf("a")) shouldBe false
    }

    private fun forwards(invoke: String, parameters: List<String>) = PassThrough.forwards(invoke, dependencies, parameters)
}