package com.yandey.kmplate.core.platform

import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Error

/**
 * Hands the user over to another app: a browser, the share sheet, the system settings. Every call returns at once: a
 * success means the system accepted the request, not that the user finished anything. Call it from the main thread (a
 * ViewModel's scope is): iOS presents UIKit screens.
 */
interface ExternalActions {
    /**
     * Opens [url] in the app that handles it, outside this app: a browser for `https`, the mail app for `mailto`. Only
     * the schemes in [ExternalUrls.ALLOWED_SCHEMES] are opened; anything else is an [ExternalActionError.UnsupportedUrl].
     */
    fun openUrl(url: String): EmptyResult<ExternalActionError>

    /** Shows the system share sheet for [text]. [subject] is the title some targets (mail) use. */
    fun shareText(text: String, subject: String? = null): EmptyResult<ExternalActionError>

    /** Opens this app's page in the system settings: permissions, notifications, background refresh. */
    fun openAppSettings(): EmptyResult<ExternalActionError>

    /** Whether the system has a page for this app's language ([openLanguageSettings]): always on iOS, from Android 13. Before, the app follows the phone. */
    val hasLanguageSettings: Boolean

    /** Opens the system's page where the user picks this app's language, apart from the phone's (ADR 0039). On iOS it is the app's page. */
    fun openLanguageSettings(): EmptyResult<ExternalActionError>

    /** Opens [page] of the system settings. iOS lets no app do that: always [ExternalActionError.NoHandler] there. */
    fun openSystemSettings(page: SystemSettingsPage): EmptyResult<ExternalActionError>
}

/** The pages of the system settings [ExternalActions.openSystemSettings] can open. */
enum class SystemSettingsPage {
    /** Android's developer options. */
    DeveloperOptions,

    /** The list of installed apps, where one can be removed. */
    InstalledApps,
}

/** Why an external action didn't start. */
sealed interface ExternalActionError : Error {
    /** The URL is malformed or its scheme isn't allowed (`file:`, `intent:`, a custom scheme). */
    data object UnsupportedUrl : ExternalActionError

    /** No installed app can handle it, or the system refused it. */
    data object NoHandler : ExternalActionError
}