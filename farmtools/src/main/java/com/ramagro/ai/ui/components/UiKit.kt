package com.ramagro.ai.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.animation.core.tween
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ramagro.ai.ui.theme.AgroTheme

// Finite, interaction-triggered only. Compose observes system animator duration scale,
// so these transitions settle immediately with Remove animations enabled.
@Composable
private fun selectionColor(target: Color): Color =
    animateColorAsState(targetValue = target, animationSpec = tween(140), label = "farmSelection").value

/** Mirrors host chrome: 48dp pill, 24dp rounded glyph, quiet stroke and finite press. */
@Composable
fun FarmChromeButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = AgroTheme.colors.text
) {
    val c = AgroTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) .92f else 1f,
        animationSpec = spring(dampingRatio = .78f, stiffness = 520f), label = "farmChromePress")
    Surface(onClick = onClick, modifier = modifier.size(48.dp).graphicsLayer {
        scaleX = scale; scaleY = scale
    }, interactionSource = interaction, shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, c.border)) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = description, tint = tint, modifier = Modifier.size(24.dp))
        }
    }
}

@Composable
fun AppHeader(
    title: String,
    onBack: (() -> Unit)? = null,
    right: @Composable RowScope.() -> Unit = {}
) {
    val c = AgroTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (onBack != null) {
                FarmChromeButton(Icons.AutoMirrored.Rounded.ArrowBack, "Back", onBack,
                    modifier = Modifier.testTag("header_back_button"))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
                color = c.text,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            content = right
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val c = AgroTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            modifier = Modifier.weight(1f).semantics { heading() },
            style = MaterialTheme.typography.titleMedium,
            color = c.text
        )
        if (actionLabel != null && onAction != null) {
            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(role = Role.Button, onClick = onAction)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = c.text2
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = c.text2,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

enum class ButtonVariant { PRIMARY, DARK, SOFT, OUTLINE, DANGER }

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: ButtonVariant = ButtonVariant.PRIMARY,
    icon: ImageVector? = null,
    compact: Boolean = false,
    enabled: Boolean = true
) {
    val c = AgroTheme.colors
    val bg = when (variant) {
        ButtonVariant.PRIMARY -> c.primary
        ButtonVariant.DARK -> c.btnDark
        ButtonVariant.SOFT -> c.greenTint
        ButtonVariant.OUTLINE -> c.surface
        ButtonVariant.DANGER -> c.error
    }
    val fg = when (variant) {
        ButtonVariant.PRIMARY -> c.btnDarkFg
        ButtonVariant.DARK -> c.btnDarkFg
        ButtonVariant.SOFT -> c.text
        ButtonVariant.OUTLINE -> c.text
        ButtonVariant.DANGER -> if (c.isDark) Color(0xFF38201E) else Color.White
    }
    val border = if (variant == ButtonVariant.OUTLINE) BorderStroke(1.dp, MaterialTheme.colorScheme.outline) else null
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed && enabled) .96f else 1f, tween(140), label = "farmButtonPress")
    val h = 48.dp
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(50),
        interactionSource = interaction,
        color = if (enabled) bg else c.surface2,
        contentColor = if (enabled) fg else c.textMuted,
        border = border,
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .heightIn(min = h)
            .graphicsLayer { scaleX = scale; scaleY = scale }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = if (compact) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center
            )
        }
    }
}

enum class BadgeTone { NEUTRAL, SUCCESS, WARNING, ERROR, INFO }

