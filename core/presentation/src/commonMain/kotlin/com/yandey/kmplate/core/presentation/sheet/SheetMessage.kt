package com.yandey.kmplate.core.presentation.sheet

import androidx.compose.runtime.Immutable
import com.yandey.kmplate.core.designsystem.component.ButtonStyle
import com.yandey.kmplate.core.designsystem.component.SheetActionLayout
import com.yandey.kmplate.core.presentation.text.UiText
import org.jetbrains.compose.resources.DrawableResource

/**
 * A message or a decision over the whole app, shown as the design system's `MessageSheet` through [SheetController]. Its
 * texts come from the app or from the API. A sheet with its own composable content belongs to its screen: draw
 * `MessageSheet` or `BottomSheet` there, from the screen's state.
 *
 * @property title What happened, or the question.
 * @property primary The main button.
 * @property description Why, and what the user can do.
 * @property image The picture above the title, or null.
 * @property secondary The other button, or null.
 * @property layout How the two buttons are placed.
 * @property dismissible Whether a swipe, a tap outside or back closes it. When false, only its buttons do.
 */
@Immutable
data class SheetMessage(
    val title: UiText,
    val primary: SheetButton,
    val description: UiText? = null,
    val image: SheetImage? = null,
    val secondary: SheetButton? = null,
    val layout: SheetActionLayout = SheetActionLayout.Stacked,
    val dismissible: Boolean = true,
)

/**
 * A button of a [SheetMessage]. Tapping it closes the sheet.
 *
 * @property text The label.
 * @property style The emphasis.
 * @property destructive Paints it in the error color.
 */
@Immutable
data class SheetButton(
    val text: UiText,
    val style: ButtonStyle = ButtonStyle.Filled,
    val destructive: Boolean = false,
)

/** The picture of a [SheetMessage]. Always decorative: the title says what it means. */
@Immutable
sealed interface SheetImage {
    /**
     * One of the app's icons, in a circle.
     *
     * @property icon The icon.
     */
    data class Icon(val icon: SheetIcon) : SheetImage

    /**
     * An illustration from the app's resources.
     *
     * @property drawable The picture.
     */
    data class Resource(val drawable: DrawableResource) : SheetImage

    /**
     * A picture from the network. Its space is reserved while it loads.
     *
     * @property url The picture's address.
     * @property fallback The icon shown when it can't be loaded.
     */
    data class Url(
        val url: String,
        val fallback: SheetIcon = SheetIcon.Info,
    ) : SheetImage
}

/** The icons a [SheetMessage] can show, by meaning. */
enum class SheetIcon { Info, Success, Warning, Error, Offline, Locked }

/** How a shown [SheetMessage] ended. [Dismissed] is a swipe, a tap outside or back. */
enum class SheetResult { Primary, Secondary, Dismissed }