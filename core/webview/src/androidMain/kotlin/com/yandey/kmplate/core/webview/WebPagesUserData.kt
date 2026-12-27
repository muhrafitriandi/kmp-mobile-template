package com.yandey.kmplate.core.webview

import android.content.Context
import android.webkit.CookieManager
import android.webkit.WebStorage
import android.webkit.WebView
import com.yandey.kmplate.core.common.coroutines.AppDispatchers
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.storage.UserDataStore
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Single
import java.io.File
import kotlin.coroutines.resume

/** What web pages keep: cookies, their own storage and the web view's cache. */
@Single
internal class WebPagesUserData(
    @Provided context: Context,
    private val dispatchers: AppDispatchers,
) : UserDataStore {
    private val app = context.applicationContext

    override val name = "web pages"

    override suspend fun clear(): EmptyResult<DataError.Local> {
        // Starting the web view takes a moment on the main thread: not for a user who never opened a page.
        val wasUsed = withContext(dispatchers.io) { File(app.dataDir, WEB_VIEW_FOLDER).exists() }
        if (wasUsed && WebView.getCurrentWebViewPackage() != null) withContext(dispatchers.main) { clearWebView() }
        return Result.Success(Unit)
    }

    private suspend fun clearWebView() {
        WebStorage.getInstance().deleteAllData()
        WebView(app).apply { clearCache(true) }.destroy() // one cache for the whole app
        val cookies = CookieManager.getInstance()
        suspendCancellableCoroutine { done -> cookies.removeAllCookies { done.resume(Unit) } }
        withContext(dispatchers.io) { cookies.flush() }
    }

    private companion object {
        /** Android makes it with the first web view. */
        const val WEB_VIEW_FOLDER = "app_webview"
    }
}