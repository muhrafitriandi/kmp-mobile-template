package com.yandey.kmplate.core.security.integrity

/**
 * What the environment says about the checks.
 *
 * @property enabled False in `dev`, where a debugger and developer options are everyday tools.
 * @property signingCertificate The SHA-256 of the certificate the app must be signed with, in lowercase hex, or null to skip that check.
 */
data class IntegrityConfig(
    val enabled: Boolean,
    val signingCertificate: String?,
) {
    /** Builds the config from the environment's values. */
    companion object {
        /** The `SIGNING_CERT` value that skips the check (blank env values are rejected by the build). */
        const val NO_CERTIFICATE = "none"

        /** [signingCert] as `keytool` and the Play Console print it (`AB:CD:…`) or plain hex. Anything else fails at startup. */
        fun of(enabled: Boolean, signingCert: String): IntegrityConfig {
            if (signingCert == NO_CERTIFICATE) return IntegrityConfig(enabled, signingCertificate = null)
            val hex = signingCert.replace(":", "").lowercase()
            check(SHA_256.matches(hex)) { "Invalid SIGNING_CERT; expected \"$NO_CERTIFICATE\" or a certificate's SHA-256 (64 hex digits)" }
            return IntegrityConfig(enabled, hex)
        }

        private val SHA_256 = Regex("[0-9a-f]{64}")
    }
}