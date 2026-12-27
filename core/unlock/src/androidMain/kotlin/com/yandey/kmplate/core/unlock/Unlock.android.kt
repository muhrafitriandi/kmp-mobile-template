package com.yandey.kmplate.core.unlock

import android.app.KeyguardManager
import androidx.biometric.AuthenticationRequest.Biometric.Fallback
import androidx.biometric.AuthenticationRequest.Companion.biometricRequest
import androidx.biometric.compose.rememberAuthenticationLauncher
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext

/** The system's own question from Android 9 on, and the library's before that. */
@Composable
actual fun rememberUnlock(onResult: (UnlockResult) -> Unit): Unlock {
    val currentOnResult by rememberUpdatedState(onResult)
    val keyguard = LocalContext.current.getSystemService(KeyguardManager::class.java)
    val question = rememberAuthenticationLauncher { result ->
        currentOnResult(if (result.isSuccess()) UnlockResult.UNLOCKED else UnlockResult.REFUSED)
    }
    return remember(question, keyguard) {
        Unlock { reason ->
            // Without a passcode there is no fingerprint or face either.
            if (keyguard.isDeviceSecure) {
                question.launch(biometricRequest(reason, Fallback.DeviceCredential) {})
            } else {
                currentOnResult(UnlockResult.NO_SCREEN_LOCK)
            }
        }
    }
}