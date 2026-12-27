package com.yandey.kmplate.core.platform

import com.yandey.kmplate.core.common.coroutines.AppDispatchers
import com.yandey.kmplate.core.common.file.LocalFile
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.result.flatMap
import com.yandey.kmplate.core.platform.file.HandedFiles
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import kotlinx.coroutines.withContext
import org.koin.core.annotation.Single
import platform.CoreGraphics.CGRectMake
import platform.Foundation.NSURL
import platform.Foundation.setValue
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenSettingsURLString
import platform.UIKit.UIDocumentInteractionController
import platform.UIKit.UIDocumentInteractionControllerDelegateProtocol
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene
import platform.UIKit.popoverPresentationController
import platform.darwin.NSObject

/** [ExternalActions] through `UIApplication` and a share sheet presented over the top view controller. */
@Single
internal class ExternalActionsImpl(
    private val handed: HandedFiles,
    private val dispatchers: AppDispatchers,
) : ExternalActions {
    /** UIKit doesn't keep the open preview alive. */
    private var openPreview: UIDocumentInteractionController? = null

    override fun openUrl(url: String): EmptyResult<ExternalActionError> = ExternalUrls.validate(url).flatMap(::open)

    override fun shareText(text: String, subject: String?): EmptyResult<ExternalActionError> {
        val sheet = UIActivityViewController(activityItems = listOf(text), applicationActivities = null)
        if (subject != null) sheet.setValue(subject, forKey = "subject")
        return present(sheet)
    }

    override suspend fun openFile(file: LocalFile): EmptyResult<ExternalActionError> = hand(file, ::preview)

    override suspend fun shareFile(file: LocalFile): EmptyResult<ExternalActionError> = hand(file, ::share)

    private suspend fun hand(file: LocalFile, show: (NSURL) -> EmptyResult<ExternalActionError>): EmptyResult<ExternalActionError> {
        val url = withContext(dispatchers.io) { handed.add(file) } ?: return Result.Failure(ExternalActionError.FileGone)
        return withContext(dispatchers.main) { show(url) }
    }

    private fun preview(url: NSURL): EmptyResult<ExternalActionError> {
        val controller = UIDocumentInteractionController.interactionControllerWithURL(url)
        controller.delegate = previewDelegate
        openPreview = controller
        // iOS has no preview for every type: the share sheet lists the apps that can read it.
        return if (controller.presentPreviewAnimated(true)) Result.Success(Unit) else share(url)
    }

    private fun share(url: NSURL): EmptyResult<ExternalActionError> = present(UIActivityViewController(activityItems = listOf(url), applicationActivities = null))

    private fun present(sheet: UIActivityViewController): EmptyResult<ExternalActionError> {
        val presenter = topViewController() ?: return Result.Failure(ExternalActionError.NoHandler)
        sheet.anchorTo(presenter)
        presenter.presentViewController(sheet, animated = true, completion = null)
        return Result.Success(Unit)
    }

    private val previewDelegate = object : NSObject(), UIDocumentInteractionControllerDelegateProtocol {
        override fun documentInteractionControllerViewControllerForPreview(controller: UIDocumentInteractionController): UIViewController =
            topViewController() ?: UIViewController()

        override fun documentInteractionControllerDidEndPreview(controller: UIDocumentInteractionController) {
            openPreview = null
        }
    }

    override fun openAppSettings(): EmptyResult<ExternalActionError> = open(UIApplicationOpenSettingsURLString)

    override fun openSystemSettings(page: SystemSettingsPage): EmptyResult<ExternalActionError> = Result.Failure(ExternalActionError.NoHandler)

    private fun open(url: String): EmptyResult<ExternalActionError> {
        val nsUrl = NSURL.URLWithString(url) ?: return Result.Failure(ExternalActionError.UnsupportedUrl)
        UIApplication.sharedApplication.openURL(nsUrl, options = emptyMap<Any?, Any>(), completionHandler = null)
        return Result.Success(Unit)
    }
}

/** The view controller on screen: the key window's root, then whatever it presents. */
internal fun topViewController(): UIViewController? {
    val window = UIApplication.sharedApplication.connectedScenes
        .filterIsInstance<UIWindowScene>()
        .flatMap { scene -> scene.windows.filterIsInstance<UIWindow>() }
        .firstOrNull { it.isKeyWindow() }
    var top = window?.rootViewController
    while (top?.presentedViewController != null) top = top.presentedViewController
    return top
}

/** On iPad a share sheet is a popover and needs an anchor: the middle of the presenting screen, with no arrow. */
@OptIn(ExperimentalForeignApi::class)
private fun UIActivityViewController.anchorTo(presenter: UIViewController) {
    val popover = popoverPresentationController ?: return
    val view = presenter.view
    popover.sourceView = view
    popover.sourceRect = view.bounds.useContents { CGRectMake(size.width / 2, size.height / 2, 0.0, 0.0) }
    popover.permittedArrowDirections = 0u
}