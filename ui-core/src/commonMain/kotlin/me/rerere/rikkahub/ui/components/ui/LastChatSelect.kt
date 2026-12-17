package me.rerere.rikkahub.ui.components.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import me.rerere.rikkahub.ui.motion.LocalMotionPolicy
import me.rerere.rikkahub.ui.theme.AppShapes

/** Android `Select`: pill dropdown, not a row of filter chips. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> LastChatSelect(
    options: List<T>,
    selectedOption: T,
    onOptionSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
    optionToString: @Composable (T) -> String = { it.toString() },
    onHaptic: () -> Unit = {},
) {
    var expanded by remember { mutableStateOf(false) }
    val reduceMotion = LocalMotionPolicy.current.reduceMotion
    val targetRotation = if (expanded) 180f else 0f
    val rotation by if (reduceMotion) {
        rememberUpdatedState(targetRotation)
    } else {
        animateFloatAsState(
            targetValue = targetRotation,
            animationSpec = spring(dampingRatio = 1f, stiffness = 800f),
            label = "select_arrow_rotation",
        )
    }
    ExposedDropdownMenuBox(
        modifier = modifier.wrapContentWidth(Alignment.End),
        expanded = expanded,
        onExpandedChange = { next ->
            onHaptic()
            expanded = next
        },
    ) {
        Surface(
            tonalElevation = 4.dp,
            shape = AppShapes.ButtonPill,
            modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
        ) {
            Row(
                modifier = Modifier.padding(vertical = 12.dp, horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = optionToString(selectedOption),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End,
                )
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Expand",
                    modifier = Modifier.rotate(rotation),
                )
            }
        }
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            shape = AppShapes.CardMedium,
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    onClick = {
                        onHaptic()
                        onOptionSelected(option)
                        expanded = false
                    },
                    text = {
                        Text(
                            text = optionToString(option),
                            maxLines = 1,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    },
                )
            }
        }
    }
}
