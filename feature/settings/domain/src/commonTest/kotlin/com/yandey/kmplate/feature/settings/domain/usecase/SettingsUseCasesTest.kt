package com.yandey.kmplate.feature.settings.domain.usecase

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.feature.settings.domain.model.AppSettings
import com.yandey.kmplate.feature.settings.domain.model.SettingsError
import com.yandey.kmplate.feature.settings.domain.model.ThemePreference
import com.yandey.kmplate.feature.settings.testing.FakeSettingsRepository
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class SettingsUseCasesTest {
    private val repository = FakeSettingsRepository()

    @Test
    fun theCommands_areObserved() = runTest {
        SetThemePreferenceUseCase(repository)(ThemePreference.LIGHT)
        SetDynamicColorUseCase(repository)(false)

        ObserveAppSettingsUseCase(repository)().first() shouldBe AppSettings(themePreference = ThemePreference.LIGHT, dynamicColor = false)
    }

    @Test
    fun aFailure_isReturned() = runTest {
        repository.failWith = DataError.Local.DISK_FULL

        SetDynamicColorUseCase(repository)(false) shouldBe Result.Failure(SettingsError.Data(DataError.Local.DISK_FULL))
    }
}