package com.yandey.kmplate.core.unlock

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import platform.Foundation.NSError
import platform.LocalAuthentication.LAContext
import platform.LocalAuthentication.LAErrorPasscodeNotSet
import platform.LocalAuthentication.LAPolicyDeviceOwnerAuthentication
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

/** Face ID needs `NSFaceIDUsageDescription` in the app's `Info.plist`. */
@Composable
actual fun rememberUnlock(onResult: (UnlockResult) -> Unit): Unlock {
    val currentOnResult by rememberUpdatedState(onResult)
    return remember {
        Unlock { reason ->
            // A new context each time: a used one remembers its success and wouldn't ask again.
            LAContext().evaluatePolicy(LAPolicyDeviceOwnerAuthentication, localizedReason = reason) { isOwner, error ->
                dispatch_async(dispatch_get_main_queue()) { currentOnResult(unlockResult(isOwner, error)) }
            }
        }
    }
}

internal fun unlockResult(isOwner: Boolean, error: NSError?): UnlockResult = when {
    isOwner -> UnlockResult.UNLOCKED
    error?.code == LAErrorPasscodeNotSet -> UnlockResult.NO_SCREEN_LOCK
    else -> UnlockResult.REFUSED
}