@Composable
fun StatusBadge(
    text: String,
    tone: BadgeTone = BadgeTone.NEUTRAL,
    modifier: Modifier = Modifier
) {
    val c = AgroTheme.colors
    val (bg, fg) = when (tone) {
        BadgeTone.SUCCESS -> c.successBg to c.success
        BadgeTone.WARNING -> c.warningBg to c.warning
        BadgeTone.ERROR -> c.errorBg to c.error
        BadgeTone.INFO -> c.skyCard to c.info
        BadgeTone.NEUTRAL -> c.surface2 to c.text2
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .padding(horizontal = 9.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = fg,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun RaCard(
    modifier: Modifier = Modifier,
    containerColor: Color = AgroTheme.colors.surface,
    borderColor: Color = AgroTheme.colors.border,
    cornerRadius: Dp = 24.dp,
    padding: Dp = 16.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    if (onClick != null) {
        val interaction = remember { MutableInteractionSource() }
        val pressed by interaction.collectIsPressedAsState()
        val scale by animateFloatAsState(if (pressed) .99f else 1f, tween(100), label = "farmCardPress")
        Surface(
            onClick = onClick,
            interactionSource = interaction,
            modifier = modifier.fillMaxWidth().minimumInteractiveComponentSize().graphicsLayer {
                scaleX = scale; scaleY = scale
            },
            shape = shape,
            color = containerColor,
            contentColor = AgroTheme.colors.text,
            border = BorderStroke(1.dp, borderColor)
        ) {
            Column(modifier = Modifier.padding(padding), content = content)
        }
    } else {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = shape,
            color = containerColor,
            contentColor = AgroTheme.colors.text,
            border = BorderStroke(1.dp, borderColor)
        ) {
            Column(modifier = Modifier.padding(padding), content = content)
        }
    }
}

@Composable
fun SearchBar(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    onSubmit: (() -> Unit)? = null
) {
    val c = AgroTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(50))
            .background(c.surface2)
            .border(1.dp, c.border, RoundedCornerShape(50))
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(Icons.Rounded.Search, contentDescription = null, tint = c.textMuted, modifier = Modifier.size(24.dp))
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) {
                Text(placeholder, color = c.textMuted, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = c.text),
                cursorBrush = SolidColor(c.primary),
                keyboardOptions = KeyboardOptions(imeAction = if (onSubmit == null) ImeAction.Done else ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { if (value.isNotBlank()) onSubmit?.invoke() }),
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = placeholder }
            )
        }
        if (value.isNotEmpty()) {
            IconButton(onClick = { onValueChange("") }) {
                Icon(Icons.Rounded.Close, contentDescription = "Clear / हटाएँ", tint = c.textMuted, modifier = Modifier.size(17.dp))
            }
        }
        if (onSubmit != null && value.isNotBlank()) {
            IconButton(onClick = onSubmit, modifier = Modifier.testTag("farm_search_submit")) {
                Icon(Icons.Rounded.ArrowForward, contentDescription = "Search / खोजें", tint = c.primary,
                    modifier = Modifier.size(22.dp))
            }
        }
    }
}

@Composable
fun AudioControls(
    speaking: Boolean,
    onToggle: () -> Unit,
    labelListen: String = "सुनें",
    labelStop: String = "रोकें"
) {
    val c = AgroTheme.colors
    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(999.dp),
        color = if (speaking) c.primary else c.greenTint,
        contentColor = if (speaking) (c.btnDarkFg) else c.primary,
        modifier = Modifier.minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = if (speaking) Icons.Rounded.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                contentDescription = if (speaking) labelStop else labelListen,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = if (speaking) labelStop else labelListen,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun SegmentedToggle(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = AgroTheme.colors
    if (options.isEmpty()) return
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .border(1.dp, c.border, RoundedCornerShape(24.dp))
            .padding(4.dp)
    ) {
        val fontScale = LocalDensity.current.fontScale
        val columns = farmSegmentColumns(options.size, maxWidth.value, fontScale)
        Column(Modifier.fillMaxWidth().selectableGroup(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            options.indices.toList().chunked(columns).forEach { group ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    group.forEach { idx ->
                        val active = idx == selectedIndex
                        Box(
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .background(selectionColor(if (active) c.primary else Color.Transparent))
                                .selectable(active, role = Role.Tab, onClick = { onSelect(idx) })
                                .padding(vertical = 8.dp, horizontal = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(options[idx], style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (active) c.btnDarkFg else c.text2,
                                textAlign = TextAlign.Center)
                        }
                    }
                    repeat(columns - group.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}


@Composable
fun FilterChipPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier,
    iconTint: Color? = null
) {
    val c = AgroTheme.colors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = selectionColor(if (selected) c.primary else c.surface2),
        contentColor = if (selected) (c.btnDarkFg) else c.text2,
        border = BorderStroke(1.dp, if (selected) c.primary else MaterialTheme.colorScheme.outline),
        modifier = modifier.minimumInteractiveComponentSize().semantics { this.selected = selected; role = Role.Button }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = if (!selected && iconTint != null) iconTint else LocalContentColor.current, modifier = Modifier.size(17.dp))
            }
            Text(text, style = MaterialTheme.typography.labelLarge, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium, maxLines = 1)
        }
    }
}

@Composable
fun EmptyState(
    title: String,
    desc: String = "",
    icon: ImageVector = Icons.Rounded.Info,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val c = AgroTheme.colors
    RaCard(padding = 24.dp) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(c.surface2),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = c.primary, modifier = Modifier.size(24.dp))
            }
            Text(title, style = MaterialTheme.typography.titleMedium, color = c.text, textAlign = TextAlign.Center)
            if (desc.isNotBlank()) {
                Text(desc, style = MaterialTheme.typography.bodyMedium, color = c.text2, textAlign = TextAlign.Center)
            }
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(4.dp))
                PrimaryButton(
                    text = actionLabel,
                    onClick = onAction,
                    compact = true,
                    modifier = Modifier.widthIn(max = 220.dp)
                )
            }
        }
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    cancelLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val c = AgroTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.surface,
        title = { Text(title, style = MaterialTheme.typography.titleMedium, color = c.text) },
        text = { Text(message, style = MaterialTheme.typography.bodyMedium, color = c.text2) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = c.error, contentColor = MaterialTheme.colorScheme.onError)
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(cancelLabel, color = c.text2)
            }
        }
    )
}

