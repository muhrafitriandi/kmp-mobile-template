package com.yandey.kmplate.feature.reports.data.repository

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.network.connectivity.ConnectivityObserver
import com.yandey.kmplate.core.network.connectivity.ConnectivityStatus
import com.yandey.kmplate.core.testing.datastore.FakeKeyValueStore
import com.yandey.kmplate.core.testing.datastore.asFactory
import com.yandey.kmplate.feature.reports.data.local.ReportDraftPreferences
import com.yandey.kmplate.feature.reports.data.local.ReportDraftStore
import com.yandey.kmplate.feature.reports.data.local.ReportServiceLocalDataSource
import com.yandey.kmplate.feature.reports.domain.model.ReportDraft
import com.yandey.kmplate.feature.reports.domain.model.ReportTopic
import com.yandey.kmplate.feature.reports.domain.model.ReportsError
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class ReportRepositoryImplTest {
    private val store = FakeKeyValueStore(ReportDraftPreferences())
    private val connectivity = object : ConnectivityObserver {
        override val status = MutableStateFlow(ConnectivityStatus.AVAILABLE)
    }
    private val repository = ReportRepositoryImpl(ReportDraftStore(store.asFactory()), ReportServiceLocalDataSource(connectivity))
    private val complete = ReportDraft(ReportTopic.IDEA, details = "A dark map")

    @Test
    fun eachStep_changesItsOwnPartOfTheSameDraft() = runTest {
        repository.changeDraft { it.copy(topic = ReportTopic.IDEA) }
        repository.changeDraft { it.copy(details = "A dark map") }

        repository.observeDraft().first() shouldBe complete
    }

    @Test
    fun sending_emptiesTheDraft() = runTest {
        repository.changeDraft { complete }

        repository.send() shouldBe Result.Success(Unit)

        repository.observeDraft().first() shouldBe ReportDraft()
    }

    @Test
    fun aFailedSend_keepsTheDraft() = runTest {
        repository.changeDraft { complete }
        connectivity.status.value = ConnectivityStatus.UNAVAILABLE

        repository.send() shouldBe Result.Failure(ReportsError.Data(DataError.Network.NO_INTERNET))

        repository.observeDraft().first() shouldBe complete
    }

    @Test
    fun aDraftThatIsOver_isNotSent() = runTest {
        repository.changeDraft { complete }
        store.clear()

        repository.send() shouldBe Result.Failure(ReportsError.DraftOver)
    }

    @Test
    fun discarding_emptiesTheDraft_andAnUnknownTopicIsNone() = runTest {
        store.value.value = ReportDraftPreferences(topic = "FROM_A_LATER_VERSION", details = "Hi")
        repository.observeDraft().first() shouldBe ReportDraft(topic = null, details = "Hi")

        repository.discardDraft() shouldBe Result.Success(Unit)

        repository.observeDraft().first() shouldBe ReportDraft()
    }

    @Test
    fun aFullDisk_isReportedToTheCaller() = runTest {
        store.failure = DataError.Local.DISK_FULL

        repository.changeDraft { complete } shouldBe Result.Failure(ReportsError.Data(DataError.Local.DISK_FULL))
    }
}