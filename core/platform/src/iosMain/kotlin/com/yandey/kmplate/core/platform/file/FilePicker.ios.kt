package com.yandey.kmplate.core.platform.file

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import com.yandey.kmplate.core.platform.topViewController
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.NSUUID
import platform.PhotosUI.PHPickerConfiguration
import platform.PhotosUI.PHPickerConfigurationAssetRepresentationModeCompatible
import platform.PhotosUI.PHPickerFilter
import platform.PhotosUI.PHPickerResult
import platform.PhotosUI.PHPickerViewController
import platform.PhotosUI.PHPickerViewControllerDelegateProtocol
import platform.UIKit.UIDocumentPickerDelegateProtocol
import platform.UIKit.UIDocumentPickerViewController
import platform.UIKit.UIViewController
import platform.UniformTypeIdentifiers.UTType
import platform.UniformTypeIdentifiers.UTTypeImage
import platform.UniformTypeIdentifiers.UTTypeItem
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

/** iOS's photo picker and its document picker, which both run outside the app. */
@Composable
actual fun rememberFilePicker(onPicked: (PickedFile) -> Unit): FilePicker {
    val currentOnPicked by rememberUpdatedState(onPicked)
    return remember { SystemPicker { currentOnPicked(it) } }
}

/** Remembered with the screen: the pickers hold their delegate only weakly. */
private class SystemPicker(onPicked: (PickedFile) -> Unit) : FilePicker {
    private val photoDelegate = PhotoDelegate(onPicked)
    private val documentDelegate = DocumentDelegate(onPicked)

    override fun pick(kind: PickableFiles) {
        topViewController()?.presentViewController(controllerFor(kind), animated = true, completion = null)
    }

    private fun controllerFor(kind: PickableFiles): UIViewController = when (kind) {
        PickableFiles.Photo -> PHPickerViewController(
            PHPickerConfiguration().apply {
                filter = PHPickerFilter.imagesFilter
                preferredAssetRepresentationMode = PHPickerConfigurationAssetRepresentationModeCompatible
            },
        ).apply { delegate = photoDelegate }

        is PickableFiles.Document -> UIDocumentPickerViewController(forOpeningContentTypes = kind.mimeTypes.map(::typeOf), asCopy = true)
            .apply { delegate = documentDelegate }
    }
}

private class PhotoDelegate(private val onPicked: (PickedFile) -> Unit) :
    NSObject(),
    PHPickerViewControllerDelegateProtocol {
    override fun picker(picker: PHPickerViewController, didFinishPicking: List<*>) {
        picker.dismissViewControllerAnimated(true, completion = null)
        val photo = (didFinishPicking.firstOrNull() as? PHPickerResult)?.itemProvider ?: return
        photo.loadFileRepresentationForTypeIdentifier(UTTypeImage.identifier) { url, _ ->
            // iOS deletes its file when this block returns. A photo that can't be loaded is reported as one that is gone.
            val kept = url?.moveToTemporary() ?: "${NSTemporaryDirectory()}missing-photo"
            dispatch_async(dispatch_get_main_queue()) { onPicked(PickedFile(kept)) }
        }
    }
}

private class DocumentDelegate(private val onPicked: (PickedFile) -> Unit) :
    NSObject(),
    UIDocumentPickerDelegateProtocol {
    override fun documentPicker(controller: UIDocumentPickerViewController, didPickDocumentsAtURLs: List<*>) {
        (didPickDocumentsAtURLs.firstOrNull() as? NSURL)?.path?.let { onPicked(PickedFile(it)) }
    }
}

/** The path of this file in a temporary folder of its own, with its name; null when it can't be moved. */
@OptIn(ExperimentalForeignApi::class)
private fun NSURL.moveToTemporary(): String? {
    val from = path ?: return null
    val folder = NSTemporaryDirectory() + NSUUID().UUIDString
    val target = "$folder/${from.substringAfterLast('/')}"
    val files = NSFileManager.defaultManager
    files.createDirectoryAtPath(folder, withIntermediateDirectories = true, attributes = null, error = null)
    return target.takeIf { files.moveItemAtPath(from, toPath = target, error = null) }
}

/** `image` with a star stands for every image; a type iOS doesn't know lets the user pick any file. */
internal fun typeOf(mimeType: String): UTType = when {
    mimeType == "image/*" -> UTTypeImage
    else -> UTType.typeWithMIMEType(mimeType) ?: UTTypeItem
}