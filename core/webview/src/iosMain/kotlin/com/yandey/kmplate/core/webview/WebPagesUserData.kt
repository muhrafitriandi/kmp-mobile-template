package com.yandey.kmplate.core.webview

import com.yandey.kmplate.core.common.coroutines.AppDispatchers
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.storage.UserDataStore
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.koin.core.annotation.Single
import platform.Foundation.NSDate
import platform.Foundation.distantPast
import platform.WebKit.WKWebsiteDataStore
import kotlin.coroutines.resume

/** What web pages keep: cookies, their own storage and the web view's cache. */
@Single
internal class WebPagesUserData(private val dispatchers: AppDispatchers) : UserDataStore {
    override val name = "web pages"

    override suspend fun clear(): EmptyResult<DataError.Local> = withContext(dispatchers.main) {
        suspendCancellableCoroutine { done ->
            WKWebsiteDataStore.defaultDataStore().removeDataOfTypes(WKWebsiteDataStore.allWebsiteDataTypes(), modifiedSince = NSDate.distantPast) {
                done.resume(Result.Success(Unit))
            }
        }
    }
}