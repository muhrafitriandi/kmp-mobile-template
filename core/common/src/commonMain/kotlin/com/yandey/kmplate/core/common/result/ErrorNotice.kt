package com.yandey.kmplate.core.common.result

/**
 * What the backend wants the user to read about an error, and do about it: the `display` block of its error envelope. The
 * app shows it as a sheet. Everything is optional, and the app fills in what is missing.
 *
 * @property title What happened, written for users.
 * @property description Why, and what the user can do.
 * @property imageUrl An `https` picture.
 * @property primary The main button.
 * @property secondary The other button.
 */
data class ErrorNotice(
    val title: String? = null,
    val description: String? = null,
    val imageUrl: String? = null,
    val primary: Button? = null,
    val secondary: Button? = null,
) {
    /**
     * A button of the notice.
     *
     * @property label Its text, or null for the app's own text for [action].
     * @property action What it does.
     */
    data class Button(
        val label: String?,
        val action: Action,
    )

    /** What a button can do. The backend chooses from this list and can't make the app do anything else. */
    sealed interface Action {
        /** Closes the sheet. */
        data object Dismiss : Action

        /** Closes the sheet and runs the failed call again. */
        data object Retry : Action

        /**
         * Opens a page outside the app.
         *
         * @property url The page. The app checks its scheme before it opens it.
         */
        data class OpenUrl(val url: String) : Action

        /**
         * Opens a screen of the app.
         *
         * @property link A deep link. The app ignores one that none of its parsers knows.
         */
        data class OpenLink(val link: String) : Action
    }
}