package com.yandey.kmplate.core.common.result

/** Technical failures. Feature errors wrap them (`<Feature>Error.Data`); see kmp-error-handling. */
public sealed interface DataError : Error {
    /** Anything a remote call can produce: what the client observed, or what the server decided. */
    public sealed interface Remote : DataError

    /** What the client observed (HTTP status without a readable envelope, no connection, bad payload). */
    public enum class Network : Remote {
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
    public data class Api(
        /** Machine-readable, e.g. `VALIDATION_ERROR`. */
        val code: String,
        /** Backend text. Shown only through a feature mapper, never by default. */
        val message: String? = null,
        /** Every `details[]` entry that names an input, in the backend's order: what a form puts on its fields. */
        val fieldErrors: List<FieldError> = emptyList(),
        /** For logs and support tickets, never for the UI. */
        val correlationId: String? = null,
    ) : Remote {
        /**
         * One rejected input.
         *
         * @property field The input it belongs to: the detail's `type`.
         * @property message The backend's text for it, written for users, or null.
         */
        public data class FieldError(
            val field: String,
            val message: String? = null,
        )
    }

    /** What failed on the device: storage full, data missing, or anything else. */
    public enum class Local : DataError {
        DISK_FULL,
        NOT_FOUND,
        UNKNOWN,
    }
}