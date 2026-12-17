package me.rerere.rikkahub.ui.components.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import me.rerere.rikkahub.ui.theme.AppShapes

/**
 * Android `Tag` colors from `ui/theme/Color.kt` `lightExtendColors` / `darkExtendColors`.
 * INFO uses blue2/blue8, SUCCESS green2/green9, WARNING orange2/orange8.
 */
enum class LastChatTagType { INFO, SUCCESS, WARNING }

fun lastChatTagColors(type: LastChatTagType, dark: Boolean): Pair<Color, Color> = when (type) {
    LastChatTagType.INFO -> if (dark) {
        Color(5, 47, 120) to Color(161, 213, 253)
    } else {
        Color(195, 231, 254) to Color(17, 75, 163)
    }
    LastChatTagType.SUCCESS -> if (dark) {
        Color(4, 102, 37) to Color(178, 240, 183)
    } else {
        Color(175, 240, 181) to Color(0, 102, 34)
    }
    LastChatTagType.WARNING -> if (dark) {
        Color(121, 48, 4) to Color(255, 205, 135)
    } else {
        Color(255, 228, 186) to Color(166, 69, 0)
    }
}

@Composable
fun LastChatTag(
    type: LastChatTagType,
    darkTheme: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    val (background, text) = lastChatTagColors(type, darkTheme)
    ProvideTextStyle(MaterialTheme.typography.labelSmall.copy(color = text)) {
        Row(
            modifier = modifier
                .clip(AppShapes.Tag)
                .background(background)
                .padding(horizontal = 6.dp, vertical = 1.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

/** Android `ModelCard` row chrome: 12.dp padding, titleSmall, tag column, trailing handle. */
@Composable
fun LastChatModelCardChrome(
    title: String,
    icon: @Composable () -> Unit,
    tags: @Composable () -> Unit,
    dragHandle: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    androidx.compose.foundation.layout.Row(
        modifier = modifier.padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon()
        androidx.compose.foundation.layout.Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            tags()
        }
        dragHandle()
    }
}

/** iOS provider rows. Android passes its own icon and tag composables to [LastChatModelCardChrome]. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LastChatModelCard(
    name: String,
    darkTheme: Boolean,
    typeLabel: String,
    showInputImage: Boolean,
    showOutputImage: Boolean,
    tool: Boolean,
    reasoning: Boolean,
    modifier: Modifier = Modifier,
    iconName: String = name,
) {
    LastChatModelCardChrome(
        title = name,
        modifier = modifier,
        icon = {
            LastChatBrandIcon(
                name = iconName,
                size = 32.dp,
                tint = MaterialTheme.colorScheme.onSurface,
            )
        },
        dragHandle = { Icon(Icons.Rounded.DragIndicator, contentDescription = null) },
        tags = {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                LastChatTag(LastChatTagType.INFO, darkTheme) {
                    Text(typeLabel)
                }
                LastChatTag(LastChatTagType.SUCCESS, darkTheme) {
                    val iconSize = with(LocalDensity.current) { LocalTextStyle.current.lineHeight.toDp() }
                    Icon(Icons.Rounded.Title, null, Modifier.size(iconSize).padding(1.dp))
                    if (showInputImage) {
                        Icon(Icons.Rounded.Image, null, Modifier.size(iconSize).padding(1.dp))
                    }
                    Icon(Icons.Rounded.ChevronRight, null, Modifier.size(iconSize))
                    Icon(Icons.Rounded.Title, null, Modifier.size(iconSize).padding(1.dp))
                    if (showOutputImage) {
                        Icon(Icons.Rounded.Image, null, Modifier.size(iconSize).padding(1.dp))
                    }
                }
                if (tool) {
                    LastChatTag(LastChatTagType.WARNING, darkTheme) {
                        val iconSize = with(LocalDensity.current) { LocalTextStyle.current.lineHeight.toDp() }
                        Icon(Icons.Rounded.Build, null, Modifier.size(iconSize))
                    }
                }
                if (reasoning) {
                    LastChatTag(LastChatTagType.INFO, darkTheme) {
                        val iconSize = with(LocalDensity.current) { LocalTextStyle.current.lineHeight.toDp() }
                        Icon(Icons.Rounded.Lightbulb, null, Modifier.size(iconSize))
                    }
                }
            }
        },
    )
}
