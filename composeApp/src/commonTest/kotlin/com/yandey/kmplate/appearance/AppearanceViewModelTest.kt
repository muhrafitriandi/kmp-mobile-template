package com.yandey.kmplate.appearance

import com.yandey.kmplate.core.designsystem.theme.ThemeMode
import com.yandey.kmplate.core.presentation.appearance.Appearance
import com.yandey.kmplate.core.presentation.appearance.AppearanceSource
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AppearanceViewModelTest {
    private class FakeAppearanceSource(initial: Appearance) : AppearanceSource {
        override val appearance = MutableStateFlow(initial)
    }

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun withoutASource_theAppFollowsTheSystem() {
        AppearanceViewModel(emptyList()).state.value.appearance shouldBe Appearance(themeMode = ThemeMode.SYSTEM, dynamicColor = true)
    }

    @Test
    fun theSourcesValue_isThereFromTheStart_andEveryChangeIsFollowed() {
        val source = FakeAppearanceSource(Appearance(themeMode = ThemeMode.DARK))
        val viewModel = AppearanceViewModel(listOf(source))
        viewModel.state.value.appearance shouldBe Appearance(themeMode = ThemeMode.DARK)

        source.appearance.value = Appearance(themeMode = ThemeMode.LIGHT, dynamicColor = false)

        viewModel.state.value.appearance shouldBe Appearance(themeMode = ThemeMode.LIGHT, dynamicColor = false)
    }

    @Test
    fun twoSources_areAWiringMistake() {
        val sources = listOf(FakeAppearanceSource(Appearance()), FakeAppearanceSource(Appearance()))

        shouldThrow<IllegalArgumentException> { AppearanceViewModel(sources) }
    }
}