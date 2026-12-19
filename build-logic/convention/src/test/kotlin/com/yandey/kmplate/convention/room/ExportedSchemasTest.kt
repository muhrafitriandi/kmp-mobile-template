package com.yandey.kmplate.convention.room

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ExportedSchemasTest {
    @Test
    fun aSchema_isEachTableWithItsIndicesAndTriggers_thenTheViews_thenRoomsSetup() {
        val schema = ExportedSchemas.parse(DATABASE, SCHEMA)

        assertEquals(2, schema.version)
        assertEquals(
            listOf(
                "CREATE TABLE IF NOT EXISTS `notes` (`id` INTEGER NOT NULL, PRIMARY KEY(`id`))",
                "CREATE INDEX IF NOT EXISTS `index_notes_id` ON `notes` (`id`)",
                "CREATE TRIGGER sync AFTER INSERT ON notes BEGIN SELECT 1; END",
                "CREATE TABLE IF NOT EXISTS `tags` (`name` TEXT NOT NULL, PRIMARY KEY(`name`))",
                "CREATE VIEW `note_ids` AS SELECT id FROM notes",
                "CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)",
                "INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, 'abc')",
            ),
            schema.statements,
        )
    }

    @Test
    fun theSource_listsTheVersionsInOrder_andEscapesWhatKotlinWouldRead() {
        val source = ExportedSchemas.kotlinSource(
            packageName = "com.example.db",
            schemas = listOf(
                ExportedSchema(DATABASE, version = 2, statements = listOf("SELECT '\$x' AS \"q\"")),
                ExportedSchema(DATABASE, version = 1, statements = listOf("SELECT 1")),
            ),
        )

        assertTrue(source.startsWith("// Generated"))
        assertTrue("package com.example.db\n" in source)
        assertTrue(source.indexOf("1 to listOf(") < source.indexOf("2 to listOf("))
        assertTrue("\"SELECT '\\\$x' AS \\\"q\\\"\"," in source)
    }

    @Test
    fun nothingExported_isAnEmptyMap() {
        val source = ExportedSchemas.kotlinSource(packageName = "com.example.db", schemas = emptyList())

        assertTrue("exportedSchemas: Map<String, Map<Int, List<String>>> = emptyMap()\n" in source)
    }

    private companion object {
        const val DATABASE = "com.example.db.NotesDatabase"

        val SCHEMA = """
            {
              "formatVersion": 1,
              "database": {
                "version": 2,
                "identityHash": "abc",
                "entities": [
                  {
                    "tableName": "notes",
                    "createSql": "CREATE TABLE IF NOT EXISTS `${'$'}{TABLE_NAME}` (`id` INTEGER NOT NULL, PRIMARY KEY(`id`))",
                    "indices": [
                      { "name": "index_notes_id", "createSql": "CREATE INDEX IF NOT EXISTS `index_notes_id` ON `${'$'}{TABLE_NAME}` (`id`)" }
                    ],
                    "contentSyncTriggers": ["CREATE TRIGGER sync AFTER INSERT ON notes BEGIN SELECT 1; END"]
                  },
                  { "tableName": "tags", "createSql": "CREATE TABLE IF NOT EXISTS `${'$'}{TABLE_NAME}` (`name` TEXT NOT NULL, PRIMARY KEY(`name`))" }
                ],
                "views": [
                  { "viewName": "note_ids", "createSql": "CREATE VIEW `${'$'}{VIEW_NAME}` AS SELECT id FROM notes" }
                ],
                "setupQueries": [
                  "CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)",
                  "INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, 'abc')"
                ]
              }
            }
        """.trimIndent()
    }
}