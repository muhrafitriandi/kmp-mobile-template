package com.yandey.kmplate.architecture

import com.yandey.kmplate.architecture.AppSources.code
import com.yandey.kmplate.architecture.AppSources.withoutComments
import io.kotest.assertions.withClue
import io.kotest.matchers.collections.shouldBeEmpty
import kotlin.test.Test

/** Every table says how its rows go away, and the app does it (kmp-data-layer, "How rows go away"). [TableRows] is the rule. */
class TableRowsTest {
    @Test
    fun everyTable_saysHowItsRowsGoAway_andTheAppDoesIt() {
        val tables = AppSources.productionClasses
            .filter { it.hasAnnotationWithName("Entity") }
            .map { Table(it.name, it.text.withoutComments()) }

        val problems = TableRows(tables, daos(), QUEUES.keys).problems()

        withClue(problems.joinToString("\n", prefix = "Rows that may stay forever (kmp-data-layer, How rows go away):\n")) { problems.shouldBeEmpty() }
    }

    private fun daos(): List<Dao> {
        val code = AppSources.production.associate { it.path to it.code() }
        return AppSources.production.flatMap { file ->
            (file.interfaces() + file.classes()).filter { it.hasAnnotationWithName("Dao") }.map { dao ->
                Dao(dao.name, dao.functions().map { DaoFunction(it.name, it.text.withoutComments()) }, otherCode = (code - file.path).values.toList())
            }
        }
    }

    private companion object {
        /** Tables whose rows go as soon as the server has them, each with why nothing is lost. */
        val QUEUES = mapOf(
            "PendingWriteEntity" to "the outbox (ADR 0027): a row is a copy to send, and what the user made stays in the feature's own store",
        )
    }
}