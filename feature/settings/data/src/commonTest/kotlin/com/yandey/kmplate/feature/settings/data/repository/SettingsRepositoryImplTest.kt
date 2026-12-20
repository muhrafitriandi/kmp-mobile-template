package com.yandey.kmplate.feature.settings.data.repository

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.testing.datastore.FakeKeyValueStore
import com.yandey.kmplate.core.testing.datastore.asFactory
import com.yandey.kmplate.feature.settings.data.local.AppSettingsPreferences
import com.yandey.kmplate.feature.settings.data.local.AppSettingsStore
import com.yandey.kmplate.feature.settings.domain.model.AppSettings
import com.yandey.kmplate.feature.settings.domain.model.SettingsError
import com.yandey.kmplate.feature.settings.domain.model.ThemePreference
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class SettingsRepositoryImplTest {
    private val store = FakeKeyValueStore(AppSettingsPreferences())
    private val repository = SettingsRepositoryImpl(AppSettingsStore(store.asFactory()))

    @Test
    fun eachCommand_changesOnlyItsOwnSetting() = runTest {
        repository.setThemePreference(ThemePreference.DARK) shouldBe Result.Success(Unit)
        repository.setDynamicColor(false) shouldBe Result.Success(Unit)

        repository.observeSettings().first() shouldBe AppSettings(themePreference = ThemePreference.DARK, dynamicColor = false)
        store.value.value shouldBe AppSettingsPreferences(themePreference = "DARK", dynamicColor = false)
    }

    @Test
    fun aFullDisk_isASettingsError_andNothingChanges() = runTest {
        store.failure = DataError.Local.DISK_FULL

        repository.setThemePreference(ThemePreference.LIGHT) shouldBe Result.Failure(SettingsError.Data(DataError.Local.DISK_FULL))
        repository.observeSettings().first() shouldBe AppSettings()
    }

    @Test
    fun anUnknownStoredTheme_readsAsTheDefault() = runTest {
        store.value.value = AppSettingsPreferences(themePreference = "SEPIA", dynamicColor = false)

        repository.observeSettings().first() shouldBe AppSettings(themePreference = ThemePreference.SYSTEM, dynamicColor = false)
    }
}