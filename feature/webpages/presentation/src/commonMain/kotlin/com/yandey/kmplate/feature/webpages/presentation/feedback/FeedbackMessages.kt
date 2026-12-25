package com.yandey.kmplate.feature.webpages.presentation.feedback

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** What `feedback.html` tells the app. The `@SerialName` is the message's `type` in the page's script. */
@Serializable
internal sealed interface FromFeedbackPage {
    /** The page runs and can be spoken to. */
    @Serializable
    @SerialName("ready")
    data object Ready : FromFeedbackPage

    @Serializable
    @SerialName("rated")
    data class Rated(val stars: Int) : FromFeedbackPage
}

/** What the app tells `feedback.html`. */
@Serializable
internal sealed interface ToFeedbackPage {
    /** The page has no texts or colors of its own: they are the app's, in the user's language and theme. */
    @Serializable
    @SerialName("show")
    data class Show(
        val question: String,
        val dark: Boolean,
    ) : ToFeedbackPage

    /** Forget the rating. */
    @Serializable
    @SerialName("clear")
    data object Clear : ToFeedbackPage
}