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
}