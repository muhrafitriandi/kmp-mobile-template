package com.yandey.kmplate.appearance

import com.yandey.kmplate.core.designsystem.theme.ThemeMode
import com.yandey.kmplate.core.presentation.appearance.Appearance
import com.yandey.kmplate.core.presentation.appearance.AppearanceSource
import com.yandey.kmplate.core.testing.viewmodel.runViewModelTest
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlin.test.Test
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class)
class AppearanceViewModelTest {
    private class FakeAppearanceSource(initial: Appearance?) : AppearanceSource {
        override val appearance = MutableStateFlow(initial)
    }

    @Test
    fun withoutASource_theAppFollowsTheSystem_atOnce() = runViewModelTest {
        AppearanceViewModel(emptyList()).state.value.appearance shouldBe Appearance(themeMode = ThemeMode.SYSTEM, dynamicColor = true)
    }

    @Test
    fun aKnownChoice_isThereFromTheStart_andEveryChangeIsFollowed() = runViewModelTest {
        val source = FakeAppearanceSource(Appearance(themeMode = ThemeMode.DARK))
        val viewModel = AppearanceViewModel(listOf(source))
        viewModel.state.value.appearance shouldBe Appearance(themeMode = ThemeMode.DARK)

        source.appearance.value = Appearance(themeMode = ThemeMode.LIGHT, dynamicColor = false)

        viewModel.state.value.appearance shouldBe Appearance(themeMode = ThemeMode.LIGHT, dynamicColor = false)
    }

    @Test
    fun untilTheStoredChoiceIsRead_nothingIsChosen_soNoDefaultThemeIsDrawnFirst() = runViewModelTest {
        val source = FakeAppearanceSource(null)
        val viewModel = AppearanceViewModel(listOf(source))

        // The light theme a fresh install would draw is never shown to a user who chose dark (KMP-3702).
        viewModel.state.value.appearance.shouldBeNull()
        source.appearance.value = Appearance(themeMode = ThemeMode.DARK)

        viewModel.state.value.appearance shouldBe Appearance(themeMode = ThemeMode.DARK)
    }

    @Test
    fun aStoreThatDoesntAnswer_holdsTheAppOnlyUntilTheLimit_thenTheSystemsLook_untilItDoes() = runViewModelTest {
        val source = FakeAppearanceSource(null)
        val viewModel = AppearanceViewModel(listOf(source))

        advanceTimeBy(APPEARANCE_WAIT_LIMIT - 1.milliseconds)
        viewModel.state.value.appearance.shouldBeNull()
        advanceTimeBy(1.milliseconds)
        runCurrent()
        viewModel.state.value.appearance shouldBe Appearance()

        source.appearance.value = Appearance(themeMode = ThemeMode.DARK)
        viewModel.state.value.appearance shouldBe Appearance(themeMode = ThemeMode.DARK)
    }

    @Test
    fun theLimit_neverReplacesAChoiceThatArrivedInTime() = runViewModelTest {
        val source = FakeAppearanceSource(null)
        val viewModel = AppearanceViewModel(listOf(source))
        source.appearance.value = Appearance(themeMode = ThemeMode.DARK)

        advanceTimeBy(APPEARANCE_WAIT_LIMIT * 2)

        viewModel.state.value.appearance shouldBe Appearance(themeMode = ThemeMode.DARK)
    }

    @Test
    fun twoSources_areAWiringMistake() = runViewModelTest {
        val sources = listOf(FakeAppearanceSource(Appearance()), FakeAppearanceSource(Appearance()))

        shouldThrow<IllegalArgumentException> { AppearanceViewModel(sources) }
    }
}