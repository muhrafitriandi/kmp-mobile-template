package com.yandey.kmplate.core.testing.platform

import com.yandey.kmplate.core.common.file.LocalFile
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.platform.ExternalActionError
import com.yandey.kmplate.core.platform.ExternalActions
import com.yandey.kmplate.core.platform.ExternalUrls
import com.yandey.kmplate.core.platform.SystemSettingsPage

/**
 * Records every call in [calls] ("openUrl https://…", "shareText … | subject", "openFile …", "shareFile …", "openAppSettings", "openSystemSettings …") and answers with
 * [nextResult]. [openUrl] checks the URL as the real one does, so an unsupported URL fails here too.
 */
class FakeExternalActions : ExternalActions {
    /** The calls so far, oldest first. */
    val calls = mutableListOf<String>()

    /** What the next call returns once its input is valid. */
    var nextResult: EmptyResult<ExternalActionError> = Result.Success(Unit)

    override fun openUrl(url: String): EmptyResult<ExternalActionError> {
        calls += "openUrl $url"
        return when (val valid = ExternalUrls.validate(url)) {
            is Result.Success -> nextResult
            is Result.Failure -> valid
        }
    }

    override fun shareText(text: String, subject: String?): EmptyResult<ExternalActionError> {
        calls += if (subject == null) "shareText $text" else "shareText $text | $subject"
        return nextResult
    }

    override suspend fun openFile(file: LocalFile): EmptyResult<ExternalActionError> {
        calls += "openFile ${file.name}"
        return nextResult
    }

    override suspend fun shareFile(file: LocalFile): EmptyResult<ExternalActionError> {
        calls += "shareFile ${file.name}"
        return nextResult
    }

    override fun openAppSettings(): EmptyResult<ExternalActionError> {
        calls += "openAppSettings"
        return nextResult
    }

    override fun openSystemSettings(page: SystemSettingsPage): EmptyResult<ExternalActionError> {
        calls += "openSystemSettings $page"
        return nextResult
    }
}