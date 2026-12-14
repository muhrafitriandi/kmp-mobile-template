package com.yandey.kmplate.core.network.connectivity

import kotlinx.coroutines.flow.StateFlow

/** Whether the device has a network: AVAILABLE, UNAVAILABLE, or UNKNOWN before the first report. */
enum class ConnectivityStatus { AVAILABLE, UNAVAILABLE, UNKNOWN }

/**
 * For UI and scheduling only (offline banner, refresh when back online). Never gate a request on it: the status lags, and
 * "connected" doesn't mean the API is reachable. The request itself is the check (kmp-network skill, "Connectivity" section).
 */
interface ConnectivityObserver {
    /** Starts at [ConnectivityStatus.UNKNOWN], which means "assume online". */
    val status: StateFlow<ConnectivityStatus>
}