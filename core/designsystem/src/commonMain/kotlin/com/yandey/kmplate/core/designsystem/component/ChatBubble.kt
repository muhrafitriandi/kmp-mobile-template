package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.yandey.kmplate.core.designsystem.generated.resources.Res
import com.yandey.kmplate.core.designsystem.generated.resources.common_message_delivered
import com.yandey.kmplate.core.designsystem.generated.resources.common_message_read
import com.yandey.kmplate.core.designsystem.generated.resources.common_message_sending
import com.yandey.kmplate.core.designsystem.generated.resources.common_message_sent
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.designsystem.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/** Me = sent by the person using the app (end side, brand colors), Other = received (start side). */
public enum class MessageSender { Me, Other }

/** The bubble's place in a run of messages from the same sender; corners next to a neighbour are small. */
public enum class BubbleGroupPosition { Single, First, Middle, Last }

/** Delivery status of a sent message; shown only for [MessageSender.Me]. */
public enum class MessageStatus { None, Sending, Sent, Delivered, Read }

/**
 * Color overrides for [ChatBubble]. A slot left `Color.Unspecified` keeps the theme role the spec gives it.
 *
 * @property containerColor The container color.
 * @property contentColor The content color.
 */
@Immutable
public data class ChatBubbleColors(
    val containerColor: Color = Color.Unspecified,
    val contentColor: Color = Color.Unspecified,
)

/** Default values for [ChatBubble]. */
public object ChatBubbleDefaults {
    /** [ChatBubbleColors] with the given overrides; slots left `Color.Unspecified` keep the theme roles. */
    public fun colors(containerColor: Color = Color.Unspecified, contentColor: Color = Color.Unspecified): ChatBubbleColors = ChatBubbleColors(containerColor, contentColor)
}

private val BubbleRadius = 18.dp
private val NeighbourRadius = 4.dp
private val BubbleMaxWidth = 320.dp
private val StatusIconSize = 14.dp
private val ReplyBarWidth = 3.dp
private const val META_ALPHA = 0.8f

/**
 * Corners of a bubble: small where it touches a neighbour in its group, and on the tail corner (the sender's side,
 * bottom) of the group's last bubble when [showTail].
 */
internal fun bubbleShape(
    sender: MessageSender,
    position: BubbleGroupPosition,
    showTail: Boolean,
    radius: Dp = BubbleRadius,
    small: Dp = NeighbourRadius,
): RoundedCornerShape {
    val nearAbove = position == BubbleGroupPosition.Middle || position == BubbleGroupPosition.Last
    val nearBelow = position == BubbleGroupPosition.First || position == BubbleGroupPosition.Middle
    val tail = showTail && (position == BubbleGroupPosition.Single || position == BubbleGroupPosition.Last)
    val top = if (nearAbove) small else radius
    val bottom = if (nearBelow || tail) small else radius
    return if (sender == MessageSender.Me) {
        RoundedCornerShape(topStart = radius, topEnd = top, bottomEnd = bottom, bottomStart = radius)
    } else {
        RoundedCornerShape(topStart = top, topEnd = radius, bottomEnd = radius, bottomStart = bottom)
    }
}

/**
 * One message in a conversation. Corners follow [groupPosition]; [replyTo] quotes the message it answers; sent messages
 * show [timestamp] and their delivery [status], which screen readers announce.
 */
// shortcut: the tail is the small corner only (no drawn tail triangle); draw one if the design calls for it.
@Composable
public fun ChatBubble(
    text: String,
    modifier: Modifier = Modifier,
    sender: MessageSender = MessageSender.Me,
    groupPosition: BubbleGroupPosition = BubbleGroupPosition.Single,
    showTail: Boolean = true,
    timestamp: String? = null,
    status: MessageStatus = MessageStatus.None,
    replyTo: String? = null,
    colors: ChatBubbleColors = ChatBubbleDefaults.colors(),
    textStyle: TextStyle? = null,
    shape: Shape? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val me = sender == MessageSender.Me
    val content = colors.contentColor.takeOrElse { if (me) scheme.onPrimary else scheme.onSurface }
    Row(modifier.fillMaxWidth(), horizontalArrangement = if (me) Arrangement.End else Arrangement.Start) {
        Surface(
            Modifier.widthIn(max = BubbleMaxWidth).semantics(mergeDescendants = true) {},
            shape = shape ?: bubbleShape(sender, groupPosition, showTail),
            color = colors.containerColor.takeOrElse { if (me) scheme.primary else scheme.surfaceContainerHigh },
            contentColor = content,
        ) {
            Column(Modifier.padding(horizontal = Spacing.M, vertical = Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                replyTo?.let {
                    Text(
                        it,
                        Modifier.replyBar(content).padding(start = Spacing.S),
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(text, style = textStyle ?: MaterialTheme.typography.bodyLarge)
                val showStatus = me && status != MessageStatus.None
                if (timestamp != null || showStatus) {
                    Row(Modifier.align(Alignment.End), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
                        timestamp?.let { Text(it, color = LocalContentColor.current.copy(alpha = META_ALPHA), style = MaterialTheme.typography.labelSmall) }
                        if (showStatus) StatusIcon(status, read = scheme.inversePrimary)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusIcon(status: MessageStatus, read: Color) {
    val (icon, label) = when (status) {
        MessageStatus.Sending -> AppIcons.Schedule to Res.string.common_message_sending
        MessageStatus.Sent -> AppIcons.Check to Res.string.common_message_sent
        MessageStatus.Delivered -> AppIcons.DoneAll to Res.string.common_message_delivered
        MessageStatus.Read, MessageStatus.None -> AppIcons.DoneAll to Res.string.common_message_read
    }
    val tint = if (status == MessageStatus.Read) read else LocalContentColor.current.copy(alpha = META_ALPHA)
    Icon(icon, contentDescription = stringResource(label), modifier = Modifier.size(StatusIconSize), tint = tint)
}

/** The quote bar on the start edge of a reply. */
private fun Modifier.replyBar(color: Color): Modifier = drawBehind {
    val width = ReplyBarWidth.toPx()
    val x = if (layoutDirection == LayoutDirection.Ltr) 0f else size.width - width
    drawRect(color, Offset(x, 0f), Size(width, size.height))
}

@PreviewLightDark
@PreviewFontScale
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
private fun ChatBubbleGroupPreview() {
    Column(Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
        ChatBubble(text = "Are we still on for the hike?", sender = MessageSender.Other, groupPosition = BubbleGroupPosition.First)
        ChatBubble(text = "Meeting at 7 at the trailhead", sender = MessageSender.Other, groupPosition = BubbleGroupPosition.Last, timestamp = "08:41")
        ChatBubble(text = "Yes!", groupPosition = BubbleGroupPosition.First)
        ChatBubble(text = "Bringing snacks", groupPosition = BubbleGroupPosition.Middle)
        ChatBubble(text = "See you there", groupPosition = BubbleGroupPosition.Last, timestamp = "08:43", status = MessageStatus.Read)
    }
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
private fun ChatBubbleStatusesPreview() {
    Column(Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        MessageStatus.entries.forEach { ChatBubble(text = it.name, timestamp = "09:12", status = it) }
        ChatBubble(text = "Sure, 7 works", sender = MessageSender.Other, replyTo = "Meeting at 7 at the trailhead", showTail = false)
    }
}