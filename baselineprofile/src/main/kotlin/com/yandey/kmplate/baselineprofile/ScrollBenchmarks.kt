package com.yandey.kmplate.baselineprofile

// sample:file articles (scroll your app's longest list instead)

import androidx.benchmark.macro.BaselineProfileMode
import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.Direction
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private const val ITERATIONS = 5

/**
 * How smoothly the article list scrolls in a release build: `bash scripts/benchmark.sh scroll`, with a phone connected.
 * `frameDurationCpuMs` is the time one frame takes to make, `frameOverrunMs` (Android 12+) how late it is, so a negative
 * number is a frame in time. Compare P95 and P99: a stutter is a few slow frames, which the median hides.
 */
@RunWith(AndroidJUnit4::class)
class ScrollBenchmarks {
    @get:Rule
    val rule = MacrobenchmarkRule()

    /** Right after an update, before Android has compiled anything: the slowest scrolling a user gets. */
    @Test
    fun scrollWithoutBaselineProfile() = scroll(CompilationMode.None())

    /** What a user gets from the store: the baseline profile's code compiled at install time. */
    @Test
    fun scrollWithBaselineProfile() = scroll(CompilationMode.Partial(BaselineProfileMode.Require))

    private fun scroll(compilationMode: CompilationMode) = rule.measureRepeated(
        packageName = targetPackage,
        metrics = listOf(FrameTimingMetric()),
        compilationMode = compilationMode,
        iterations = ITERATIONS,
        setupBlock = {
            // A new process every time, so each iteration starts at the top with nothing composed yet.
            killProcess()
            pressHome()
            startActivityAndWait()
            articleList()
        },
    ) {
        flingArticleList(Direction.DOWN)
        flingArticleList(Direction.UP)
    }
}