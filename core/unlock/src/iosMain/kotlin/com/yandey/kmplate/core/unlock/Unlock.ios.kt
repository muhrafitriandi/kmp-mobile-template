package com.yandey.kmplate.core.unlock

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSError
import platform.LocalAuthentication.LAContext
import platform.LocalAuthentication.LAErrorAppCancel
import platform.LocalAuthentication.LAErrorAuthenticationFailed
import platform.LocalAuthentication.LAErrorBiometryNotEnrolled
import platform.LocalAuthentication.LAErrorPasscodeNotSet
import platform.LocalAuthentication.LAErrorSystemCancel
import platform.LocalAuthentication.LAErrorUserCancel
import platform.LocalAuthentication.LAPolicy
import platform.LocalAuthentication.LAPolicyDeviceOwnerAuthentication
import platform.LocalAuthentication.LAPolicyDeviceOwnerAuthenticationWithBiometrics
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

/** Face ID needs `NSFaceIDUsageDescription` in the app's `Info.plist`. */
@Composable
actual fun rememberUnlock(policy: UnlockPolicy, onResult: (UnlockResult) -> Unit): Unlock {
    val currentOnResult by rememberUpdatedState(onResult)
    return remember(policy) { SystemUnlock(policy) { currentOnResult(it) } }
}

/** A new context each time: a used one remembers its success and wouldn't ask again. */
internal class SystemUnlock(
    private val policy: UnlockPolicy,
    private val onResult: (UnlockResult) -> Unit,
) : Unlock {
    @OptIn(ExperimentalForeignApi::class)
    override fun isReady(): Boolean = LAContext().canEvaluatePolicy(policy.system, error = null)

    override fun request(reason: String) {
        val context = LAContext()
        // After a failed try iOS offers "Enter password", which does nothing by itself. An empty title hides it.
        if (policy == UnlockPolicy.BIOMETRIC_ONLY) context.localizedFallbackTitle = ""
        context.evaluatePolicy(policy.system, localizedReason = reason) { isOwner, error ->
            dispatch_async(dispatch_get_main_queue()) { onResult(unlockResult(isOwner, error)) }
        }
    }
}

private val UnlockPolicy.system: LAPolicy
    get() = when (this) {
        UnlockPolicy.BIOMETRIC_OR_SCREEN_LOCK -> LAPolicyDeviceOwnerAuthentication
        UnlockPolicy.BIOMETRIC_ONLY -> LAPolicyDeviceOwnerAuthenticationWithBiometrics
    }

internal fun unlockResult(isOwner: Boolean, error: NSError?): UnlockResult = if (isOwner) {
    UnlockResult.UNLOCKED
} else {
    when (error?.code) {
        null, LAErrorUserCancel, LAErrorSystemCancel, LAErrorAppCancel, LAErrorAuthenticationFailed -> UnlockResult.REFUSED
        LAErrorPasscodeNotSet -> UnlockResult.NO_SCREEN_LOCK
        LAErrorBiometryNotEnrolled -> UnlockResult.NO_BIOMETRICS
        else -> UnlockResult.UNAVAILABLE
    }
}