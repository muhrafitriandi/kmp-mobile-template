package com.yandey.kmplate.core.platform

import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.result.flatMap
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import org.koin.core.annotation.Single
import platform.CoreGraphics.CGRectMake
import platform.Foundation.NSURL
import platform.Foundation.setValue
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenSettingsURLString
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene
import platform.UIKit.popoverPresentationController

/** [ExternalActions] through `UIApplication` and a share sheet presented over the top view controller. */
@Single
internal class ExternalActionsImpl : ExternalActions {
    override fun openUrl(url: String): EmptyResult<ExternalActionError> = ExternalUrls.validate(url).flatMap(::open)

    override fun shareText(text: String, subject: String?): EmptyResult<ExternalActionError> {
        val presenter = topViewController() ?: return Result.Failure(ExternalActionError.NoHandler)
        val sheet = UIActivityViewController(activityItems = listOf(text), applicationActivities = null)
        if (subject != null) sheet.setValue(subject, forKey = "subject")
        sheet.anchorTo(presenter)
        presenter.presentViewController(sheet, animated = true, completion = null)
        return Result.Success(Unit)
    }

    override fun openAppSettings(): EmptyResult<ExternalActionError> = open(UIApplicationOpenSettingsURLString)

    override val hasLanguageSettings: Boolean = true

    override fun openLanguageSettings(): EmptyResult<ExternalActionError> = openAppSettings()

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