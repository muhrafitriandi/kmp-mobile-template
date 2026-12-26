package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.platform.LocalDensity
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
import androidx.compose.ui.unit.sp
import com.yandey.kmplate.core.designsystem.generated.resources.Res
import com.yandey.kmplate.core.designsystem.generated.resources.common_message_delivered
import com.yandey.kmplate.core.designsystem.generated.resources.common_message_read
import com.yandey.kmplate.core.designsystem.generated.resources.common_message_sending
import com.yandey.kmplate.core.designsystem.generated.resources.common_message_sent
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.designsystem.theme.ShapeTokens
import com.yandey.kmplate.core.designsystem.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/** Me = sent by the person using the app (end side, brand colors), Other = received (start side). */
enum class MessageSender { Me, Other }

/** The bubble's place in a run of messages from the same sender; corners next to a neighbour are small. */
enum class BubbleGroupPosition { Single, First, Middle, Last }

/** Delivery status of a sent message; shown only for [MessageSender.Me]. */
enum class MessageStatus { None, Sending, Sent, Delivered, Read }

/**
 * Color overrides for [ChatBubble]. A slot left `Color.Unspecified` keeps the theme role the spec gives it.
 *
 * @property containerColor The container color.
 * @property contentColor The content color.
 */
@Immutable
data class ChatBubbleColors(
    val containerColor: Color = Color.Unspecified,
    val contentColor: Color = Color.Unspecified,
)

/** Default values for [ChatBubble]. */
object ChatBubbleDefaults {
    /** The space between two bubbles of one group, which belong together. */
    val GroupSpacing: Dp = Spacing.Xs

    /** The space between two groups: the sender changes, or time has passed. */
    val SenderSpacing: Dp = Spacing.L

    /** [ChatBubbleColors] with the given overrides; slots left `Color.Unspecified` keep the theme roles. */
    fun colors(containerColor: Color = Color.Unspecified, contentColor: Color = Color.Unspecified): ChatBubbleColors = ChatBubbleColors(containerColor, contentColor)
}

private val BubbleRadius = 18.dp
private val NeighbourRadius = 4.dp
private val BubbleMaxWidth = 320.dp
private val BottomPadding = 6.dp
private val TailSize = 12.dp

private val BubbleGroupPosition.isLastOfGroup get() = this == BubbleGroupPosition.Single || this == BubbleGroupPosition.Last

/** In sp: the icon stands in a line of text, so it grows with it. */
private val StatusIconSize = 14.sp
private val ReplyBarWidth = 3.dp
private const val META_ALPHA = 0.8f
private const val QUOTE_ALPHA = 0.1f

/** The part of the row a bubble may take, so a long message still shows whose side it is on. */
private const val MAX_ROW_FRACTION = 0.78f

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
    val tail = showTail && position.isLastOfGroup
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
 * show [timestamp] and their delivery [status], which screen readers announce. The list that shows the bubbles spaces them:
 * [ChatBubbleDefaults.GroupSpacing] inside a group, [ChatBubbleDefaults.SenderSpacing] between groups.
 */
