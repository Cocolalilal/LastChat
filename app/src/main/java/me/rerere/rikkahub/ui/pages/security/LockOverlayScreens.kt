package me.rerere.rikkahub.ui.pages.security

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonShapes
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
val AppLockIndicatorShapes = mutableListOf(
    MaterialShapes.Triangle,
    MaterialShapes.Pentagon,
    MaterialShapes.Circle,
    MaterialShapes.Arrow,
    MaterialShapes.Pill,
    MaterialShapes.Cookie4Sided,
    MaterialShapes.Heart,
    MaterialShapes.PixelTriangle,
    MaterialShapes.PixelCircle,
    MaterialShapes.Gem,
).apply { shuffle() }

/**
 * Unified dark-theme-aware lock gate overlay used by all three independent layers:
 * - Primary app lock
 * - Assistant chat lock
 * - Assistant settings page lock
 */
@Composable
fun AppLockOverlayGate(
    securitySettings: SecuritySettings,
    title: String,
    subtitle: String? = null,
    credential: LockCredential? = null,
    showCloseButton: Boolean = false,
    onClose: () -> Unit = {},
    onUnlocked: () -> Unit,
    onRecovered: () -> Unit = onUnlocked,
    avatarContent: (@Composable () -> Unit)? = null,
    bottomContent: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    var showForgotDialog by remember { mutableStateOf(false) }
    val custom = securitySettings.customization
    val activeCredential = credential?.takeIf { it.hasCredential } ?: securitySettings.masterCredential
    val effectiveSubtitle = if (custom.showSubtitle) subtitle else null
    val effectiveForgot = custom.showForgotButton && securitySettings.hasRecoveryQuestion

    if (showForgotDialog && effectiveForgot) {
        ForgotLockRecoveryDialog(
            question = securitySettings.securityQuestion,
            onDismiss = { showForgotDialog = false },
            onVerifyAnswer = { answer -> securitySettings.validateRecoveryAnswer(answer) },
            onRecovered = {
                showForgotDialog = false
                onRecovered()
            },
        )
    }

    val attemptCallback: (String) -> Boolean = { input ->
        val valid = activeCredential.validate(input)
        if (valid) onUnlocked()
        valid
    }

    when (activeCredential.lockType) {
        LockType.PATTERN -> PatternLockOverlayScreen(
            modifier = modifier,
            title = title,
            subtitle = effectiveSubtitle,
            showLockIcon = custom.showLockIcon,
            avatarContent = if (custom.showAssistantAvatar) avatarContent else null,
            disableHaptics = securitySettings.disableHaptics,
            showCloseButton = showCloseButton,
            onClose = onClose,
            showForgotButton = effectiveForgot,
            onForgotClick = { showForgotDialog = true },
            onPatternAttempt = attemptCallback,
            bottomContent = bottomContent,
        )

        LockType.PASSWORD -> AlphanumericPasswordOverlayScreen(
            modifier = modifier,
            title = title,
            subtitle = effectiveSubtitle,
            showLockIcon = custom.showLockIcon,
            avatarContent = if (custom.showAssistantAvatar) avatarContent else null,
            showCloseButton = showCloseButton,
            onClose = onClose,
            showForgotButton = effectiveForgot,
            onForgotClick = { showForgotDialog = true },
            onPasswordAttempt = attemptCallback,
            bottomContent = bottomContent,
        )

        LockType.PIN -> PinLockOverlayScreen(
            modifier = modifier,
            title = title,
            subtitle = effectiveSubtitle,
            showLockIcon = custom.showLockIcon,
            avatarContent = if (custom.showAssistantAvatar) avatarContent else null,
            compactKeypad = custom.compactKeypad,
            autoUnlock = securitySettings.autoUnlockEnabled,
            disableHaptics = securitySettings.disableHaptics,
            showCloseButton = showCloseButton,
            onClose = onClose,
            showForgotButton = effectiveForgot,
            onForgotClick = { showForgotDialog = true },
            onPinAttempt = attemptCallback,
            bottomContent = bottomContent,
        )
    }
}

