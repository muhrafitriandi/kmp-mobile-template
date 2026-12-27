package com.yandey.kmplate.core.platform.language

import com.yandey.kmplate.core.common.coroutines.AppDispatchers
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.storage.UserDataStore
import kotlinx.coroutines.withContext
import org.koin.core.annotation.Single

/** The chosen language, which mostly the system keeps: the app follows the phone again. */
@Single
internal class LanguageUserData(
    private val setting: LanguageSetting,
    private val dispatchers: AppDispatchers,
) : UserDataStore {
    override val name = "language"

    override suspend fun clear(): EmptyResult<DataError.Local> = withContext(dispatchers.main) {
        setting.select(null)
        Result.Success(Unit)
    }
}