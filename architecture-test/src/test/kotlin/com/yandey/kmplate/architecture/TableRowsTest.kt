package com.yandey.kmplate.architecture

import com.yandey.kmplate.architecture.AppSources.code
import io.kotest.assertions.withClue
import io.kotest.matchers.collections.shouldBeEmpty
import kotlin.test.Test

/** Every table says how its rows go away, and a DAO has the query for it (kmp-data-layer, "How rows go away"). */
class TableRowsTest {
    /** Without the empty shell's placeholder, which no DAO writes to. */
    private val entities by lazy { AppSources.productionClasses.filter { it.hasAnnotationWithName("Entity") && it.name != "PlaceholderEntity" } }

    /** The conditions of every query that deletes, by table: empty for one that deletes all rows. */
    private val deletions by lazy {
        AppSources.production.filter { it.nameWithExtension.endsWith("Dao.kt") }
            .flatMap { DELETE.findAll(it.code()) }
            .groupBy({ it.groupValues[1] }, { it.groupValues[2] })
    }

    @Test
    fun everyTable_saysHowItsRowsGoAway() {
        withClue("Add @RowsLiveUntil(…): without an answer the table only grows") {
            entities.filter { endsOf(it.text).isEmpty() }.map { it.name }.shouldBeEmpty()
        }
    }

    @Test
    fun everyTable_hasAQueryThatDoesWhatItSays() {
        withClue("The table's DAO has no DELETE query for this. TOO_OLD compares a time, the others delete rows") {
            entities.flatMap { entity -> endsOf(entity.text).filterNot { end -> isDone(end, entity.text) }.map { "${entity.name}: $it" } }.shouldBeEmpty()
        }
    }

    private fun isDone(end: String, entity: String): Boolean {
        val conditions = deletions[TABLE.find(entity)?.groupValues?.get(1)].orEmpty()
        return when (end) {
            "TOO_OLD" -> conditions.any { '<' in it }

            // A table of one row is overwritten.
            "REPLACED" -> conditions.isNotEmpty() || "SINGLE_ROW_ID" in entity

            else -> conditions.isNotEmpty()
        }
    }

    private fun endsOf(entity: String): List<String> = ANNOTATION.find(entity)?.let { END.findAll(it.value) }.orEmpty().map { it.groupValues[1] }.toList()

    private companion object {
        val ANNOTATION = Regex("""@RowsLiveUntil\([^)]*\)""")
        val END = Regex("""RowEnd\.(\w+)""")
        val TABLE = Regex("""tableName = "(\w+)"""")
        val DELETE = Regex("""DELETE FROM `?(\w+)`?([^"]*)"""")
    }
}