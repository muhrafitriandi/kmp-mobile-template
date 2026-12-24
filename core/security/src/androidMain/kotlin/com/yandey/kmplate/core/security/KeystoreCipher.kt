package com.yandey.kmplate.core.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * AES-256-GCM with a key that is generated inside the Android Keystore and never leaves it. Output is Base64 of IV + ciphertext.
 * Decrypting with an invalidated key or tampered data throws `GeneralSecurityException`; invalid Base64 throws `IllegalArgumentException`.
 */
internal class KeystoreCipher(private val keyAlias: String) {
    fun encrypt(plainText: String): String {
        val cipher = Cipher.getInstance(KeystoreConfig.TRANSFORMATION).apply { init(Cipher.ENCRYPT_MODE, secretKey()) }
        return Base64.encodeToString(cipher.iv + cipher.doFinal(plainText.encodeToByteArray()), Base64.NO_WRAP)
    }

    fun decrypt(encoded: String): String {
        val bytes = Base64.decode(encoded, Base64.NO_WRAP)
        val iv = bytes.copyOfRange(0, KeystoreConfig.IV_SIZE_BYTES)
        val cipher = Cipher.getInstance(KeystoreConfig.TRANSFORMATION).apply {
            init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(KeystoreConfig.TAG_SIZE_BITS, iv))
        }
        return cipher.doFinal(bytes, KeystoreConfig.IV_SIZE_BYTES, bytes.size - KeystoreConfig.IV_SIZE_BYTES).decodeToString()
    }

    /** After a key loss: the next [encrypt] generates a fresh key. */
    fun deleteKey() = keyStore().deleteEntry(keyAlias)

    private fun secretKey(): SecretKey = keyStore().getKey(keyAlias, null) as? SecretKey ?: generateKey()

    private fun generateKey(): SecretKey = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KeystoreConfig.PROVIDER).run {
        init(
            KeyGenParameterSpec.Builder(keyAlias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(KeystoreConfig.KEY_SIZE_BITS)
                .build(),
        )
        generateKey()
    }

    private fun keyStore(): KeyStore = KeyStore.getInstance(KeystoreConfig.PROVIDER).apply { load(null) }
}

internal object KeystoreConfig {
    const val PROVIDER = "AndroidKeyStore"

    /** The app's `SecureStore`: the name of its preferences file and of its Keystore key. */
    const val SECURE_STORE = "kmplate_secure_store"

    /** The same for `DataKeyStore`. */
    const val DATA_KEYS = "kmplate_data_keys"
    const val TRANSFORMATION = "AES/GCM/NoPadding"
    const val KEY_SIZE_BITS = 256
    const val IV_SIZE_BYTES = 12
    const val TAG_SIZE_BITS = 128
}