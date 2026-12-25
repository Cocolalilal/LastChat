package me.rerere.rikkahub.ui.pages.security

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/**
 * Full-screen setup/change credential flow supporting PIN, Pattern, and Alphanumeric Password,
 * styled with LastChat's dark theme and AppLock's expressive components.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LockSetupScreen(
    initialType: LockType,
    disableHaptics: Boolean,
    onCancel: () -> Unit,
    onSave: (type: LockType, hashedSecret: String) -> Unit,
) {
    var selectedType by remember { mutableStateOf(initialType) }
    var draftSecret by remember { mutableStateOf("") }
    var confirmSecret by remember { mutableStateOf("") }
    var isConfirmationMode by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var passwordVisible by remember { mutableStateOf(false) }

    val minLength = 4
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
    val buttonSize = remember(screenWidthDp, screenHeightDp, isLandscape, buttonSpacing, horizontalPadding) {
        if (isLandscape) {
            val h = (screenHeightDp * 0.8f - buttonSpacing * 3) / 4f
            val w = (screenWidthDp * 0.45f - buttonSpacing * 2) / 3f
            minOf(h, w)
        } else {
            val availableWidth = screenWidthDp - horizontalPadding * 2
            (availableWidth - buttonSpacing * 2) / 3.5f
        }
    }

    fun switchMode(newType: LockType) {
        selectedType = newType
        draftSecret = ""
        confirmSecret = ""
        isConfirmationMode = false
        errorMessage = null
    }

    fun handleSubmit() {
        val current = if (isConfirmationMode) confirmSecret else draftSecret
        if (current.length < minLength) {
            errorMessage = when (selectedType) {
                LockType.PIN -> "PIN must be at least 4 digits"
                LockType.PATTERN -> "Pattern must connect at least 4 dots"
                LockType.PASSWORD -> "Password must be at least 4 characters"
            }
            if (!disableHaptics) vibrateLockFeedback(context, 80)
            return
        }

        if (!isConfirmationMode) {
            isConfirmationMode = true
            errorMessage = null
        } else {
            if (draftSecret == confirmSecret) {
                onSave(selectedType, SecurityUtils.hashSecret(draftSecret))
            } else {
                errorMessage = when (selectedType) {
                    LockType.PIN -> "PINs don't match. Try again."
                    LockType.PATTERN -> "Patterns don't match. Try again."
                    LockType.PASSWORD -> "Passwords don't match. Try again."
                }
                confirmSecret = ""
                if (!disableHaptics) vibrateLockFeedback(context, 100)
            }
        }
    }

    BackHandler(onBack = onCancel)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    val label = when (selectedType) {
                        LockType.PIN -> if (isConfirmationMode) "Confirm PIN" else "Set PIN"
                        LockType.PATTERN -> if (isConfirmationMode) "Confirm Pattern" else "Set Pattern"
                        LockType.PASSWORD -> if (isConfirmationMode) "Confirm Password" else "Set Password"
                    }
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleMediumEmphasized,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onCancel) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Cancel",
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                ),
            )
        },
    ) { innerPadding ->
        when (selectedType) {
            LockType.PIN -> {
                val activePin = if (isConfirmationMode) confirmSecret else draftSecret
                val onKeyClick: (String) -> Unit = { key ->
                    val current = if (isConfirmationMode) confirmSecret else draftSecret
                    val update: (String) -> Unit = { value ->
                        if (isConfirmationMode) confirmSecret = value else draftSecret = value
                    }
                    when (key) {
                        "backspace" -> {
                            if (current.isNotEmpty()) update(current.dropLast(1))
                            errorMessage = null
                        }
                        "proceed" -> handleSubmit()
                        else -> {
                            if (current.length < SecurityUtils.MAX_PASSWORD_LENGTH) {
                                update(current + key)
                                errorMessage = null
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .navigationBarsPadding()
                        .padding(bottom = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (isConfirmationMode) "Re-enter your new PIN" else "Create a new PIN",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center,
                    )
                    if (errorMessage != null) {
                        Text(
                            text = errorMessage!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(horizontal = 24.dp),
                        )
                    }
                    PasswordIndicators(passwordLength = activePin.length)
                    Text(
                        text = if (isConfirmationMode) "Must match the first PIN" else "Minimum 4 digits",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.alpha(0.85f),
                    )
                    Spacer(modifier = Modifier.weight(1f))

                    if (isConfirmationMode) {
                        TextButton(
                            onClick = {
                                isConfirmationMode = false
                                draftSecret = ""
                                confirmSecret = ""
                                errorMessage = null
                            },
                        ) {
                            Text("Start Over")
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { switchMode(LockType.PATTERN) }) {
                                Text("Use Pattern")
                            }
                            TextButton(onClick = { switchMode(LockType.PASSWORD) }) {
                                Text("Use Password")
                            }
                        }
                    }

                    Column(
                        verticalArrangement = Arrangement.spacedBy(buttonSpacing),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = horizontalPadding),
                    ) {
                        KeypadRow(
                            disableHaptics = disableHaptics,
                            keys = listOf("1", "2", "3"),
                            onKeyClick = onKeyClick,
                            buttonSize = buttonSize,
                            buttonSpacing = buttonSpacing,
                        )
                        KeypadRow(
                            disableHaptics = disableHaptics,
                            keys = listOf("4", "5", "6"),
                            onKeyClick = onKeyClick,
                            buttonSize = buttonSize,
                            buttonSpacing = buttonSpacing,
                        )
                        KeypadRow(
                            disableHaptics = disableHaptics,
                            keys = listOf("7", "8", "9"),
                            onKeyClick = onKeyClick,
                            buttonSize = buttonSize,
                            buttonSpacing = buttonSpacing,
                        )
                        KeypadRow(
                            disableHaptics = disableHaptics,
                            keys = listOf("backspace", "0", "proceed"),
                            icons = listOf(
                                AppLockBackspaceIcon,
                                null,
                                if (isConfirmationMode) Icons.Rounded.Check else Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            ),
                            onKeyClick = onKeyClick,
                            buttonSize = buttonSize,
                            buttonSpacing = buttonSpacing,
                        )
                    }
                }
            }

            LockType.PATTERN -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .navigationBarsPadding()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (isConfirmationMode) "Draw pattern again" else "Draw a new pattern",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        if (errorMessage != null) {
                            Text(
                                text = errorMessage!!,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.labelLarge,
                                textAlign = TextAlign.Center,
                            )
                        } else {
                            Text(
                                text = "Connect at least 4 dots",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        PatternLock(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f),
                            dimension = 3,
                            sensitivity = 50f,
                            dotsColor = MaterialTheme.colorScheme.primary,
                            dotsSize = 16f,
                            linesColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                            linesStroke = 7f,
                            animationDuration = 120,
                            callback = object : PatternLockCallback {
                                override fun onStart(dot: PatternDot) {
                                    if (!disableHaptics) vibrateLockFeedback(context, 10)
                                }

                                override fun onDotConnected(dot: PatternDot) {
                                    if (!disableHaptics) vibrateLockFeedback(context, 10)
                                }

                                override fun onResult(result: List<PatternDot>) {
                                    val pattern = result.joinToString("") { it.id.toString() }
                                    if (isConfirmationMode) confirmSecret = pattern else draftSecret = pattern
                                    handleSubmit()
                                }
                            },
                        )

                        if (isConfirmationMode) {
                            TextButton(
                                onClick = {
                                    isConfirmationMode = false
                                    draftSecret = ""
                                    confirmSecret = ""
                                    errorMessage = null
                                },
                            ) {
                                Text("Start Over")
                            }
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = { switchMode(LockType.PIN) }) {
                                    Text("Use PIN")
                                }
                                TextButton(onClick = { switchMode(LockType.PASSWORD) }) {
                                    Text("Use Password")
                                }
                            }
                        }
                    }
                }
            }

            LockType.PASSWORD -> {
                val focusRequester = remember { FocusRequester() }
                LaunchedEffect(Unit) { focusRequester.requestFocus() }
                val activePassword = if (isConfirmationMode) confirmSecret else draftSecret

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Top,
                ) {
                    Text(
                        text = if (isConfirmationMode) "Confirm your password" else "Create a new password",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(24.dp))

                    OutlinedTextField(
                        value = activePassword,
                        onValueChange = { input ->
                            val sanitized = SecurityUtils.sanitizePassword(input)
                            if (isConfirmationMode) confirmSecret = sanitized else draftSecret = sanitized
                            errorMessage = null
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
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                    contentDescription = if (passwordVisible) "Hide password" else "Show password",
                                )
                            }
                        },
                        isError = errorMessage != null,
                        supportingText = errorMessage?.let { msg -> { Text(msg) } },
                        singleLine = true,
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    Button(
                        onClick = { handleSubmit() },
                        modifier = Modifier.fillMaxWidth(),
                        shapes = ButtonDefaults.shapes(),
                    ) {
                        Text(if (isConfirmationMode) "Save Password" else "Next")
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (isConfirmationMode) {
                        TextButton(
                            onClick = {
                                isConfirmationMode = false
                                draftSecret = ""
                                confirmSecret = ""
                                errorMessage = null
                            },
                        ) {
                            Text("Start Over")
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { switchMode(LockType.PIN) }) {
                                Text("Use PIN")
                            }
                            TextButton(onClick = { switchMode(LockType.PATTERN) }) {
                                Text("Use Pattern")
                            }
                        }
                    }
                }
            }
        }
    }
}