@Composable
fun OfflineBanner(lang: String) {
    val c = AgroTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(c.warningBg)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Rounded.WifiOff, contentDescription = null, tint = c.warning, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(6.dp))
        Text(
            text = if (lang == "en") "Offline · saved records and local tools available" else "ऑफ़लाइन · सहेजे रिकॉर्ड और स्थानीय औज़ार उपलब्ध",
            color = c.warning,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}


@Composable
fun WeatherGlyph(condition: String, size: Dp = 36.dp) {
    val c = AgroTheme.colors
    val kind = classifyWeatherGlyph(condition)
    val (icon, tint) = when (kind) {
        FarmWeatherIcon.STORM -> Icons.Rounded.Thunderstorm to (if (c.isDark) Color(0xFFCCB4F4) else Color(0xFF475569))
        FarmWeatherIcon.RAIN -> Icons.Rounded.WaterDrop to c.info
        FarmWeatherIcon.FOG -> Icons.Rounded.Cloud to c.textMuted
        FarmWeatherIcon.CLOUD -> Icons.Rounded.WbCloudy to (if (c.isDark) Color(0xFF9DDDE0) else Color(0xFF0369A1))
        FarmWeatherIcon.SUN -> Icons.Rounded.WbSunny to c.warning
        FarmWeatherIcon.UNKNOWN -> Icons.Rounded.CloudOff to c.textMuted
    }
    // A quick reveal on an actual weather change, never a perpetual icon animation.
    val reveal = remember(condition) { Animatable(0f) }
    LaunchedEffect(reveal) { reveal.animateTo(1f, animationSpec = tween(180)) }
    Icon(icon, contentDescription = condition.takeIf { it.isNotBlank() }, tint = tint, modifier = Modifier.size(size).graphicsLayer {
        val phase = reveal.value
        alpha = .8f + .2f*phase
        scaleX = .9f + .1f*phase
        scaleY = scaleX
    })
}

@Composable
fun BottomNavigationBar(
    currentRoute: String,
    lang: String,
    onNavigate: (String) -> Unit,
    onScan: () -> Unit
) {
    val c = AgroTheme.colors
    Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(28.dp),
            border = BorderStroke(1.dp, c.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                val isTools = currentRoute !in setOf("home", "reports", "report", "scanner", "profile")
                NavItem(
                    label = if (lang == "en") "Home" else "होम",
                    icon = if (currentRoute == "home") Icons.Filled.Home else Icons.Outlined.Home,
                    selected = currentRoute == "home",
                    onClick = { onNavigate("home") },
                    modifier = Modifier.weight(1f).testTag("nav_home")
                )
                NavItem(
                    label = if (lang == "en") "Reports" else "रिपोर्ट",
                    icon = if (currentRoute == "reports" || currentRoute == "report") Icons.Filled.Description else Icons.Outlined.Description,
                    selected = currentRoute == "reports" || currentRoute == "report",
                    onClick = { onNavigate("reports") },
                    modifier = Modifier.weight(1f).testTag("nav_reports")
                )
                // Center elevated Scan button
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 64.dp)
                        .clickable(role = Role.Button, onClick = onScan)
                        .testTag("nav_scan"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(c.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.QrCodeScanner,
                            contentDescription = null,
                            tint = c.btnDarkFg,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(if (lang == "en") "Scan" else "स्कैन", style = MaterialTheme.typography.labelSmall,
                        color = c.text, maxLines = 1)
                }
                NavItem(
                    label = if (lang == "en") "Tools" else "औज़ार",
                    icon = if (isTools) Icons.Rounded.Apps else Icons.Rounded.GridView,
                    selected = isTools,
                    onClick = { onNavigate("services") },
                    modifier = Modifier.weight(1f).testTag("nav_tools")
                )
                NavItem(
                    label = if (lang == "en") "Profile" else "प्रोफाइल",
                    icon = if (currentRoute == "profile") Icons.Filled.Person else Icons.Outlined.Person,
                    selected = currentRoute == "profile",
                    onClick = { onNavigate("profile") },
                    modifier = Modifier.weight(1f).testTag("nav_profile")
                )
            }
        }
    }
}

@Composable
private fun NavItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = AgroTheme.colors
    Column(
        modifier = modifier
            .heightIn(min = 64.dp)
            .semantics { this.selected = selected }
            .clip(RoundedCornerShape(50))
            .clickable(role = Role.Button, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(selectionColor(if (selected) c.primary else Color.Transparent))
                .padding(horizontal = 12.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) c.btnDarkFg else c.text2,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) c.text else c.textMuted,
            maxLines = 1
        )
    }
}
