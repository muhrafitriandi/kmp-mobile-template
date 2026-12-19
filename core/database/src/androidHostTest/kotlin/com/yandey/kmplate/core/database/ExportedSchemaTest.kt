package com.yandey.kmplate.core.database

// sample:file articles (the articles tables' migration; remove-samples.sh deletes it with them)

import io.kotest.matchers.shouldBe
import java.io.File
import kotlin.test.Test

/** The hand-written old schemas of `AppDatabaseMigrationIntegrationTest` are exactly what Room exported for that version. */
class ExportedSchemaTest {
    @Test
    fun schemaV1_matchesTheExportedJson() {
        val json = File("schemas/com.yandey.kmplate.core.database.AppDatabase/1.json").readText()
        val exported = Regex(""""createSql": "([^"]*)"""").find(json)!!.groupValues[1].replace("\${TABLE_NAME}", "articles")
        SchemaV1.CREATE_ARTICLES shouldBe exported
    }

    @Test
    fun schemaV2_matchesTheExportedJson() {
        val json = File("schemas/com.yandey.kmplate.core.database.AppDatabase/2.json").readText()
        val created = Regex(""""createSql": "([^"]*)"""").findAll(json).map { it.groupValues[1] }.toList()
        SchemaV2.CREATE_ARTICLE_PAGE_STATE shouldBe created[1].replace("\${TABLE_NAME}", "article_page_state")
    }

    @Test
    fun schemaV3_matchesTheExportedJson() {
        val json = File("schemas/com.yandey.kmplate.core.database.AppDatabase/3.json").readText()
        val created = Regex(""""createSql": "([^"]*)"""").findAll(json).map { it.groupValues[1] }.toList()
        SchemaV3.CREATE_TASK_RUN_LOG shouldBe created[2].replace("\${TABLE_NAME}", "task_run_log")
    }
}