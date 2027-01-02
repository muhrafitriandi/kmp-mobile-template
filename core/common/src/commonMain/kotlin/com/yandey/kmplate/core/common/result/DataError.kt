package com.yandey.kmplate.core.common.result

/** Technical failures. Feature errors wrap them (`<Feature>Error.Data`); see kmp-error-handling. */
sealed interface DataError : Error {
    /** Anything a remote call can produce: what the client observed, or what the server decided. */
    sealed interface Remote : DataError

    /** What the client observed (HTTP status without a readable envelope, no connection, bad payload). */
    enum class Network : Remote {
        BAD_REQUEST,
        UNAUTHORIZED,
        FORBIDDEN,
        NOT_FOUND,
        CONFLICT,
        REQUEST_TIMEOUT,
        TOO_MANY_REQUESTS,
        PAYLOAD_TOO_LARGE,
        UPDATE_REQUIRED,
        SERVER_ERROR,
        SERVICE_UNAVAILABLE,
        NO_INTERNET,
        SERIALIZATION,
        UNKNOWN,
    }

    /** The backend answered with its error envelope (`success = false` or `errors` set). See the kmp-network skill, "Envelope" section. */
    data class Api(
        /** Machine-readable, e.g. `VALIDATION_ERROR`. */
        val code: String,
        /** Backend text. Shown only through a feature mapper, never by default. */
        val message: String? = null,
        /** Every `details[]` entry that names an input, in the backend's order: what a form puts on its fields. */
        val fieldErrors: List<FieldError> = emptyList(),
        /** For logs and support tickets, never for the UI. */
        val correlationId: String? = null,
        /** What the backend wants shown to the user, or null: then the app's own message is shown. */
        val notice: ErrorNotice? = null,
        /** The server answered 401: after a login the same call can succeed, so a write waits for it ([isTransient]). */
        val needsLogin: Boolean = false,
    ) : Remote {
        /**
         * One rejected input.
         *
         * @property field The input it belongs to: the detail's `type`.
         * @property message The backend's text for it, written for users, or null.
         */
        data class FieldError(
            val field: String,
            val message: String? = null,
        )
    }

    /** What failed on the device: storage full, data missing, or anything else. */
    enum class Local : DataError {
        DISK_FULL,
        NOT_FOUND,
        UNKNOWN,
    }
}

/**
 * Whether the same call can succeed later: no connection, a timeout, 429, a 5xx, an unknown network error, a login that
 * expired, or an app version that has to be updated first (a write waits for both). Anything else
 * (another 4xx, the backend's envelope, a payload it can't read, a device failure) fails the same way again. The one
 * definition for retries: background tasks (`toTaskOutcome`) and the outbox (`core.common.sync`) both use it.
 */
val DataError.isTransient: Boolean get() = when (this) {
    is DataError.Network -> isTransient()
    is DataError.Api -> needsLogin
    is DataError.Local -> false
}

// Exhaustive on purpose: a new network error needs a decision here.
private fun DataError.Network.isTransient(): Boolean = when (this) {
    DataError.Network.NO_INTERNET,
    DataError.Network.REQUEST_TIMEOUT,
    DataError.Network.TOO_MANY_REQUESTS,
    DataError.Network.SERVER_ERROR,
    DataError.Network.SERVICE_UNAVAILABLE,
    DataError.Network.UNAUTHORIZED,
    DataError.Network.UPDATE_REQUIRED,
    DataError.Network.UNKNOWN,
    -> true

    DataError.Network.BAD_REQUEST,
    DataError.Network.FORBIDDEN,
    DataError.Network.NOT_FOUND,
    DataError.Network.CONFLICT,
    DataError.Network.PAYLOAD_TOO_LARGE,
    DataError.Network.SERIALIZATION,
    -> false
}