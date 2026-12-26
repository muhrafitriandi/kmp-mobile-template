package com.yandey.kmplate.core.platform.file

import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import com.yandey.kmplate.core.common.report.UnexpectedFailures

/** Android's photo picker and its document picker. */
@Composable
actual fun rememberFilePicker(onPicked: (PickedFile) -> Unit): FilePicker {
    val currentOnPicked by rememberUpdatedState(onPicked)
    val report = { uri: Uri? -> if (uri != null) currentOnPicked(PickedFile(uri.toString())) }
    val photos = rememberLauncherForActivityResult(PickVisualMedia(), report)
    val documents = rememberLauncherForActivityResult(OpenDocument(), report)
    return remember(photos, documents) {
        FilePicker { kind ->
            when (kind) {
                PickableFiles.Photo -> photos.launchSafely(PickVisualMediaRequest(PickVisualMedia.ImageOnly))
                is PickableFiles.Document -> documents.launchSafely(kind.mimeTypes.toTypedArray())
            }
        }
    }
}

/** A device without any picker (some TVs, a locked-down work profile): nothing opens, and it is reported. */
private fun <I> ActivityResultLauncher<I>.launchSafely(input: I) = try {
    launch(input)
} catch (e: ActivityNotFoundException) {
    UnexpectedFailures.report(e)
}