package me.rerere.rikkahub.ui.components.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import me.rerere.rikkahub.data.model.Assistant
import me.rerere.rikkahub.data.model.Avatar

/**
 * Renders overlapping circular avatars of group members.
 * Used in group list rows, picker sheets, and chat headers.
 */
@Composable
fun StackedMemberAvatars(
    members: List<Assistant>,
    modifier: Modifier = Modifier,
    avatarSize: Dp = 28.dp,
    overlap: Dp = 10.dp,
    maxVisible: Int = 3,
    borderColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    onClick: (() -> Unit)? = null,
) {
    if (members.isEmpty()) return
    val visible = members.take(maxVisible)
    val extraCount = (members.size - visible.size).coerceAtLeast(0)
    val slotCount = visible.size + if (extraCount > 0) 1 else 0
    val step = (avatarSize - overlap).coerceAtLeast(8.dp)
    val totalWidth = avatarSize + step * (slotCount - 1)

    Box(
        modifier = modifier
            .width(totalWidth)
            .let { base ->
                if (onClick != null) base.clickable { onClick() } else base
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        visible.forEachIndexed { index, member ->
            Box(
                modifier = Modifier
                    .offset(x = step * index)
                    .zIndex((slotCount - index).toFloat())
                    .size(avatarSize)
                    .clip(CircleShape)
                    .border(1.5.dp, borderColor, CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                contentAlignment = Alignment.Center,
            ) {
                UIAvatar(
                    name = member.name.ifBlank { "?" },
                    value = member.avatar,
                    modifier = Modifier.size(avatarSize - 2.dp),
                )
            }
        }
        if (extraCount > 0) {
            Box(
                modifier = Modifier
                    .offset(x = step * visible.size)
                    .zIndex(0f)
                    .size(avatarSize)
                    .clip(CircleShape)
                    .border(1.5.dp, borderColor, CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "+$extraCount",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
        }
    }
}

/**
 * Square-footprint group avatar for cards, list rows, and icon slots.
 * If the group defines a custom avatar override (anything other than [Avatar.Dummy]),
 * displays that custom avatar; otherwise renders a stacked cluster of member avatars.
 */
@Composable
fun GroupAvatar(
    group: Assistant,
    members: List<Assistant>,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    borderColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    onClick: (() -> Unit)? = null,
) {
    val hasCustomOverride = group.avatar !is Avatar.Dummy
    if (hasCustomOverride || members.isEmpty()) {
        UIAvatar(
            name = group.name.ifBlank { "G" },
            value = group.avatar,
            modifier = modifier.size(size),
            onClick = onClick,
        )
        return
    }

    val visible = members.take(3)
    val miniSize = when (visible.size) {
        1 -> size
        2 -> size * 0.68f
        else -> size * 0.58f
    }

    Box(
        modifier = modifier
            .size(size)
            .let { base ->
                if (onClick != null) base.clickable { onClick() } else base
            },
    ) {
        when (visible.size) {
            1 -> {
                UIAvatar(
                    name = visible[0].name.ifBlank { "?" },
                    value = visible[0].avatar,
                    modifier = Modifier.size(size),
                )
            }

            2 -> {
                MemberMiniAvatar(
                    member = visible[0],
                    size = miniSize,
                    borderColor = borderColor,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .zIndex(2f),
                )
                MemberMiniAvatar(
                    member = visible[1],
                    size = miniSize,
                    borderColor = borderColor,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .zIndex(1f),
                )
            }

            else -> {
                MemberMiniAvatar(
                    member = visible[0],
                    size = miniSize,
                    borderColor = borderColor,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .zIndex(3f),
                )
                MemberMiniAvatar(
                    member = visible[1],
                    size = miniSize,
                    borderColor = borderColor,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .zIndex(2f),
                )
                MemberMiniAvatar(
                    member = visible[2],
                    size = miniSize,
                    borderColor = borderColor,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .zIndex(1f),
                )
            }
        }
    }
}

@Composable
private fun MemberMiniAvatar(
    member: Assistant,
    size: Dp,
    borderColor: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .border(1.5.dp, borderColor, CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center,
    ) {
        UIAvatar(
            name = member.name.ifBlank { "?" },
            value = member.avatar,
            modifier = Modifier.size(size - 2.dp),
        )
    }
}
