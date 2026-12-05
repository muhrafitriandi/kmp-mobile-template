package com.yandey.kmplate.feature.settings.data.repository

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.feature.settings.data.local.AppSettingsStore
import com.yandey.kmplate.feature.settings.domain.model.AppSettings
import com.yandey.kmplate.feature.settings.domain.model.SettingsError
import com.yandey.kmplate.feature.settings.domain.model.ThemePreference
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class SettingsRepositoryImplTest {
    private class FakeStore : AppSettingsStore {
        override val settings = MutableStateFlow(AppSettings())
        var failWith: DataError.Local? = null

        override suspend fun update(transform: (AppSettings) -> AppSettings): EmptyResult<DataError.Local> {
            failWith?.let { return Result.Failure(it) }
            settings.value = transform(settings.value)
            return Result.Success(Unit)
        }
    }

    private val store = FakeStore()
    private val repository = SettingsRepositoryImpl(store)

    @Test
    fun eachCommand_changesOnlyItsOwnSetting() = runTest {
        repository.setThemePreference(ThemePreference.DARK) shouldBe Result.Success(Unit)
        repository.setDynamicColor(false) shouldBe Result.Success(Unit)

        repository.observeSettings().first() shouldBe AppSettings(themePreference = ThemePreference.DARK, dynamicColor = false)
    }

    @Test
    fun aFullDisk_isASettingsError_andNothingChanges() = runTest {
        store.failWith = DataError.Local.DISK_FULL

        repository.setThemePreference(ThemePreference.LIGHT) shouldBe Result.Failure(SettingsError.Data(DataError.Local.DISK_FULL))
        repository.observeSettings().first() shouldBe AppSettings()
    }
}