package com.yandey.kmplate.core.network

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.koin.core.annotation.Single

/**
 * Whether the server still works with this version of the app (ADR 0049). The HTTP client reports every 426 here, whichever
 * feature sent the request, and the app's frame shows it. Kept until the app closes: an update starts it anew.
 */
@Single
class VersionSupport {
    private val required = MutableStateFlow(false)

    /** True once the server answered that this version is too old. */
    val updateRequired: StateFlow<Boolean> = required.asStateFlow()

    internal fun onUpdateRequired() {
        required.value = true
    }
}