@Composable
fun ChatBubble(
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
    val container = colors.containerColor.takeOrElse { if (me) scheme.primary else scheme.surfaceContainerHigh }
    val tail = if (showTail && groupPosition.isLastOfGroup) Modifier.tail(container, atEnd = me) else Modifier
    val content = colors.contentColor.takeOrElse { if (me) scheme.onPrimary else scheme.onSurface }
    BubbleRow(atEnd = me, modifier) {
        Surface(
            Modifier.widthIn(max = BubbleMaxWidth).then(tail).semantics(mergeDescendants = true) {},
            shape = shape ?: bubbleShape(sender, groupPosition, showTail),
            color = container,
            contentColor = content,
        ) {
            // As wide as its widest part, so the quote fills the bubble also above a longer answer.
            Column(
                Modifier.padding(start = Spacing.M, top = Spacing.S, end = Spacing.M, bottom = BottomPadding).width(IntrinsicSize.Max),
                verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
            ) {
                replyTo?.let { Quote(it, content) }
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

/** Puts the bubble on its sender's side and leaves the rest of the row empty. */
@Composable
private fun BubbleRow(
    atEnd: Boolean,
    modifier: Modifier,
    bubble: @Composable () -> Unit,
) {
    Row(modifier.fillMaxWidth()) {
        if (atEnd) Spacer(Modifier.weight(1f - MAX_ROW_FRACTION))
        Box(Modifier.weight(MAX_ROW_FRACTION), contentAlignment = if (atEnd) Alignment.CenterEnd else Alignment.CenterStart) { bubble() }
        if (!atEnd) Spacer(Modifier.weight(1f - MAX_ROW_FRACTION))
    }
}

/** The message a bubble answers, in a box of its own so it doesn't read as part of the answer. */
@Composable
private fun Quote(text: String, color: Color) {
    Text(
        text,
        Modifier.fillMaxWidth().padding(
            bottom = Spacing.Xs,
        ).clip(ShapeTokens.ExtraSmall).background(color.copy(alpha = QUOTE_ALPHA)).replyBar(color).padding(horizontal = Spacing.S, vertical = Spacing.Xs),
        style = MaterialTheme.typography.bodySmall,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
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
    Icon(icon, contentDescription = stringResource(label), modifier = Modifier.size(with(LocalDensity.current) { StatusIconSize.toDp() }), tint = tint)
}

/** A small triangle at the bottom of the sender's side. Half of it is under the bubble, the other half in the space beside it. */
private fun Modifier.tail(color: Color, atEnd: Boolean): Modifier = drawBehind {
    val side = TailSize.toPx()
    val onTheRight = atEnd == (layoutDirection == LayoutDirection.Ltr)
    val edge = if (onTheRight) size.width else 0f
    val outwards = if (onTheRight) side / 2 else -side / 2
    val triangle = Path().apply {
        moveTo(edge - outwards, size.height - side)
        lineTo(edge + outwards, size.height)
        lineTo(edge - outwards, size.height)
        close()
    }
    drawPath(triangle, color)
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
internal fun ChatBubbleGroupPreview() {
    Column(Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(ChatBubbleDefaults.SenderSpacing)) {
        Column(verticalArrangement = Arrangement.spacedBy(ChatBubbleDefaults.GroupSpacing)) {
            ChatBubble(text = "Are we still on for the hike?", sender = MessageSender.Other, groupPosition = BubbleGroupPosition.First)
            ChatBubble(text = "Meeting at 7 at the trailhead", sender = MessageSender.Other, groupPosition = BubbleGroupPosition.Last, timestamp = "08:41")
        }
        Column(verticalArrangement = Arrangement.spacedBy(ChatBubbleDefaults.GroupSpacing)) {
            ChatBubble(text = "Yes!", groupPosition = BubbleGroupPosition.First)
            ChatBubble(text = "Bringing snacks", groupPosition = BubbleGroupPosition.Middle)
            ChatBubble(text = "See you there", groupPosition = BubbleGroupPosition.Last, timestamp = "08:43", status = MessageStatus.Read)
        }
    }
}

@PreviewFontScale
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun ChatBubbleRepliesPreview() {
    val long = "The weather turns after noon, so let's start early and be back at the car before the rain."
    Column(Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(ChatBubbleDefaults.SenderSpacing)) {
        ChatBubble(text = "Good idea", sender = MessageSender.Other, replyTo = long, timestamp = "08:44")
        ChatBubble(text = long, replyTo = "When do we leave?", timestamp = "08:45", status = MessageStatus.Delivered)
        ChatBubble(text = long, sender = MessageSender.Other, replyTo = long, timestamp = "08:46")
        ChatBubble(text = "OK", replyTo = "7?")
    }
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun ChatBubbleStatusesPreview() {
    Column(Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(ChatBubbleDefaults.SenderSpacing)) {
        MessageStatus.entries.forEach { ChatBubble(text = it.name, timestamp = "09:12", status = it) }
        ChatBubble(text = "Sure, 7 works", sender = MessageSender.Other, replyTo = "Meeting at 7 at the trailhead", showTail = false)
    }
}