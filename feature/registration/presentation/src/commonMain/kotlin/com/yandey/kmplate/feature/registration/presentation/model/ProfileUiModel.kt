package com.yandey.kmplate.feature.registration.presentation.model

import androidx.compose.runtime.Immutable

@Immutable
data class ProfileUiModel(
    val username: String,
    val email: String,
    val age: Int,
)