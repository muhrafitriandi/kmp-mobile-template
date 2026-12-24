package com.yandey.kmplate.core.presentation.sheet

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.graphics.painter.Painter
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImagePainter
import coil3.compose.rememberAsyncImagePainter
import com.yandey.kmplate.core.designsystem.component.MessageSheet
import com.yandey.kmplate.core.designsystem.component.SheetAction
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.presentation.text.asString
import org.jetbrains.compose.resources.painterResource

/** Shows [controller]'s sheets one at a time. Placed once, at the app root next to the message host, so a sheet outlives the screen that asked for it. */
@Composable
fun SheetHost(controller: SheetController) {
    val shown by controller.head.collectAsStateWithLifecycle(initialValue = null)
    val message = shown?.item ?: return
    // A new sheet for each request: the next one opens again instead of changing its text in place, also when it is equal.
    key(shown) {
        val visual = message.image?.let { visualOf(it) }
        MessageSheet(
            title = message.title.asString(),
            primaryAction = message.primary.toAction(),
            onPrimaryClick = { controller.onResult(message, SheetResult.Primary) },
            onDismissRequest = { controller.onResult(message, SheetResult.Dismissed) },
            description = message.description?.asString(),
            icon = visual?.icon,
            image = visual?.image,
            secondaryAction = message.secondary?.toAction(),
            onSecondaryClick = { controller.onResult(message, SheetResult.Secondary) },
            actionLayout = message.layout,
            dismissible = message.dismissible,
        )
    }
}

@Composable
private fun SheetButton.toAction() = SheetAction(text = text.asString(), style = style, destructive = destructive)

private class SheetVisual(
    val icon: Painter? = null,
    val image: Painter? = null,
)

@Composable
private fun visualOf(image: SheetImage): SheetVisual = when (image) {
    is SheetImage.Icon -> SheetVisual(icon = image.icon.painter())

    is SheetImage.Resource -> SheetVisual(image = painterResource(image.drawable))

    is SheetImage.Url -> {
        val painter = rememberAsyncImagePainter(image.url)
        val state by painter.state.collectAsStateWithLifecycle()
        if (state is AsyncImagePainter.State.Error) SheetVisual(icon = image.fallback.painter()) else SheetVisual(image = painter)
    }
}

@Composable
private fun SheetIcon.painter(): Painter = when (this) {
    SheetIcon.Info -> AppIcons.Info
    SheetIcon.Success -> AppIcons.CheckCircle
    SheetIcon.Warning -> AppIcons.Warning
    SheetIcon.Error -> AppIcons.Error
    SheetIcon.Offline -> AppIcons.CloudOff
    SheetIcon.Locked -> AppIcons.Lock
}