package com.yandey.kmplate.convention.model

/**
 * How release builds are signed. The upload key comes from environment variables or, locally, from the same names in the
 * git-ignored `env.properties`, where they are build-only: they never reach the app. Keystores and passwords are never
 * committed. Without them, release builds are signed with the debug key, so every release variant (`qaRelease`, …) runs
 * from Android Studio. Play rejects a debug-signed upload, and the release workflow fails without its signing secrets.
 */
object ReleaseSigning {
    const val CONFIG_NAME = "release"

    /** AGP's built-in signing config, created for every app with the local debug keystore. */
    const val DEBUG_CONFIG_NAME = "debug"
    const val KEYSTORE_PATH = "ANDROID_KEYSTORE_PATH"
    const val KEYSTORE_PASSWORD = "ANDROID_KEYSTORE_PASSWORD"
    const val KEY_ALIAS = "ANDROID_KEY_ALIAS"
    const val KEY_PASSWORD = "ANDROID_KEY_PASSWORD"

    /** The four names, as environment variables and as build-only keys of `env.properties`. */
    val VARIABLES = listOf(KEYSTORE_PATH, KEYSTORE_PASSWORD, KEY_ALIAS, KEY_PASSWORD)

    /** The key a release build is signed with. */
    sealed interface Key {
        data class Upload(
            val keystorePath: String,
            val keystorePassword: String,
            val alias: String,
            val aliasPassword: String,
        ) : Key

        data object Debug : Key
    }

    /**
     * The upload key when every variable is set, the debug key when none is. Some but not all fails the build: a
     * half-configured upload key would otherwise ship a debug-signed release without anyone noticing.
     */
    fun key(env: (String) -> String?): Key {
        val set = VARIABLES.mapNotNull { name -> env(name)?.takeIf(String::isNotBlank)?.let { name to it } }.toMap()
        return when (set.size) {
            VARIABLES.size -> Key.Upload(
                keystorePath = set.getValue(KEYSTORE_PATH),
                keystorePassword = set.getValue(KEYSTORE_PASSWORD),
                alias = set.getValue(KEY_ALIAS),
                aliasPassword = set.getValue(KEY_PASSWORD),
            )
            0 -> Key.Debug
            else -> error("Release signing is half configured: set ${(VARIABLES - set.keys).joinToString()} too, or unset all of ${VARIABLES.joinToString()}")
        }
    }
}