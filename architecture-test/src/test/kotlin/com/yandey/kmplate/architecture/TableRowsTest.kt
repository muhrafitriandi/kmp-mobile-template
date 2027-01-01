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
            // Without the empty shell's placeholder, which nothing writes to.
            .filter { it.hasAnnotationWithName("Entity") && it.name != "PlaceholderEntity" }
            .map { Table(it.name, it.text.withoutComments()) }

        val problems = TableRows(tables, daos()).problems()

        withClue(problems.joinToString("\n", prefix = "Rows that may stay forever (kmp-data-layer, \"How rows go away\"):\n")) { problems.shouldBeEmpty() }
    }

    private fun daos(): List<Dao> {
        val code = AppSources.production.associate { it.path to it.code() }
        return AppSources.production.flatMap { file ->
            (file.interfaces() + file.classes()).filter { it.hasAnnotationWithName("Dao") }.map { dao ->
                Dao(dao.name, dao.functions().map { DaoFunction(it.name, it.text.withoutComments()) }, otherCode = (code - file.path).values.toList())
            }
        }
    }
}