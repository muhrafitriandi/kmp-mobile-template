package com.yandey.kmplate.feature.registration.data.remote

/** The backend's error codes this feature acts on (`errors.code` of the envelope). */
internal object RegistrationApiCodes {
    const val VALIDATION_ERROR: String = "VALIDATION_ERROR"
    const val SIGN_UPS_PAUSED: String = "SIGN_UPS_PAUSED"
}