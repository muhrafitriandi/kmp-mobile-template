package com.yandey.kmplate.feature.registration.data.local

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.ErrorNotice
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.result.flatMap
import com.yandey.kmplate.core.network.connectivity.ConnectivityObserver
import com.yandey.kmplate.core.network.connectivity.ConnectivityStatus
import com.yandey.kmplate.feature.registration.data.remote.RegistrationApiCodes
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.koin.core.annotation.Single

/**
 * Stands in for a backend's "create profile" endpoint (the sample has no backend, ADR 0013). Like a real one, it checks more
 * than the client can: a username taken by now, a reserved word in it, a disposable email domain. A refusal comes back exactly
 * as `safeApiCall` hands over the backend's error envelope, a `VALIDATION_ERROR` with one field error per input and the
 * server's own text, so the screen shows the API's words. A username containing [PAUSED_WORD] is answered with an error that
 * brings its own sheet. Replace it with a remote data source in a real app.
 *
 * Like a real request it fails with `NO_INTERNET` while the device is offline (the stand-in has no request to fail, so it asks
 * [ConnectivityObserver]). Like an idempotent endpoint it answers a repeated request key with its first answer and creates
 * nothing again (ADR 0027): a retry after a lost response never saves twice. One instance, the backend's memory.
 */
@Single
internal class ProfileServiceLocalDataSource(
    private val takenUsernames: TakenUsernamesLocalDataSource,
    private val connectivity: ConnectivityObserver,
) {
    private val mutex = Mutex()
    private val answers = mutableMapOf<String, EmptyResult<DataError>>()
    private val createdUsernames = mutableListOf<String>()

    /** Every profile the backend created, in order. */
    val created: List<String> get() = createdUsernames.toList()

    /** Creates the profile, unless [requestKey] was answered before: then that answer, and nothing is created. */
    suspend fun create(
        username: String,
        email: String,
        registered: String?,
        requestKey: String,
    ): EmptyResult<DataError> = if (connectivity.status.value == ConnectivityStatus.UNAVAILABLE) {
        Result.Failure(DataError.Network.NO_INTERNET)
    } else {
        mutex.withLock { answers[requestKey] ?: check(username, email, registered).also { answer -> remember(requestKey, username, answer) } }
    }

    private suspend fun check(
        username: String,
        email: String,
        registered: String?,
    ): EmptyResult<DataError> = takenUsernames.isTaken(username).flatMap { taken ->
        if (PAUSED_WORD in username) return@flatMap Result.Failure(PAUSED)
        val fieldErrors = listOfNotNull(
            usernameError(username, taken || username == registered || username in createdUsernames)?.let { DataError.Api.FieldError(USERNAME_FIELD, it) },
            emailError(email)?.let { DataError.Api.FieldError(EMAIL_FIELD, it) },
        )
        if (fieldErrors.isEmpty()) Result.Success(Unit) else Result.Failure(rejected(fieldErrors))
    }

    // A device failure (the lookup's) isn't the server's answer: the same key may be sent again.
    private fun remember(
        requestKey: String,
        username: String,
        answer: EmptyResult<DataError>,
    ) {
        if (answer is Result.Failure && answer.error is DataError.Local) return
        answers[requestKey] = answer
        if (answer is Result.Success) createdUsernames += username
    }

    private fun usernameError(username: String, taken: Boolean): String? = when {
        taken -> USERNAME_TAKEN_MESSAGE
        RESERVED_WORD in username -> USERNAME_RESERVED_MESSAGE
        else -> null
    }

    private fun emailError(email: String): String? = DISPOSABLE_EMAIL_MESSAGE.takeIf { email.substringAfterLast('@') in DISPOSABLE_DOMAINS }

    companion object {
        /** The backend's input names, `details[].type` in its envelope. */
        const val USERNAME_FIELD: String = "username"
        const val EMAIL_FIELD: String = "email"

        const val RESERVED_WORD: String = "admin"
        val DISPOSABLE_DOMAINS: Set<String> = setOf("mailinator.com", "trashmail.com")

        /** The server's texts: the screen shows them as they are, so they are written for users (and only in English). */
        const val USERNAME_TAKEN_MESSAGE: String = "Someone took this username a moment ago. Pick another one."
        const val USERNAME_RESERVED_MESSAGE: String = "Usernames containing \"admin\" are reserved."
        const val DISPOSABLE_EMAIL_MESSAGE: String = "Disposable email addresses aren't accepted. Use a permanent one."

        const val PAUSED_WORD: String = "paused"

        /** The answer for a username containing [PAUSED_WORD]: an error with the backend's own sheet (`display` in its envelope). */
        val PAUSED: DataError.Api = DataError.Api(
            code = RegistrationApiCodes.SIGN_UPS_PAUSED,
            notice = ErrorNotice(
                title = "Sign-ups are paused",
                description = "We're upgrading our servers. Your details are still in the form, so you can try again in a moment.",
                primary = ErrorNotice.Button("Try again", ErrorNotice.Action.Retry),
                secondary = ErrorNotice.Button("Read more", ErrorNotice.Action.OpenUrl("https://www.spaceflightnewsapi.net")),
            ),
        )

        fun rejected(fieldErrors: List<DataError.Api.FieldError>): DataError.Api = DataError.Api(
            code = RegistrationApiCodes.VALIDATION_ERROR,
            message = fieldErrors.mapNotNull { it.message }.joinToString("\n"),
            fieldErrors = fieldErrors,
        )
    }
}