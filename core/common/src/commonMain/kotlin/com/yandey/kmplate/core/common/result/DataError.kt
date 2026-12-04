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
        /** `details[].type` when the backend points at an input field. */
        val field: String? = null,
        /** For logs and support tickets, never for the UI. */
        val correlationId: String? = null,
    ) : Remote

    enum class Local : DataError {
        DISK_FULL,
        NOT_FOUND,
        UNKNOWN,
    }
}