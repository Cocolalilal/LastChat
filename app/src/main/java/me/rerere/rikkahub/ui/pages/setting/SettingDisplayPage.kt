package me.rerere.rikkahub.ui.pages.setting

import android.os.Build
import java.text.DateFormat
import java.util.Date
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import me.rerere.rikkahub.ui.components.ui.HapticSwitch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import me.rerere.rikkahub.R
import me.rerere.rikkahub.service.BackgroundReplyAvailability
import me.rerere.rikkahub.service.ChatReplyForegroundService
import me.rerere.rikkahub.service.backgroundReplyAvailability
import me.rerere.rikkahub.data.datastore.LongTextPasteMode
import me.rerere.rikkahub.data.datastore.DisplaySetting
import me.rerere.rikkahub.data.datastore.TtsAutoplayMode
import me.rerere.rikkahub.data.ai.models.ModelCatalogSource
import me.rerere.rikkahub.data.ai.models.ModelCatalogStatus
import me.rerere.rikkahub.ui.components.nav.BackButton
import me.rerere.rikkahub.ui.components.nav.OneUITopAppBar
import me.rerere.rikkahub.ui.components.richtext.MarkdownBlock
import me.rerere.rikkahub.ui.components.ui.Select
import me.rerere.rikkahub.ui.components.ui.ToastType
import me.rerere.rikkahub.ui.components.ui.permission.PermissionManager
import me.rerere.rikkahub.ui.components.ui.permission.PermissionNotification
import me.rerere.rikkahub.ui.components.ui.permission.rememberPermissionState
import me.rerere.rikkahub.ui.context.LocalToaster
import me.rerere.rikkahub.ui.hooks.HapticPattern
import me.rerere.rikkahub.ui.hooks.rememberAppLifecycleState
import me.rerere.rikkahub.ui.hooks.rememberAmoledDarkMode
import me.rerere.rikkahub.ui.hooks.rememberColorMode
import me.rerere.rikkahub.ui.hooks.rememberPremiumHaptics
import me.rerere.rikkahub.ui.hooks.rememberSharedPreferenceBoolean
import me.rerere.rikkahub.ui.pages.setting.components.PresetThemeButtonGroup
import me.rerere.rikkahub.ui.pages.setting.components.SettingsGroup
import me.rerere.rikkahub.ui.pages.setting.components.SettingGroupItem
import me.rerere.rikkahub.ui.pages.setting.components.SettingGroupInputItem
import me.rerere.rikkahub.ui.theme.AppShapes
import me.rerere.rikkahub.ui.theme.ColorMode
import me.rerere.rikkahub.utils.plus
import org.koin.androidx.compose.koinViewModel

