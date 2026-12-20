package com.yandey.kmplate.convention.model

/**
 * How release builds are signed. The upload key comes from environment variables or, locally, from the same names in the
 * git-ignored `env.properties`, where they are build-only: they never reach the app. Keystores and passwords are never
 * committed. Without them, release builds are signed with the debug key, so `devRelease` and `qaRelease` run from Android
 * Studio, except the release of an environment that ships ([AppEnvironment.releaseNeedsUploadKey], `prodRelease`): its
 * APK and AAB are not packaged without the upload key ([debugKeyRefused]). The release workflow fails without its secrets.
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

    /** Why [variantName] (`prodRelease`) is not packaged with the debug key, and how to give it the upload key. */
    fun debugKeyRefused(variantName: String): String = "$variantName ships, so it is signed only with the upload key, never the debug key. Set ${VARIABLES.joinToString()} " +
        "as environment variables or in env.properties (docs/RELEASE.md, Signing secrets). " +
        "The other release variants fall back to the debug key."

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