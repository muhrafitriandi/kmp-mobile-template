package com.yandey.kmplate.feature.registration.presentation.model

import androidx.compose.runtime.Immutable
import com.yandey.kmplate.feature.registration.domain.model.ProfileStatus

@Immutable
internal data class ProfileUiModel(
    val username: String,
    val email: String,
    val age: Int,
    /** Sent, or saved on the device until it can be sent (ADR 0027): the confirmation says which. */
    val status: ProfileStatus,
)