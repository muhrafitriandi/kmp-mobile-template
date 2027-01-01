package com.yandey.kmplate.core.platform

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.yandey.kmplate.core.common.coroutines.AppDispatchers
import com.yandey.kmplate.core.common.file.LocalFile
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.result.flatMap
import com.yandey.kmplate.core.platform.file.HandedFileProvider
import kotlinx.coroutines.withContext
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Single
import java.io.File

/** [ExternalActions] through intents started from the application context. */
@Single
internal class ExternalActionsImpl(
    @Provided context: Context,
    private val dispatchers: AppDispatchers,
) : ExternalActions {
    private val appContext = context.applicationContext

    override fun openUrl(url: String): EmptyResult<ExternalActionError> = ExternalUrls.validate(url).flatMap { start(ExternalIntents.view(it)) }

    override fun shareText(text: String, subject: String?): EmptyResult<ExternalActionError> = start(ExternalIntents.shareText(text, subject))

    override suspend fun openFile(file: LocalFile): EmptyResult<ExternalActionError> = hand(file, ExternalIntents::viewFile)

    override suspend fun shareFile(file: LocalFile): EmptyResult<ExternalActionError> = hand(file, ExternalIntents::shareFile)

    private suspend fun hand(file: LocalFile, intentFor: (Uri, String) -> Intent): EmptyResult<ExternalActionError> {
        val address = withContext(dispatchers.io) { if (File(file.path).exists()) HandedFileProvider.addressOf(appContext, file) else null }
        return if (address == null) Result.Failure(ExternalActionError.FileGone) else start(intentFor(address, file.mimeType))
    }

    override fun openAppSettings(): EmptyResult<ExternalActionError> = start(ExternalIntents.appSettings(appContext.packageName))

    override fun openSystemSettings(page: SystemSettingsPage): EmptyResult<ExternalActionError> {
        val opened = start(ExternalIntents.systemSettings(page))
        // Not every manufacturer has a page for adding a fingerprint or face.
        return if (opened is Result.Failure && page == SystemSettingsPage.Biometrics) start(ExternalIntents.securitySettings()) else opened
    }

    private fun start(intent: Intent): EmptyResult<ExternalActionError> = try {
        appContext.startActivity(intent)
        Result.Success(Unit)
    } catch (_: ActivityNotFoundException) {
        Result.Failure(ExternalActionError.NoHandler)
    } catch (_: SecurityException) {
        Result.Failure(ExternalActionError.NoHandler) // the target isn't exported to this app
    }
}