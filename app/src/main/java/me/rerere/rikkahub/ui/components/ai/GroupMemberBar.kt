package me.rerere.rikkahub.ui.components.ai

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import me.rerere.rikkahub.R
import me.rerere.rikkahub.data.model.Assistant
import me.rerere.rikkahub.ui.components.ui.UIAvatar
import me.rerere.rikkahub.ui.hooks.HapticPattern
import me.rerere.rikkahub.ui.hooks.rememberPremiumHaptics
import me.rerere.rikkahub.ui.modifier.blurredContainerColor
import me.rerere.rikkahub.ui.modifier.lastChatBlurEffect
import me.rerere.rikkahub.ui.modifier.lastChatSoftEdgeBorder

/**
 * Horizontal pill bar displayed above the chat input in group chats (in place of quick-message
 * suggestions).
 *
 * - First pill: **Auto** toggle (off by default). When ON, member pills fade out and the host
 *   model orchestrates who replies.
 * - Remaining pills: one per resolved group member in order (avatar + name). Tapping a pill
 *   sends any current draft and triggers that member's reply.
 */
@Composable
fun GroupMemberBar(
    members: List<Assistant>,
    autoMode: Boolean,
    loading: Boolean,
    onToggleAuto: () -> Unit,
    onSelectMember: (Assistant) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberPremiumHaptics()
    val defaultAssistantName = stringResource(R.string.assistant_page_default_assistant)
    val autoContainerColor by animateColorAsState(
        targetValue = if (autoMode) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            blurredContainerColor(MaterialTheme.colorScheme.surfaceContainer)
        },
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 350f),
        label = "group_auto_bg",
    )
    val autoContentColor by animateColorAsState(
        targetValue = if (autoMode) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 350f),
        label = "group_auto_fg",
    )
    val autoBorder = if (autoMode) {
        BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
    } else {
        lastChatSoftEdgeBorder()
    }
    val memberContainerColor = MaterialTheme.colorScheme.surfaceContainer
    val memberBorder = lastChatSoftEdgeBorder()

    Row(
        modifier = modifier
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // First pill: Auto mode toggle
        Surface(
            shape = CircleShape,
            color = autoContainerColor,
            border = autoBorder,
            modifier = Modifier
                .height(34.dp)
                .clip(CircleShape)
                .then(
                    if (!autoMode) {
                        Modifier.lastChatBlurEffect(MaterialTheme.colorScheme.surfaceContainer, CircleShape)
                    } else {
                        Modifier
                    }
                )
                .clickable(enabled = !loading) {
                    haptics.perform(HapticPattern.Pop)
                    onToggleAuto()
                }
                .alpha(if (loading) 0.6f else 1f),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = autoContentColor,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = stringResource(R.string.group_member_bar_auto),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (autoMode) FontWeight.SemiBold else FontWeight.Medium,
                    ),
                    color = autoContentColor,
                    maxLines = 1,
                )
            }
        }

        // Member pills fade out when Auto mode is active
        AnimatedVisibility(
            visible = !autoMode,
            enter = fadeIn() + expandHorizontally(),
            exit = fadeOut() + shrinkHorizontally(),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                members.forEach { member ->
                    val label = member.name.ifBlank { defaultAssistantName }
                    Surface(
                        shape = CircleShape,
                        color = blurredContainerColor(memberContainerColor),
                        border = memberBorder,
                        modifier = Modifier
                            .height(34.dp)
                            .clip(CircleShape)
                            .lastChatBlurEffect(memberContainerColor, CircleShape)
                            .clickable(enabled = !loading) {
                                haptics.perform(HapticPattern.Send)
                                onSelectMember(member)
                            }
                            .alpha(if (loading) 0.55f else 1f),
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 5.dp, end = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            UIAvatar(
                                name = label,
                                value = member.avatar,
                                modifier = Modifier.size(24.dp),
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}
