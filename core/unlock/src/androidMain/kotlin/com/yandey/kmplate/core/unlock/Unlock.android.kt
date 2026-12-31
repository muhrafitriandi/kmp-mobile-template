package com.yandey.kmplate.core.unlock

import android.app.KeyguardManager
import android.os.Build
import androidx.biometric.AuthenticationRequest.Biometric.Fallback
import androidx.biometric.AuthenticationRequest.Biometric.Strength
import androidx.biometric.AuthenticationRequest.Companion.biometricRequest
import androidx.biometric.BiometricPrompt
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
        currentOnResult(unlockResult(result.error()?.errorCode))
    }
    return remember(question, keyguard) {
        Unlock { reason ->
            // Without a passcode there is no fingerprint or face either.
            if (keyguard.isDeviceSecure) {
                question.launch(biometricRequest(reason, Fallback.DeviceCredential) { setMinStrength(minStrength(Build.VERSION.SDK_INT)) })
            } else {
                currentOnResult(UnlockResult.NO_SCREEN_LOCK)
            }
        }
    }
}

/**
 * Only class 3, the strongest a fingerprint or face can be, where Android can ask for it together with the passcode:
 * from 11 on. Which one the phone then shows is the system's choice (ADR 0046).
 */
internal fun minStrength(sdk: Int): Strength = if (sdk >= Build.VERSION_CODES.R) Strength.Class3() else Strength.Class2

/** The answer for the library's [errorCode], which is null after a yes. A lockout only ends here when no passcode is taken. */
internal fun unlockResult(errorCode: Int?): UnlockResult = when (errorCode) {
    null -> UnlockResult.UNLOCKED
    BiometricPrompt.ERROR_USER_CANCELED, BiometricPrompt.ERROR_CANCELED, BiometricPrompt.ERROR_NEGATIVE_BUTTON -> UnlockResult.REFUSED
    BiometricPrompt.ERROR_NO_DEVICE_CREDENTIAL -> UnlockResult.NO_SCREEN_LOCK
    else -> UnlockResult.UNAVAILABLE
}