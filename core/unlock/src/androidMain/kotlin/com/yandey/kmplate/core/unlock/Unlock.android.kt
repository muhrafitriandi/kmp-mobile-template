package com.yandey.kmplate.core.unlock

import android.app.KeyguardManager
import android.content.Context
import android.os.Build
import androidx.biometric.AuthenticationRequest
import androidx.biometric.AuthenticationRequest.Biometric.Fallback
import androidx.biometric.AuthenticationRequest.Biometric.Strength
import androidx.biometric.AuthenticationRequest.Companion.biometricRequest
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.biometric.compose.rememberAuthenticationLauncher
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext

/** The system's own question from Android 9 on, and the library's before that. */
@Composable
actual fun rememberUnlock(policy: UnlockPolicy, onResult: (UnlockResult) -> Unit): Unlock {
    val currentOnResult by rememberUpdatedState(onResult)
    val context = LocalContext.current
    val question = rememberAuthenticationLauncher { result -> currentOnResult(unlockResult(result.error()?.errorCode)) }
    return remember(question, context, policy) {
        object : Unlock {
            override fun isReady() = context.obstacleFor(policy) == null

            override fun request(reason: String) {
                val obstacle = context.obstacleFor(policy)
                if (obstacle == null) question.launch(policy.question(reason)) else currentOnResult(obstacle)
            }
        }
    }
}

/** Why there is nothing to ask for, or null when the question can be shown. */
private fun Context.obstacleFor(policy: UnlockPolicy): UnlockResult? = when (policy) {
    // Without a screen lock there is no fingerprint or face either.
    UnlockPolicy.BIOMETRIC_OR_SCREEN_LOCK -> UnlockResult.NO_SCREEN_LOCK.takeUnless { getSystemService(KeyguardManager::class.java).isDeviceSecure }

    UnlockPolicy.BIOMETRIC_ONLY -> biometricObstacle(BiometricManager.from(this).canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG))
}

private fun UnlockPolicy.question(reason: String): AuthenticationRequest = when (this) {
    UnlockPolicy.BIOMETRIC_OR_SCREEN_LOCK -> biometricRequest(reason, Fallback.DeviceCredential) { setMinStrength(minStrengthWithScreenLock(Build.VERSION.SDK_INT)) }

    // Without a fallback, the question has a "Cancel" button.
    UnlockPolicy.BIOMETRIC_ONLY -> biometricRequest(reason) { setMinStrength(Strength.Class3()) }
}

/**
 * Only class 3, the strongest a fingerprint or face can be, where Android can ask for it together with the passcode:
 * from 11 on. Which one the phone then shows is the system's choice (ADR 0046).
 */
internal fun minStrengthWithScreenLock(sdk: Int): Strength = if (sdk >= Build.VERSION_CODES.R) Strength.Class3() else Strength.Class2

/** What the library's [status] means when only a fingerprint or face counts; null when it can be asked for. */
internal fun biometricObstacle(status: Int): UnlockResult? = when (status) {
    BiometricManager.BIOMETRIC_SUCCESS -> null

    // Android 9 and 10 answer "unknown" when there is a sensor but no fingerprint.
    BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED, BiometricManager.BIOMETRIC_STATUS_UNKNOWN -> UnlockResult.NO_BIOMETRICS

    else -> UnlockResult.UNAVAILABLE
}

/** The answer for the library's [errorCode], which is null after a yes. A lockout only ends here when no passcode is taken. */
internal fun unlockResult(errorCode: Int?): UnlockResult = when (errorCode) {
    null -> UnlockResult.UNLOCKED
    BiometricPrompt.ERROR_USER_CANCELED, BiometricPrompt.ERROR_CANCELED, BiometricPrompt.ERROR_NEGATIVE_BUTTON -> UnlockResult.REFUSED
    BiometricPrompt.ERROR_NO_DEVICE_CREDENTIAL -> UnlockResult.NO_SCREEN_LOCK
    BiometricPrompt.ERROR_NO_BIOMETRICS -> UnlockResult.NO_BIOMETRICS
    else -> UnlockResult.UNAVAILABLE
}