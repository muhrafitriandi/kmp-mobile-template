package com.yandey.kmplate.feature.reports.data.local

import com.yandey.kmplate.core.datastore.KeyValueStoreFactory
import com.yandey.kmplate.core.datastore.TemporaryKeyValueStore
import org.koin.core.annotation.Single
import kotlin.time.Duration.Companion.days

/** The draft of every step (ADR 0044). It survives a restart of the app, and a user who never comes back leaves nothing behind. */
@Single
internal class ReportDraftStore(factory: KeyValueStoreFactory) :
    TemporaryKeyValueStore<ReportDraftPreferences> by factory.createTemporary(
        ReportFiles.DRAFT,
        ReportDraftSerializer,
        expiresAfter = EXPIRES_AFTER,
        atMost = AT_MOST,
        encrypted = true, // the user may write anything into it
    ) {
    private companion object {
        /** Since the last change: long enough to go on tomorrow morning. */
        val EXPIRES_AFTER = 1.days

        /** Since the first step, however often it is changed. */
        val AT_MOST = 7.days
    }
}