@Composable
fun SettingDisplayPage(vm: SettingVM = koinViewModel()) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val modelCatalogStatus by vm.modelCatalogStatus.collectAsStateWithLifecycle()
    var displaySetting by remember(settings.displaySetting) { mutableStateOf(settings.displaySetting) }
    var amoledDarkMode by rememberAmoledDarkMode()
    val context = LocalContext.current
    val toaster = LocalToaster.current
    val haptics = rememberPremiumHaptics(enabled = settings.displaySetting.enableUIHaptics)

    fun updateDisplaySetting(setting: DisplaySetting) {
        val before = displaySetting
        displaySetting = setting
        vm.updateSettings { current -> current.copy(
            displaySetting = me.rerere.rikkahub.data.datastore.mergeSettingsValue(before, setting, current.displaySetting),
        ) }
    }

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val lazyListState = rememberLazyListState()

    val permissionState = rememberPermissionState(
        permissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) setOf(
            PermissionNotification
        ) else emptySet(),
    )
    PermissionManager(permissionState = permissionState)
    val backgroundLifecycle by rememberAppLifecycleState()
    val permissionGranted = permissionState.allPermissionsGranted
    var replyNotificationsVisible by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(backgroundLifecycle, permissionGranted, displaySetting.keepRepliesRunningInBackground) {
        if (backgroundLifecycle.isAtLeast(Lifecycle.State.STARTED)) {
            replyNotificationsVisible = if (displaySetting.keepRepliesRunningInBackground)
                ChatReplyForegroundService.notificationsVisible(context) else false
        }
    }
    val replyAvailability = if (!displaySetting.keepRepliesRunningInBackground) {
        BackgroundReplyAvailability.DISABLED
    } else {
        replyNotificationsVisible?.let { backgroundReplyAvailability(true, it) }
    }

    Scaffold(
        topBar = {
            OneUITopAppBar(
                title = stringResource(R.string.setting_display_page_title),
                scrollBehavior = scrollBehavior,
                navigationIcon = {
                    BackButton()
                }
            )
        },
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
    ) { contentPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = lazyListState,
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            // Theme Settings
            item {
                val navController = me.rerere.rikkahub.ui.context.LocalNavController.current
                
                SettingsGroup(
                    title = stringResource(R.string.setting_page_theme_setting)
                ) {
                    var colorMode by rememberColorMode()
                    SettingGroupItem(
                        title = stringResource(R.string.setting_page_color_mode),
                        trailing = {
                            Select(
                                options = ColorMode.entries,
                                selectedOption = colorMode,
                                onOptionSelected = {
                                    colorMode = it
                                },
                                optionToString = {
                                    when (it) {
                                        ColorMode.SYSTEM -> stringResource(R.string.setting_page_color_mode_system)
                                        ColorMode.LIGHT -> stringResource(R.string.setting_page_color_mode_light)
                                        ColorMode.DARK -> stringResource(R.string.setting_page_color_mode_dark)
                                    }
                                },
                                modifier = Modifier.wrapContentWidth()
                            )
                        }
                    )

                    SettingGroupItem(
                        title = stringResource(R.string.setting_page_dynamic_color),
                        subtitle = stringResource(R.string.setting_page_dynamic_color_desc),
                        trailing = {
                            HapticSwitch(
                                checked = settings.dynamicColor,
                                onCheckedChange = {
                                    vm.updateSettings { settings -> settings.copy(dynamicColor = it) }
                                },
                            )
                        }
                    )
                    
                    // Theme picker buttons when dynamic color is off
                    if (!settings.dynamicColor) {
                        PresetThemeButtonGroup(
                            themeId = settings.themeId,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 0.dp, vertical = 8.dp),
                            onChangeTheme = {
                                vm.updateSettings { settings -> settings.copy(themeId = it) }
                            }
                        )
                    }
                    
                    SettingGroupItem(
                        title = stringResource(R.string.setting_fonts_title),
                        subtitle = stringResource(R.string.setting_fonts_app_font_desc),
                        onClick = { navController.navigate(me.rerere.rikkahub.Screen.SettingFonts) }
                    )
                    
                    SettingGroupItem(
                        title = stringResource(R.string.setting_ui_customization_title),
                        subtitle = stringResource(R.string.setting_display_ui_customization_desc),
                        onClick = { navController.navigate(me.rerere.rikkahub.Screen.SettingUICustomization) }
                    )
                }
            }



            // Basic Settings
            item {
                var createNewConversationOnStart by rememberSharedPreferenceBoolean(
                    "create_new_conversation_on_start",
                    true
                )
                SettingsGroup(
                    title = stringResource(R.string.setting_page_basic_settings)
                ) {
                    SettingGroupItem(
                        title = "Long pasted text",
                        subtitle = "Choose what happens when you paste 8,000 characters or 120 lines.",
                        trailing = {
                            Select(
                                options = LongTextPasteMode.entries,
                                selectedOption = displaySetting.longTextPasteMode,
                                onOptionSelected = {
                                    updateDisplaySetting(displaySetting.copy(longTextPasteMode = it))
                                },
                                optionToString = { it.label },
                            )
                        },
                    )
                    SettingGroupItem(
                        title = stringResource(R.string.setting_display_page_create_new_conversation_on_start_title),
                        subtitle = stringResource(R.string.setting_display_page_create_new_conversation_on_start_desc),
                        trailing = {
                            HapticSwitch(
                                checked = createNewConversationOnStart,
                                onCheckedChange = {
                                    createNewConversationOnStart = it
                                }
                            )
                        }
                    )
                    SettingGroupItem(
                        title = stringResource(R.string.background_reply_setting),
                        subtitle = stringResource(R.string.background_reply_setting_desc),
                        trailing = {
                            HapticSwitch(
                                checked = displaySetting.keepRepliesRunningInBackground,
                                onCheckedChange = {
                                    if (it && !permissionState.allPermissionsGranted) {
                                        permissionState.requestPermissions()
                                    }
                                    if (!it) runCatching {
                                        context.stopService(android.content.Intent(context,
                                            me.rerere.rikkahub.service.ChatReplyForegroundService::class.java))
                                    }
                                    updateDisplaySetting(displaySetting.copy(keepRepliesRunningInBackground = it))
                                }
                            )
                        }
                    )
                    replyAvailability?.let { status ->
                        SettingGroupItem(
                            title = stringResource(R.string.background_reply_status),
                            subtitle = stringResource(when (status) {
                                BackgroundReplyAvailability.DISABLED -> R.string.background_reply_status_disabled
                                BackgroundReplyAvailability.NOTIFICATIONS_BLOCKED -> R.string.background_reply_status_blocked
                                BackgroundReplyAvailability.READY -> R.string.background_reply_status_ready
                            }),
                            onClick = if (status == BackgroundReplyAvailability.NOTIFICATIONS_BLOCKED) {
                                {
                                    if (!ChatReplyForegroundService.openNotificationSettings(context)) {
                                        android.widget.Toast.makeText(context, R.string.background_reply_status_settings_unavailable,
                                            android.widget.Toast.LENGTH_LONG).show()
                                    }
                                }
                            } else null,
                            trailing = if (status == BackgroundReplyAvailability.NOTIFICATIONS_BLOCKED) {
                                {
                                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error)
                                }
                            } else null,
                        )
                    }
                    SettingGroupItem(
                        title = stringResource(R.string.setting_display_page_notification_message_generated),
                        subtitle = stringResource(R.string.setting_display_page_notification_message_generated_desc),
                        trailing = {
                            HapticSwitch(
                                checked = displaySetting.enableNotificationOnMessageGeneration,
                                onCheckedChange = {
                                    if (it && !permissionState.allPermissionsGranted) {
                                        permissionState.requestPermissions()
                                    }
                                    updateDisplaySetting(displaySetting.copy(enableNotificationOnMessageGeneration = it))
                                }
                            )
                        }
                    )
                    SettingGroupItem(
                        title = stringResource(R.string.setting_display_check_updates_title),
                        subtitle = stringResource(R.string.setting_display_check_updates_desc),
                        trailing = {
                            HapticSwitch(
                                checked = displaySetting.checkForUpdates,
                                onCheckedChange = {
                                    updateDisplaySetting(displaySetting.copy(checkForUpdates = it))
                                }
                            )
                        }
                    )
                    SettingGroupInputItem(
                        title = stringResource(R.string.setting_display_model_catalog_title),
                        subtitle = buildModelCatalogSubtitle(context, modelCatalogStatus),
                    ) {
                        FilledTonalButton(
                            onClick = {
                                haptics.perform(HapticPattern.Pop)
                                vm.refreshModelCatalog(
                                    onSuccess = {
                                        toaster.show(
                                            context.getString(R.string.setting_display_model_catalog_refresh_success),
                                            type = ToastType.Success,
                                        )
                                    },
                                    onError = { error ->
                                        toaster.show(
                                            context.getString(
                                                R.string.setting_display_model_catalog_refresh_error,
                                                error.message ?: context.getString(R.string.backup_page_unknown_error),
                                            ),
                                            type = ToastType.Error,
                                        )
                                    },
                                )
                            },
                            enabled = !modelCatalogStatus.isRefreshing,
                            modifier = Modifier.fillMaxWidth(),
                            shape = AppShapes.ButtonPill,
                        ) {
                            Text(
                                text = stringResource(R.string.setting_display_model_catalog_refresh_button),
                            )
                        }

                        if (modelCatalogStatus.isRefreshing) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                LinearWavyProgressIndicator(modifier = Modifier.fillMaxWidth())
                                Text(
                                    text = stringResource(R.string.setting_display_model_catalog_refreshing),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

//            item {
//                ListItem(
//                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
//                    headlineContent = {
//                        Text(stringResource(R.string.setting_display_page_developer_mode))
//                    },
//                    supportingContent = {
//                        Text(stringResource(R.string.setting_display_page_developer_mode_desc))
//                    },
//                    trailingContent = {
//                        HapticSwitch(
//                            checked = settings.developerMode,
//                            onCheckedChange = {
//                                vm.updateSettings { settings -> settings.copy(developerMode = it) }
//                            }
//                        )
//                    },
//                )
//            }

            // Advanced Settings (RP Optimizations)
            item {
                val navController = me.rerere.rikkahub.ui.context.LocalNavController.current
                SettingsGroup(
                    title = stringResource(R.string.setting_display_advanced)
                ) {
                    SettingGroupItem(
                        title = "TTS Autoplay",
                        subtitle = "Read assistant replies automatically",
                        trailing = {
                            HapticSwitch(
                                checked = settings.ttsAutoplayMode != TtsAutoplayMode.OFF,
                                onCheckedChange = { enabled ->
                                    vm.updateSettings { settings -> settings.copy(
                                            ttsAutoplayMode = if (enabled) {
                                                TtsAutoplayMode.WHILE_GENERATING
                                            } else {
                                                TtsAutoplayMode.OFF
                                            }
                                        ) }
                                }
                            )
                        }
                    )
                    SettingGroupItem(
                        title = stringResource(R.string.setting_rp_optimizations_title),
                        subtitle = stringResource(R.string.setting_display_rp_optimizations_desc),
                        onClick = { navController.navigate(me.rerere.rikkahub.Screen.SettingRpOptimizations) }
                    )
                }
            }
        }
    }
}

private fun buildModelCatalogSubtitle(
    context: android.content.Context,
    status: ModelCatalogStatus,
): String {
    val sourceLabel = when (status.source) {
        ModelCatalogSource.BUNDLED -> context.getString(R.string.setting_display_model_catalog_source_bundled)
        ModelCatalogSource.DOWNLOADED -> context.getString(R.string.setting_display_model_catalog_source_downloaded)
    }
    val lastRefreshLabel = status.lastSuccessfulRefreshAt?.let {
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(it))
    }
    return if (status.source == ModelCatalogSource.DOWNLOADED && lastRefreshLabel != null) {
        context.getString(
            R.string.setting_display_model_catalog_subtitle_downloaded,
            sourceLabel,
            status.entryCount,
            lastRefreshLabel,
        )
    } else {
        context.getString(
            R.string.setting_display_model_catalog_subtitle_bundled,
            sourceLabel,
            status.entryCount,
        )
    }
}
