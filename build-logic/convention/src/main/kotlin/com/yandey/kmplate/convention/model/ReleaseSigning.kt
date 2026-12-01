package com.yandey.kmplate.convention.model

/** Release signing comes only from environment variables. Keystores and passwords are never committed. */
object ReleaseSigning {
    const val CONFIG_NAME = "release"
    const val KEYSTORE_PATH = "ANDROID_KEYSTORE_PATH"
    const val KEYSTORE_PASSWORD = "ANDROID_KEYSTORE_PASSWORD"
    const val KEY_ALIAS = "ANDROID_KEY_ALIAS"
    const val KEY_PASSWORD = "ANDROID_KEY_PASSWORD"
}