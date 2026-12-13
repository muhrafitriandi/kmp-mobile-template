package com.yandey.kmplate.feature.registration.data.local

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.result.flatMap
import com.yandey.kmplate.feature.registration.data.remote.RegistrationApiCodes
import org.koin.core.annotation.Factory

/**
 * Stands in for a backend's "create profile" endpoint (the sample has no backend, ADR 0013). Like a real one, it checks more
 * than the client can: a username taken by now, a reserved word in it, a disposable email domain. A refusal comes back exactly
 * as `safeApiCall` hands over the backend's error envelope, a `VALIDATION_ERROR` with one field error per input and the
 * server's own text, so the screen shows the API's words. Replace it with a remote data source in a real app.
 */
@Factory
internal class ProfileServiceLocalDataSource(private val takenUsernames: TakenUsernamesLocalDataSource) {
    suspend fun create(
        username: String,
        email: String,
        registered: String?,
    ): EmptyResult<DataError> = takenUsernames.isTaken(username).flatMap { taken ->
        val fieldErrors = listOfNotNull(
            usernameError(username, taken || username == registered)?.let { DataError.Api.FieldError(USERNAME_FIELD, it) },
            emailError(email)?.let { DataError.Api.FieldError(EMAIL_FIELD, it) },
        )
        if (fieldErrors.isEmpty()) Result.Success(Unit) else Result.Failure(rejected(fieldErrors))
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

        fun rejected(fieldErrors: List<DataError.Api.FieldError>): DataError.Api = DataError.Api(
            code = RegistrationApiCodes.VALIDATION_ERROR,
            message = fieldErrors.mapNotNull { it.message }.joinToString("\n"),
            fieldErrors = fieldErrors,
        )
    }
}