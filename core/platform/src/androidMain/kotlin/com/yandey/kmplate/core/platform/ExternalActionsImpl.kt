package com.yandey.kmplate.core.platform

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.result.flatMap
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Single

/** [ExternalActions] through intents started from the application context. */
@Single
internal class ExternalActionsImpl(@Provided context: Context) : ExternalActions {
    private val appContext = context.applicationContext

    override fun openUrl(url: String): EmptyResult<ExternalActionError> = ExternalUrls.validate(url).flatMap { start(ExternalIntents.view(it)) }

    override fun shareText(text: String, subject: String?): EmptyResult<ExternalActionError> = start(ExternalIntents.shareText(text, subject))

    override fun openAppSettings(): EmptyResult<ExternalActionError> = start(ExternalIntents.appSettings(appContext.packageName))

    override fun openSystemSettings(page: SystemSettingsPage): EmptyResult<ExternalActionError> = start(ExternalIntents.systemSettings(page))

    private fun start(intent: Intent): EmptyResult<ExternalActionError> = try {
        appContext.startActivity(intent)
        Result.Success(Unit)
    } catch (_: ActivityNotFoundException) {
        Result.Failure(ExternalActionError.NoHandler)
    } catch (_: SecurityException) {
        Result.Failure(ExternalActionError.NoHandler) // the target isn't exported to this app
    }
}