package com.yandey.kmplate.core.database

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.storage.UserDataStore
import org.koin.core.annotation.Single

/** Every row of every table, writes that wait to be sent included. Screens that observe a table see it empty. */
@Single
internal class DatabaseUserData(private val database: AppDatabase) : UserDataStore {
    override val name = "database"

    override suspend fun clear(): EmptyResult<DataError.Local> = safeDbCall { database.clearAllTables() }
}