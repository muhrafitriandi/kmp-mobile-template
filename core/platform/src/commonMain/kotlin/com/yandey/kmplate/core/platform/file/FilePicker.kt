package com.yandey.kmplate.core.platform.file

import androidx.compose.runtime.Composable

/** What the user may pick. */
sealed interface PickableFiles {
    /** A photo from the photo library. On iOS a photo in Apple's own format arrives as a JPEG, which every server can read. */
    data object Photo : PickableFiles

    /** Any file, on the device or in a cloud drive, of one of [mimeTypes]: `application/pdf`, or a whole family such as `image` followed by a slash and a star. */
    data class Document(val mimeTypes: Set<String>) : PickableFiles
}

/** Opens the system's own picker, which shows the user's files without giving the app access to them: no permission. */
fun interface FilePicker {
    /** Shows the picker for one file of [kind]. When the user closes it without a choice, nothing is reported. */
    fun pick(kind: PickableFiles)
}

/**
 * The system's picker for this screen. Call it in the Entry, open it from an effect, and send the choice to the ViewModel
 * as an event, which copies it with [PickedFiles]. On Android the choice arrives also when the system ended the app
 * while the picker was open.
 */
@Composable
expect fun rememberFilePicker(onPicked: (PickedFile) -> Unit): FilePicker