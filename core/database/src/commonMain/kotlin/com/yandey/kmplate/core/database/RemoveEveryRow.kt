package com.yandey.kmplate.core.database

import androidx.room3.RoomDatabase
import androidx.room3.useWriterConnection
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.result.flatMap

/**
 * Empties every table, and the files behind them: SQLite keeps the text of a deleted row until its place is needed again,
 * and `clearAllTables` alone leaves it in the database file and its log. The last step writes the log into the database file
 * and cuts it to nothing. A failure means that something was still reading, so the text may still be there.
 */
internal suspend fun RoomDatabase.removeEveryRow(): EmptyResult<DataError.Local> = safeDbCall {
    clearAllTables()
    useWriterConnection { connection ->
        connection.usePrepared("PRAGMA wal_checkpoint(TRUNCATE)") { answer -> answer.step() && answer.getLong(BUSY) == 0L }
    }
}.flatMap { isCut -> if (isCut) Result.Success(Unit) else Result.Failure(DataError.Local.UNKNOWN) }

/** The first column of the answer: 1 when a reader or a writer kept SQLite from finishing. */
private const val BUSY = 0