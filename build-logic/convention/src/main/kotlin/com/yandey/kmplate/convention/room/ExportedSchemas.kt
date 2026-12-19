package com.yandey.kmplate.convention.room

import groovy.json.JsonSlurper

/** One version of a database, as Room exported it: the SQL that creates it, in the order Room runs it. */
data class ExportedSchema(
    val database: String,
    val version: Int,
    val statements: List<String>,
)

/**
 * Reads Room's exported schema files (`schemas/<database class>/<version>.json`) and writes them as Kotlin, so a
 * migration test builds an old version from what Room exported instead of a hand-copied `CREATE TABLE`. Pure: unit-tested
 * without Gradle.
 */
object ExportedSchemas {
    private const val TABLE_NAME = "\${TABLE_NAME}"
    private const val VIEW_NAME = "\${VIEW_NAME}"

    /** The statements of one exported file: each table with its indices and triggers, then the views, then Room's setup. */
    fun parse(database: String, json: String): ExportedSchema {
        val root = JsonSlurper().parseText(json).asMap()
        val schema = root.getValue("database").asMap()
        val tables = schema.list("entities").flatMap { entity ->
            val table = entity.getValue("tableName") as String
            buildList {
                add(entity.sql().replace(TABLE_NAME, table))
                entity.list("indices").forEach { add(it.sql().replace(TABLE_NAME, table)) }
                entity.strings("contentSyncTriggers").forEach(::add)
            }
        }
        val views = schema.list("views").map { it.sql().replace(VIEW_NAME, it.getValue("viewName") as String) }
        return ExportedSchema(
            database = database,
            version = (schema.getValue("version") as Number).toInt(),
            statements = tables + views + schema.strings("setupQueries"),
        )
    }

    /**
     * `ExportedSchemas.kt`: every exported version of every database, keyed by the database's qualified class name, then
     * the version. An empty map when nothing is exported yet (a fresh shell before its first build).
     */
    fun kotlinSource(packageName: String, schemas: List<ExportedSchema>): String {
        val databases = schemas.groupBy { it.database }.toSortedMap().entries.joinToString("") { (database, versions) ->
            val byVersion = versions.sortedBy { it.version }.joinToString("") { schema ->
                val statements = schema.statements.joinToString("") { "            ${it.kotlinString()},\n" }
                "        ${schema.version} to listOf(\n$statements        ),\n"
            }
            "    ${database.kotlinString()} to mapOf(\n$byVersion    ),\n"
        }
        return """
            |// Generated from schemas/*/*.json by the Room convention plugin (build-logic). Don't edit: Room exports the
            |// schemas when the database compiles, and this file follows them.
            |package $packageName
            |
            |/** The SQL Room exported for each database version: database class → version → statements. */
            |internal val exportedSchemas: Map<String, Map<Int, List<String>>> = ${if (databases.isEmpty()) "emptyMap()" else "mapOf(\n$databases)"}
            |
        """.trimMargin()
    }

    private fun String.kotlinString(): String = "\"" + replace("\\", "\\\\").replace("\"", "\\\"").replace("$", "\\$") + "\""

    @Suppress("UNCHECKED_CAST")
    private fun Any?.asMap(): Map<String, Any?> = this as Map<String, Any?>

    private fun Map<String, Any?>.sql(): String = getValue("createSql") as String

    private fun Map<String, Any?>.list(key: String): List<Map<String, Any?>> = (this[key] as List<*>?).orEmpty().map { it.asMap() }

    private fun Map<String, Any?>.strings(key: String): List<String> = (this[key] as List<*>?).orEmpty().map { it as String }
}