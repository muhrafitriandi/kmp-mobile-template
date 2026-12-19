package com.yandey.kmplate.core.database

import androidx.room3.RoomDatabase
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/**
 * Writes database [T] at [version] as that version of the app did: the SQL Room exported for it (`core/database/schemas`,
 * generated into [exportedSchemas] by the Room convention plugin), then `user_version`. A migration test inserts old rows,
 * closes the connection and opens the file with the current database, which must migrate it.
 */
internal inline fun <reified T : RoomDatabase> SQLiteConnection.createExportedSchema(version: Int) {
    val database = checkNotNull(T::class.qualifiedName)
    val statements = checkNotNull(exportedSchemas[database]?.get(version)) {
        "No exported schema for $database version $version in core/database/schemas: build the version first, so Room exports it"
    }
    statements.forEach { execSQL(it) }
    execSQL("PRAGMA user_version = $version")
}