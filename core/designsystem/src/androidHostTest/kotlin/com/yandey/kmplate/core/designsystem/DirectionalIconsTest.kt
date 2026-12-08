package com.yandey.kmplate.core.designsystem

import io.kotest.matchers.shouldBe
import java.io.File
import kotlin.test.Test

/**
 * The icons that point somewhere flip in right-to-left layouts through `android:autoMirrored="true"` in their vector XML
 * (Compose resources reads it on both platforms), the same set Material auto-mirrors. Regenerating the drawables from
 * the spec drops the attribute: this test catches that, and an icon that mirrors by mistake.
 */
class DirectionalIconsTest {
    @Test
    fun exactlyTheDirectionalIcons_areAutoMirrored() {
        val mirrored = File(DRAWABLES).listFiles { file -> file.extension == "xml" }.orEmpty()
            .filter { MIRRORED_ATTRIBUTE in it.readText() }
            .map { it.nameWithoutExtension }
            .toSortedSet()

        mirrored shouldBe DIRECTIONAL.toSortedSet()
    }

    private companion object {
        const val DRAWABLES = "src/commonMain/composeResources/drawable"
        const val MIRRORED_ATTRIBUTE = """android:autoMirrored="true""""
        val DIRECTIONAL = setOf(
            "ic_arrow_back",
            "ic_chevron_left",
            "ic_chevron_right",
            "ic_directions_run",
            "ic_receipt_long",
            "ic_send",
            "ic_trending_down",
            "ic_trending_flat",
            "ic_trending_up",
        )
    }
}