@Composable
fun ForgotLockRecoveryDialog(
    question: String,
    onDismiss: () -> Unit,
    onVerifyAnswer: (String) -> Boolean,
    onRecovered: () -> Unit,
) {
    var answer by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Text(
                text = "Forgot Lock",
                color = MaterialTheme.colorScheme.onSurface,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = question,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                OutlinedTextField(
                    value = answer,
                    onValueChange = {
                        answer = SecurityUtils.sanitizePassword(it)
                        isError = false
                    },
                    label = { Text("Your answer") },
                    singleLine = true,
                    isError = isError,
                    supportingText = if (isError) {
                        { Text("Incorrect answer. Please try again.") }
                    } else null,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (onVerifyAnswer(answer)) {
                        onRecovered()
                    } else {
                        isError = true
                    }
                },
                enabled = answer.isNotBlank(),
            ) {
                Text("Unlock")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PinLockOverlayScreen(
    modifier: Modifier = Modifier,
    title: String,
    subtitle: String? = null,
    showLockIcon: Boolean = true,
    avatarContent: (@Composable () -> Unit)? = null,
    compactKeypad: Boolean = false,
    autoUnlock: Boolean = true,
    disableHaptics: Boolean = false,
    showCloseButton: Boolean = false,
    onClose: () -> Unit = {},
    showForgotButton: Boolean = false,
    onForgotClick: () -> Unit = {},
    onPinAttempt: (String) -> Boolean,
    bottomContent: (@Composable () -> Unit)? = null,
) {
    val windowInfo = LocalWindowInfo.current
    val configuration = LocalConfiguration.current
    val isLandscape = windowInfo.containerSize.width > windowInfo.containerSize.height
    val screenHeightDp = configuration.screenHeightDp.dp

    val passwordState = remember { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }
    val minLength = 4

    // Dark-theme-first surface matching LastChat
    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (showCloseButton) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .statusBarsPadding()
                        .padding(start = 8.dp, top = 8.dp)
                        .align(Alignment.TopStart),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            if (isLandscape) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        if (avatarContent != null) {
                            avatarContent()
                            Spacer(modifier = Modifier.height(12.dp))
                        } else if (showLockIcon) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(32.dp),
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center,
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        PasswordIndicators(passwordLength = passwordState.value.length)
                        if (showError) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Incorrect PIN. Try again.",
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                        if (showForgotButton) {
                            Spacer(modifier = Modifier.height(8.dp))
                            TextButton(onClick = onForgotClick) {
                                Text("Forgot Lock?")
                            }
                        }
                        bottomContent?.invoke()
                    }

                    KeypadSection(
                        passwordState = passwordState,
                        minLength = minLength,
                        disableHaptics = disableHaptics,
                        compact = compactKeypad,
                        onPinAttempt = onPinAttempt,
                        onPasswordChange = {
                            showError = false
                            if (autoUnlock && passwordState.value.length >= minLength) {
                                onPinAttempt(passwordState.value)
                            }
                        },
                        onPinIncorrect = { showError = true },
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .padding(vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val topSpacerHeight = if (screenHeightDp < 600.dp) 8.dp else 20.dp
                    Spacer(modifier = Modifier.height(topSpacerHeight))

                    if (avatarContent != null) {
                        avatarContent()
                    } else if (showLockIcon) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp),
                        )
                    }

                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineMediumEmphasized,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 24.dp),
                    )

                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 24.dp),
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    PasswordIndicators(passwordLength = passwordState.value.length)

                    if (showError) {
                        Text(
                            text = "Incorrect PIN. Try again.",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    if (showForgotButton) {
                        TextButton(onClick = onForgotClick) {
                            Text("Forgot Lock?")
                        }
                    }
                    bottomContent?.invoke()

                    KeypadSection(
                        passwordState = passwordState,
                        minLength = minLength,
                        disableHaptics = disableHaptics,
                        compact = compactKeypad,
                        onPinAttempt = onPinAttempt,
                        onPasswordChange = {
                            showError = false
                            if (autoUnlock && passwordState.value.length >= minLength) {
                                onPinAttempt(passwordState.value)
                            }
                        },
                        onPinIncorrect = { showError = true },
                    )
                }
            }
        }
    }

    BackHandler(enabled = !showCloseButton) { }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PasswordIndicators(
    passwordLength: Int,
) {
    val windowInfo = LocalWindowInfo.current
    val configuration = LocalConfiguration.current
    val screenWidthDp = configuration.screenWidthDp.dp
    val isLandscape = windowInfo.containerSize.width > windowInfo.containerSize.height

    val indicatorSize = remember(screenWidthDp, isLandscape) {
        when {
            screenWidthDp >= 900.dp -> 32.dp
            screenWidthDp >= 600.dp -> 28.dp
            isLandscape -> 26.dp
            else -> 22.dp
        }
    }

    val indicatorSpacing = remember(screenWidthDp, isLandscape) {
        when {
            screenWidthDp >= 900.dp -> 16.dp
            screenWidthDp >= 600.dp -> 14.dp
            isLandscape -> 12.dp
            else -> 8.dp
        }
    }

    val maxWidth = if (isLandscape) {
        minOf(screenWidthDp * 0.5f, 500.dp)
    } else {
        screenWidthDp * 0.85f
    }

    val lazyListState = rememberLazyListState()

    LaunchedEffect(passwordLength) {
        if (passwordLength > 0) {
            lazyListState.animateScrollToItem(index = passwordLength - 1, scrollOffset = 0)
        }
    }

    Box(
        modifier = Modifier
            .width(maxWidth)
            .height(indicatorSize + 32.dp),
        contentAlignment = Alignment.Center,
    ) {
        LazyRow(
            state = lazyListState,
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(
                indicatorSpacing,
                Alignment.CenterHorizontally,
            ),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            items(passwordLength) { index ->
                key("digit_$index") {
                    val isNewest = index == passwordLength - 1
                    var animationTarget by remember { mutableFloatStateOf(0f) }

                    LaunchedEffect(Unit) {
                        animationTarget = 1f
                    }

                    val animationProgress by animateFloatAsState(
                        targetValue = animationTarget,
                        animationSpec = tween(
                            durationMillis = 600,
                            easing = FastOutSlowInEasing,
                        ),
                        label = "indicatorProgress",
                    )

                    val scale = if (isNewest && animationProgress < 1f) {
                        when {
                            animationProgress < 0.6f -> 1.1f + (1f - animationProgress) * 0.4f
                            animationProgress < 0.9f -> 1.1f + (1f - animationProgress) * 0.2f
                            else -> 1f
                        }
                    } else {
                        1f
                    }

                    val shape = when {
                        isNewest && animationProgress < 1f ->
                            AppLockIndicatorShapes[index % AppLockIndicatorShapes.size].toShape()
                        else -> CircleShape
                    }

                    val color = MaterialTheme.colorScheme.primary

                    val collapseProgress = if (isNewest && animationProgress > 0.6f) {
                        ((animationProgress - 0.6f) / 0.4f).coerceIn(0f, 1f)
                    } else {
                        0f
                    }

                    val originalShapeScale = 1f - collapseProgress

                    Box(
                        modifier = Modifier
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            }
                            .size(indicatorSize),
                    ) {
                        if (collapseProgress > 0f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(color = color, shape = CircleShape),
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = originalShapeScale
                                    scaleY = originalShapeScale
                                }
                                .background(color = color, shape = shape),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun KeypadSection(
    passwordState: MutableState<String>,
    minLength: Int,
    disableHaptics: Boolean,
    compact: Boolean = false,
    onPinAttempt: (String) -> Boolean,
    onPasswordChange: () -> Unit,
    onPinIncorrect: () -> Unit,
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val windowInfo = LocalWindowInfo.current

    val isLandscape = windowInfo.containerSize.width > windowInfo.containerSize.height
    val screenWidthDp = configuration.screenWidthDp.dp
    val screenHeightDp = configuration.screenHeightDp.dp

    val horizontalPadding = remember(screenWidthDp, isLandscape) {
        if (isLandscape) 0.dp else screenWidthDp * 0.12f
    }

    val buttonSpacing = remember(screenWidthDp, screenHeightDp, isLandscape) {
        if (isLandscape) screenHeightDp * 0.015f else screenWidthDp * 0.02f
    }

    val availableHeight = (screenHeightDp - 360.dp).coerceAtLeast(220.dp)
    val buttonSize = remember(screenWidthDp, screenHeightDp, isLandscape, buttonSpacing, horizontalPadding, compact) {
        val raw = if (isLandscape) {
            val heightBased = ((screenHeightDp - 96.dp) - buttonSpacing * 3) / 4f
            val widthBased = (screenWidthDp * 0.42f - buttonSpacing * 2) / 3f
            minOf(heightBased, widthBased, 84.dp)
        } else {
            val widthBased = (screenWidthDp - horizontalPadding * 2 - buttonSpacing * 2) / 3.5f
            val heightBased = (availableHeight - buttonSpacing * 3) / 4f
            minOf(widthBased, heightBased, 84.dp)
        }
        val clamped = raw.coerceAtLeast(52.dp)
        if (compact) clamped * 0.86f else clamped
    }

    val onDigitKeyClick: (String) -> Unit = { key ->
        passwordState.value += key
        onPasswordChange()
    }

    val onSpecialKeyClick: (String) -> Unit = { key ->
        when (key) {
            "0" -> {
                passwordState.value += key
                onPasswordChange()
            }

            "backspace" -> {
                if (passwordState.value.isNotEmpty()) {
                    passwordState.value = passwordState.value.dropLast(1)
                    onPasswordChange()
                }
            }

            "proceed" -> {
                if (passwordState.value.length < minLength) {
                    if (!disableHaptics) vibrateLockFeedback(context, 100)
                    passwordState.value = ""
                    onPinIncorrect()
                } else {
                    val ok = onPinAttempt(passwordState.value)
                    if (!ok) {
                        passwordState.value = ""
                        if (!disableHaptics) vibrateLockFeedback(context, 100)
                        onPinIncorrect()
                    }
                }
            }
        }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(buttonSpacing),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = if (isLandscape) {
            Modifier
                .navigationBarsPadding()
                .padding(bottom = 12.dp)
        } else {
            Modifier
                .padding(horizontal = horizontalPadding)
                .navigationBarsPadding()
                .padding(bottom = 16.dp)
        },
    ) {
        KeypadRow(
            disableHaptics = disableHaptics,
            keys = listOf("1", "2", "3"),
            onKeyClick = onDigitKeyClick,
            buttonSize = buttonSize,
            buttonSpacing = buttonSpacing,
        )
        KeypadRow(
            disableHaptics = disableHaptics,
            keys = listOf("4", "5", "6"),
            onKeyClick = onDigitKeyClick,
            buttonSize = buttonSize,
            buttonSpacing = buttonSpacing,
        )
        KeypadRow(
            disableHaptics = disableHaptics,
            keys = listOf("7", "8", "9"),
            onKeyClick = onDigitKeyClick,
            buttonSize = buttonSize,
            buttonSpacing = buttonSpacing,
        )
        KeypadRow(
            disableHaptics = disableHaptics,
            keys = listOf("backspace", "0", "proceed"),
            icons = listOf(
                AppLockBackspaceIcon,
                null,
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            ),
            onKeyClick = onSpecialKeyClick,
            buttonSize = buttonSize,
            buttonSpacing = buttonSpacing,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun KeypadRow(
    disableHaptics: Boolean = false,
    keys: List<String>,
    icons: List<ImageVector?> = emptyList(),
    onKeyClick: (String) -> Unit,
    buttonSize: Dp,
    buttonSpacing: Dp,
) {
    val context = LocalContext.current

    Row(
        horizontalArrangement = Arrangement.spacedBy(buttonSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        keys.forEachIndexed { index, key ->
            val interactionSource = remember { MutableInteractionSource() }
            val isPressed by interactionSource.collectIsPressedAsState()
            val hasIcon = icons.isNotEmpty() && index < icons.size && icons[index] != null

            val targetColor = when {
                isPressed -> MaterialTheme.colorScheme.primaryContainer
                hasIcon -> MaterialTheme.colorScheme.secondaryContainer
                else -> MaterialTheme.colorScheme.surfaceContainerHigh
            }

            val animatedContainerColor by animateColorAsState(
                targetValue = targetColor,
                animationSpec = tween(durationMillis = 150),
                label = "ButtonContainerColorAnimation",
            )

            val normalTextSize = MaterialTheme.typography.headlineLargeEmphasized.fontSize
            val targetFontSize = if (isPressed) normalTextSize * 1.2f else normalTextSize
            val animatedFontSize by animateFloatAsState(
                targetValue = targetFontSize.value,
                animationSpec = tween(durationMillis = 100),
                label = "ButtonTextSizeAnimation",
            )

            val contentColor = when {
                isPressed -> MaterialTheme.colorScheme.onPrimaryContainer
                hasIcon -> MaterialTheme.colorScheme.onSecondaryContainer
                else -> MaterialTheme.colorScheme.onSurface
            }

            FilledTonalButton(
                onClick = {
                    if (!disableHaptics) vibrateLockFeedback(context, 40)
                    onKeyClick(key)
                },
                modifier = Modifier.size(buttonSize).aspectRatio(1f),
                interactionSource = interactionSource,
                shapes = ButtonShapes(
                    shape = CircleShape,
                    pressedShape = RoundedCornerShape(25),
                ),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = animatedContainerColor,
                    contentColor = contentColor,
                ),
                contentPadding = PaddingValues(0.dp),
                elevation = ButtonDefaults.filledTonalButtonElevation(),
            ) {
                if (hasIcon) {
                    Icon(
                        imageVector = icons[index]!!,
                        contentDescription = key,
                        modifier = Modifier.size(buttonSize * 0.45f),
                        tint = contentColor,
                    )
                } else {
                    Text(
                        text = key,
                        color = contentColor,
                        style = MaterialTheme.typography.headlineLargeEmphasized.copy(
                            fontSize = animatedFontSize.sp,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
fun PatternLockOverlayScreen(
    modifier: Modifier = Modifier,
    title: String,
    subtitle: String? = null,
    showLockIcon: Boolean = true,
    avatarContent: (@Composable () -> Unit)? = null,
    disableHaptics: Boolean = false,
    showCloseButton: Boolean = false,
    onClose: () -> Unit = {},
    showForgotButton: Boolean = false,
    onForgotClick: () -> Unit = {},
    onPatternAttempt: (String) -> Boolean,
    bottomContent: (@Composable () -> Unit)? = null,
) {
    val context = LocalContext.current
    val windowInfo = LocalWindowInfo.current
    val isLandscape = windowInfo.containerSize.width > windowInfo.containerSize.height

    var showError by remember { mutableStateOf(false) }
    var shakeTrigger by remember { mutableStateOf(0) }
    var errorShakeOffset by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(shakeTrigger) {
        if (shakeTrigger > 0) {
            errorShakeOffset = 18f
            delay(80)
            errorShakeOffset = -18f
            delay(80)
            errorShakeOffset = 10f
            delay(80)
            errorShakeOffset = 0f
        }
    }

    val shakeAnimation by animateFloatAsState(
        targetValue = errorShakeOffset,
        animationSpec = tween(120, easing = FastOutSlowInEasing),
        label = "patternShake",
    )

    val callback = remember(disableHaptics, onPatternAttempt) {
        object : PatternLockCallback {
            override fun onStart(dot: PatternDot) {
                showError = false
                if (!disableHaptics) vibrateLockFeedback(context, 10)
            }

            override fun onDotConnected(dot: PatternDot) {
                if (!disableHaptics) vibrateLockFeedback(context, 10)
            }

            override fun onResult(result: List<PatternDot>) {
                val patternString = result.joinToString("") { it.id.toString() }
                if (!onPatternAttempt(patternString)) {
                    showError = true
                    shakeTrigger++
                    if (!disableHaptics) vibrateLockFeedback(context, 100)
                }
            }
        }
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (isLandscape) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        if (avatarContent != null) {
                            avatarContent()
                            Spacer(modifier = Modifier.height(12.dp))
                        } else if (showLockIcon) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(32.dp),
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center,
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                        if (showError) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Incorrect pattern. Try again.",
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        if (showForgotButton) {
                            Spacer(modifier = Modifier.height(12.dp))
                            TextButton(onClick = onForgotClick) {
                                Text("Forgot Lock?")
                            }
                        }
                        bottomContent?.invoke()
                    }

                    PatternLock(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .graphicsLayer(translationX = shakeAnimation),
                        dimension = 3,
                        sensitivity = 50f,
                        dotsColor = MaterialTheme.colorScheme.primary,
                        dotsSize = 14f,
                        linesColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                        linesStroke = 6f,
                        animationDuration = 120,
                        callback = callback,
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(vertical = 24.dp, horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Spacer(modifier = Modifier.height(32.dp))
                        if (avatarContent != null) {
                            avatarContent()
                            Spacer(modifier = Modifier.height(16.dp))
                        } else if (showLockIcon) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp),
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                        }
                        Text(
                            text = title,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center,
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                        if (showError) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Incorrect pattern. Try again.",
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.labelLarge,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (showForgotButton) {
                            TextButton(onClick = onForgotClick) {
                                Text("Forgot Lock?")
                            }
                        }
                        bottomContent?.invoke()
                        Spacer(modifier = Modifier.height(8.dp))

                        PatternLock(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .graphicsLayer(translationX = shakeAnimation),
                            dimension = 3,
                            sensitivity = 50f,
                            dotsColor = MaterialTheme.colorScheme.primary,
                            dotsSize = 16f,
                            linesColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                            linesStroke = 7f,
                            animationDuration = 120,
                            callback = callback,
                        )
                    }
                }
            }

            if (showCloseButton) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .statusBarsPadding()
                        .padding(start = 8.dp, top = 8.dp)
                        .align(Alignment.TopStart),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }

    BackHandler(enabled = !showCloseButton) { }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AlphanumericPasswordOverlayScreen(
    modifier: Modifier = Modifier,
    title: String,
    subtitle: String? = null,
    showLockIcon: Boolean = true,
    avatarContent: (@Composable () -> Unit)? = null,
    showCloseButton: Boolean = false,
    onClose: () -> Unit = {},
    showForgotButton: Boolean = false,
    onForgotClick: () -> Unit = {},
    onPasswordAttempt: (String) -> Boolean,
    bottomContent: (@Composable () -> Unit)? = null,
) {
    var passwordState by remember { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }
    var passwordVisible by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val minLength = 4

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (showCloseButton) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .statusBarsPadding()
                        .padding(start = 8.dp, top = 8.dp)
                        .align(Alignment.TopStart),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp)
                    .statusBarsPadding()
                    .navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                if (avatarContent != null) {
                    avatarContent()
                    Spacer(modifier = Modifier.height(16.dp))
                } else if (showLockIcon) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(36.dp),
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMediumEmphasized,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }

                Spacer(modifier = Modifier.height(32.dp))

                OutlinedTextField(
                    value = passwordState,
                    onValueChange = { input ->
                        passwordState = SecurityUtils.sanitizePassword(input)
                        showError = false
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                    label = { Text("Password") },
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (passwordState.length >= minLength) {
                                if (!onPasswordAttempt(passwordState)) {
                                    passwordState = ""
                                    showError = true
                                }
                            }
                        },
                    ),
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                contentDescription = if (passwordVisible) "Hide password" else "Show password",
                            )
                        }
                    },
                    isError = showError,
                    singleLine = true,
                )

                if (showError) {
                    Text(
                        text = "Incorrect password. Try again.",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .align(Alignment.Start),
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = {
                        if (passwordState.length >= minLength) {
                            if (!onPasswordAttempt(passwordState)) {
                                passwordState = ""
                                showError = true
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text("Unlock")
                }

                if (showForgotButton) {
                    Spacer(modifier = Modifier.height(12.dp))
                    TextButton(onClick = onForgotClick) {
                        Text("Forgot Lock?")
                    }
                }
                if (bottomContent != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    bottomContent()
                }
            }
        }
    }

    BackHandler(enabled = !showCloseButton) { }
}
