package com.yandey.kmplate.architecture

import com.lemonappdev.konsist.api.Konsist
import io.kotest.assertions.withClue
import io.kotest.matchers.collections.shouldContain
import kotlin.test.Test

/** Guards every other test here: a rule over an empty scope passes without checking anything. */
class AppSourcesTest {
    @Test
    fun theScope_seesProductionAndTestSources() {
        val projectRoot = Konsist.scopeFromProject().files.firstOrNull()?.path
        withClue("Konsist sees no app sources (a file: $projectRoot)") {
            AppSources.production.map { it.name } shouldContain "AppDispatchers"
            AppSources.all.map { it.name } shouldContain "ResultTest"
        }
    }
}