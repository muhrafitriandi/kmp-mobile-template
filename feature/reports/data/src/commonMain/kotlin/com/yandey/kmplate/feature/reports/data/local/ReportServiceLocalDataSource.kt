package com.yandey.kmplate.feature.reports.data.local

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.network.connectivity.ConnectivityObserver
import com.yandey.kmplate.core.network.connectivity.ConnectivityStatus
import org.koin.core.annotation.Factory

/**
 * Stands in for a backend's "send report" endpoint (the sample has no backend, ADR 0013): it accepts every report, and fails
 * like a real request while the device is offline. Replace it with a remote data source in a real app.
 */
@Factory
internal class ReportServiceLocalDataSource(private val connectivity: ConnectivityObserver) {
    fun send(): EmptyResult<DataError> = if (connectivity.status.value == ConnectivityStatus.UNAVAILABLE) Result.Failure(DataError.Network.NO_INTERNET) else Result.Success(Unit)
}