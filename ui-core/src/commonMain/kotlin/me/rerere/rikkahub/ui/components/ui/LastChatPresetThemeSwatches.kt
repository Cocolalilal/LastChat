package me.rerere.rikkahub.ui.components.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import me.rerere.rikkahub.ui.theme.presetColorScheme

private data class LastChatPresetSwatch(val id: String, val label: String)

private val LastChatPresetSwatches = listOf(
    LastChatPresetSwatch("seafoam_mint", "Seafoam Mint"),
    LastChatPresetSwatch("ocean", "Ocean Blue"),
    LastChatPresetSwatch("sakura", "Sakura Pink"),
    LastChatPresetSwatch("spring", "Meadow Green"),
    LastChatPresetSwatch("autumn", "Autumn Yellow"),
    LastChatPresetSwatch("black", "Neutral Black"),
)

/** Android `PresetThemeButtonGroup`: circular four-quadrant swatches. */
@Composable
fun LastChatPresetThemeSwatches(
    themeId: String,
    darkTheme: Boolean,
    onChangeTheme: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()
    val fade = MaterialTheme.colorScheme.surface
    Box(modifier) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(scrollState).padding(12.dp),
        horizontalArrangement = Arrangement.SpaceAround,
    ) {
        LastChatPresetSwatches.forEach { theme ->
            val scheme = presetColorScheme(theme.id, darkTheme)
            val selected = theme.id == themeId || (themeId.isBlank() && theme.id == "seafoam_mint")
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onChangeTheme(theme.id) }
                    .padding(8.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Canvas(
                        modifier = Modifier.clip(CircleShape).size(48.dp),
                    ) {
                        drawRect(color = scheme.primaryContainer, size = size)
                        drawRect(
                            color = scheme.secondaryContainer,
                            size = size,
                            topLeft = Offset(size.width / 2, 0f),
                        )
                        drawRect(
                            color = scheme.tertiaryContainer,
                            size = size,
                            topLeft = Offset(size.width / 2, size.height / 2),
                        )
                        drawCircle(
                            color = scheme.primary,
                            radius = if (selected) 12.dp.toPx() else 8.dp.toPx(),
                            center = Offset(size.width / 2, size.height / 2),
                        )
                    }
                    if (selected) {
                        Icon(
                            Icons.Rounded.Check,
                            contentDescription = null,
                            tint = scheme.contentColorFor(scheme.onPrimary),
                        )
                    }
                }
                Text(
                    theme.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.primary,
                )
            }
        }
    }
        if (scrollState.value > 0) {
            Box(
                Modifier
                    .align(Alignment.CenterStart)
                    .width(24.dp)
                    .height(80.dp)
                    .background(Brush.horizontalGradient(listOf(fade, Color.Transparent))),
            )
        }
        if (scrollState.value < scrollState.maxValue) {
            Box(
                Modifier
                    .align(Alignment.CenterEnd)
                    .width(24.dp)
                    .height(80.dp)
                    .background(Brush.horizontalGradient(listOf(Color.Transparent, fade))),
            )
        }
    }
}
