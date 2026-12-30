package me.rerere.rikkahub.ui.pages.setting

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import me.rerere.rikkahub.ui.hooks.rememberSwipeNeighborState
import me.rerere.rikkahub.ui.theme.LocalDarkMode

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import me.rerere.rikkahub.ui.components.ui.HapticSwitch
import me.rerere.rikkahub.ui.components.ui.LastChatDestructiveConfirmDialog
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Surface
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.pullToRefresh
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.automirrored.rounded.Input
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.coroutines.launch
import me.rerere.ai.core.InputSchema
import me.rerere.rikkahub.R
import me.rerere.rikkahub.data.ai.mcp.McpCommonOptions
import me.rerere.rikkahub.data.ai.mcp.McpAuthMode
import me.rerere.rikkahub.data.ai.mcp.McpConnectionPreset
import me.rerere.rikkahub.data.ai.mcp.McpManager
import me.rerere.rikkahub.data.ai.mcp.McpOAuthManager
import me.rerere.rikkahub.data.ai.mcp.McpOAuthStatus
import me.rerere.rikkahub.data.ai.mcp.McpServerConfig
import me.rerere.rikkahub.data.ai.mcp.McpStatus
import me.rerere.rikkahub.data.ai.mcp.POPULAR_MCP_CONNECTIONS
import me.rerere.rikkahub.data.ai.mcp.endpointUrl
import me.rerere.rikkahub.BuildConfig
import me.rerere.rikkahub.data.ai.mcp.CanvaMcp
import me.rerere.rikkahub.data.ai.mcp.findMcpConnectionPreset
import me.rerere.rikkahub.ui.components.ai.McpServerFavicon
import me.rerere.rikkahub.ui.components.nav.BackButton
import me.rerere.rikkahub.ui.components.nav.OneUITopAppBar
import me.rerere.rikkahub.ui.components.ui.FormItem
import me.rerere.rikkahub.ui.components.ui.Tag
import me.rerere.rikkahub.ui.components.ui.TagType
import me.rerere.rikkahub.ui.components.ui.PhysicsSwipeToDelete
import me.rerere.rikkahub.ui.components.ui.ItemPosition
import me.rerere.rikkahub.ui.components.ui.AutoAIIconWithUrl
import me.rerere.rikkahub.ui.hooks.EditState
import me.rerere.rikkahub.ui.hooks.EditStateContent
import me.rerere.rikkahub.ui.hooks.useEditState
import me.rerere.rikkahub.ui.theme.AppShapes
import me.rerere.rikkahub.ui.hooks.HapticPattern
import me.rerere.rikkahub.ui.hooks.rememberPremiumHaptics
import me.rerere.rikkahub.utils.JsonInstant
import me.rerere.rikkahub.utils.openUrl
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject

@Composable
fun SettingMcpPage(vm: SettingVM = koinViewModel()) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val mcpConfigs = settings.mcpServers
    var setupRequiredPreset by remember { mutableStateOf<McpConnectionPreset?>(null) }
    val oauthManager = koinInject<McpOAuthManager>()

    fun saveServerConfig(
        newConfig: McpServerConfig,
        isNew: Boolean,
        startOAuthAfterSave: Boolean = false,
    ) {
        val previous = if (isNew) null else settings.mcpServers.firstOrNull { it.id == newConfig.id }
        val urlChanged = previous != null && previous.endpointUrl.trim() != newConfig.endpointUrl.trim()
        val leftOAuth = previous?.commonOptions?.authMode == McpAuthMode.OAUTH &&
            newConfig.commonOptions.authMode != McpAuthMode.OAUTH
        val shouldClearOAuth = leftOAuth || (urlChanged && newConfig.commonOptions.authMode == McpAuthMode.OAUTH)
        if (shouldClearOAuth) {
            oauthManager.disconnect(newConfig.id)
        }
        val hasCreds = !shouldClearOAuth && oauthManager.hasCredentials(newConfig.id)
        val normalized = normalizeMcpConfig(newConfig, hasOAuthCredentials = hasCreds)
        val shouldStartOAuth = startOAuthAfterSave &&
            normalized.commonOptions.authMode == McpAuthMode.OAUTH &&
            normalized.endpointUrl.isNotBlank()
        vm.updateSettings(
            afterPersist = if (shouldStartOAuth) {
                {
                    if (CanvaMcp.needsSetup(normalized, BuildConfig.CANVA_MCP_CLIENT_METADATA_URL)) {
                        setupRequiredPreset = findMcpConnectionPreset("canva")
                    } else oauthManager.startAuthorization(normalized)
                }
            } else {
                null
            },
        ) { latest ->
            val updatedList = if (isNew || latest.mcpServers.none { it.id == normalized.id }) {
                latest.mcpServers + normalized
            } else {
                latest.mcpServers.map { if (it.id == normalized.id) normalized else it }
            }
            latest.copy(mcpServers = updatedList)
        }
    }

    fun signOutServer(config: McpServerConfig) {
        oauthManager.disconnect(config.id)
        vm.updateSettings { latest ->
            latest.copy(
                mcpServers = latest.mcpServers.map { existing ->
                    if (existing.id == config.id) {
                        existing.clone(commonOptions = existing.commonOptions.copy(enable = false))
                    } else {
                        existing
                    }
                }
            )
        }
    }

    val creationState = useEditState<McpServerConfig> {
        saveServerConfig(it, isNew = true)
    }
    val editState = useEditState<McpServerConfig> { newConfig ->
        saveServerConfig(newConfig, isNew = false)
    }

    // Delete confirmation state - at function level so accessible by dialog
    var showDeleteDialog by remember { mutableStateOf(false) }
    var mcpToDelete by remember { mutableStateOf<McpServerConfig?>(null) }
    var showImportDialog by remember { mutableStateOf(false) }
    var showConnectionsSheet by remember { mutableStateOf(false) }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val lazyListState = rememberLazyListState()
    val haptics = rememberPremiumHaptics(enabled = settings.displaySetting.enableUIHaptics)

    fun addConnection(preset: McpConnectionPreset) {
        val existing = mcpConfigs.firstOrNull { it.commonOptions.presetId == preset.id }
        if (existing != null) {
            if (CanvaMcp.needsSetup(existing, BuildConfig.CANVA_MCP_CLIENT_METADATA_URL)) setupRequiredPreset = preset
            else if (preset.authMode == McpAuthMode.OAUTH) oauthManager.startAuthorization(existing)
            showConnectionsSheet = false
            return
        }
        if (preset.authMode == McpAuthMode.EXTERNAL_OAUTH_SETUP) {
            showConnectionsSheet = false
            setupRequiredPreset = preset
            return
        }
        val config = preset.createConfig()
        vm.updateSettings(
            settings.copy(mcpServers = listOf(config) + mcpConfigs),
            base = settings,
            afterPersist = if (CanvaMcp.needsSetup(config, BuildConfig.CANVA_MCP_CLIENT_METADATA_URL)) {
                { setupRequiredPreset = preset }
            } else if (preset.authMode == McpAuthMode.OAUTH) {
                { oauthManager.startAuthorization(config) }
            } else {
                null
            },
        )
        showConnectionsSheet = false
    }
    
    Scaffold(
        topBar = {
            OneUITopAppBar(
                title = stringResource(R.string.setting_mcp_page_title),
                scrollBehavior = scrollBehavior,
                navigationIcon = {
                    BackButton()
                }
            )
        },
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
            ) {
                Column(
                    modifier = Modifier.align(Alignment.BottomEnd),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    FloatingActionButton(
                        onClick = {
                            haptics.perform(HapticPattern.Pop)
                            showImportDialog = true
                        },
                        shape = AppShapes.CardLarge,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Input, "Import MCP configuration")
                    }
                    FloatingActionButton(
                        onClick = {
                            haptics.perform(HapticPattern.Pop)
                            showConnectionsSheet = true
                        },
                        shape = AppShapes.CardLarge,
                    ) {
                        Icon(Icons.Rounded.Add, "Add connection")
                    }
                }
            }
        },
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
    ) { innerPadding ->
        val mcpManager = koinInject<McpManager>()
        val status by mcpManager.syncingStatus.collectAsStateWithLifecycle()
        val scope = rememberCoroutineScope()
        val state = rememberPullToRefreshState()
        val loading = status.values.any { it == McpStatus.Connecting }
        val canRefresh = lazyListState.firstVisibleItemIndex == 0 &&
            lazyListState.firstVisibleItemScrollOffset == 0 &&
            scrollBehavior.state.collapsedFraction == 0f
        Box(
            modifier = Modifier
                .padding(top = innerPadding.calculateTopPadding())
                .consumeWindowInsets(innerPadding)
                .pullToRefresh(
                    state = state,
                    isRefreshing = loading,
                    enabled = canRefresh,
                    onRefresh = {
                        scope.launch {
                            mcpManager.syncAll()
                        }
                    }
                )
        ) {
            val swipeNeighbors = rememberSwipeNeighborState()
            
            
            Box(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize(),
                    state = lazyListState,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp)
                ) {
                    if (mcpConfigs.isEmpty()) {
                        item(key = "empty") {
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = if (LocalDarkMode.current) {
                                        MaterialTheme.colorScheme.surfaceContainerLow
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHighest
                                    }
                                ),
                                shape = AppShapes.CardLarge
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(32.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Extension,
                                            contentDescription = null,
                                            modifier = Modifier.size(48.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                        )
                                        Text(
                                            text = stringResource(R.string.setting_mcp_page_no_mcp_servers_found),
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(
                                            text = stringResource(R.string.setting_mcp_page_add_one_to_get_started),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                    itemsIndexed(mcpConfigs, key = { _, it -> it.id }) { index, mcpConfig ->
                        val position = when {
                            mcpConfigs.size == 1 -> ItemPosition.ONLY
                            index == 0 -> ItemPosition.FIRST
                            index == mcpConfigs.lastIndex -> ItemPosition.LAST
                            else -> ItemPosition.MIDDLE
                        }
                        
                        // Calculate neighbor offset based on distance from dragging item
                        val neighborOffset = swipeNeighbors.offsetFor(index, mcpConfigs) { it.id }
                        
                        McpServerItem(
                            item = mcpConfig,
                            onSetupGuide = { setupRequiredPreset = findMcpConnectionPreset("canva") },
                            onRepairLegacy = {
                                // User explicitly opted to drop old device credentials before switching origin.
                                saveServerConfig(CanvaMcp.repaired(mcpConfig), isNew = false)
                            },
                            position = position,
                            neighborOffset = neighborOffset,
                            onDragProgress = { offset, unlocked -> swipeNeighbors.update(mcpConfig.id, offset, unlocked) },
                            onDragEnd = { swipeNeighbors.end(mcpConfig.id) },
                            onEdit = {
                                editState.open(mcpConfig)
                            },
                            onDelete = {
                                mcpToDelete = mcpConfig
                                showDeleteDialog = true
                            },
                            modifier = Modifier.animateItem()
                        )
                    }
                }
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(120.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, MaterialTheme.colorScheme.background)
                            )
                        )
                )
            }

            PullToRefreshDefaults.Indicator(
                state = state,
                isRefreshing = loading,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }
    }
    
    // Delete confirmation dialog
    if (showDeleteDialog && mcpToDelete != null) {
        LastChatDestructiveConfirmDialog(
            title = stringResource(R.string.setting_mcp_delete_title),
            consequence = stringResource(R.string.setting_mcp_delete_server),
            onDismiss = {
                showDeleteDialog = false
                mcpToDelete = null
            },
            onConfirm = {
                mcpToDelete?.let { mcp ->
                    vm.updateSettings { latest ->
                        latest.copy(
                            mcpServers = latest.mcpServers.filter { it.id != mcp.id }
                        )
                    }
                }
                showDeleteDialog = false
                mcpToDelete = null
            },
        )
    }
    McpServerConfigModal(
        state = creationState,
        isCreating = true,
        originalUrl = null,
        onSaveAndSignIn = { config ->
            saveServerConfig(config, isNew = true, startOAuthAfterSave = true)
            creationState.dismiss()
        },
        onSignOut = null,
    )
    McpServerConfigModal(
        state = editState,
        isCreating = false,
        originalUrl = editState.currentState?.id?.let { id ->
            mcpConfigs.firstOrNull { it.id == id }?.endpointUrl
        },
        onSaveAndSignIn = { config ->
            saveServerConfig(config, isNew = false, startOAuthAfterSave = true)
            editState.dismiss()
        },
        onSignOut = { config ->
            signOutServer(config)
            editState.currentState = config.clone(
                commonOptions = config.commonOptions.copy(enable = false)
            )
        },
    )
    if (showConnectionsSheet) {
        McpConnectionsSheet(
            installedPresetIds = mcpConfigs.mapNotNull { it.commonOptions.presetId }.toSet(),
            onDismiss = { showConnectionsSheet = false },
            onAddCustom = {
                showConnectionsSheet = false
                creationState.open(
                    McpServerConfig.StreamableHTTPServer(
                        commonOptions = McpCommonOptions(name = "", authMode = McpAuthMode.CUSTOM_HEADERS)
                    )
                )
            },
            onSelect = ::addConnection,
        )
    }
    if (showImportDialog) {
        McpImportModal(
            onDismiss = { showImportDialog = false },
            onImport = { importedConfigs ->
                vm.updateSettings { latest ->
                    val existingNames = latest.mcpServers.map { it.commonOptions.name.trim().lowercase() }.toSet()
                    val newConfigs = importedConfigs.filter { it.commonOptions.name.trim().lowercase() !in existingNames }
                    if (newConfigs.isEmpty()) latest else latest.copy(mcpServers = latest.mcpServers + newConfigs)
                }
                showImportDialog = false
            }
        )
    }

    setupRequiredPreset?.let { preset ->
        val context = LocalContext.current
        AlertDialog(
            onDismissRequest = { setupRequiredPreset = null },
            icon = { Icon(Icons.Rounded.Info, null) },
            title = { Text("${preset.name} needs app setup") },
            text = {
                Text(
                    preset.setupNote ?: "This service requires an OAuth application to be registered for LastChat."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        preset.documentationUrl?.let(context::openUrl)
                        setupRequiredPreset = null
                    },
                ) { Text("Open setup guide") }
            },
            dismissButton = {
                TextButton(onClick = { setupRequiredPreset = null }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

@Composable
private fun McpConnectionsSheet(
    installedPresetIds: Set<String>,
    onDismiss: () -> Unit,
    onAddCustom: () -> Unit,
    onSelect: (McpConnectionPreset) -> Unit,
) {
    var searchQuery by remember { mutableStateOf("") }
    val haptics = rememberPremiumHaptics()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val isDarkMode = LocalDarkMode.current
    val titleColor = if (isDarkMode) Color.White else MaterialTheme.colorScheme.onSurface
    val iconColor = if (isDarkMode) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
    val itemTextColor = if (isDarkMode) Color.White else MaterialTheme.colorScheme.onSurface
    val customServerContentColor = if (isDarkMode) Color.White else MaterialTheme.colorScheme.onPrimaryContainer

    val filtered = remember(searchQuery) {
        if (searchQuery.isBlank()) POPULAR_MCP_CONNECTIONS else POPULAR_MCP_CONNECTIONS.filter {
            it.name.contains(searchQuery, ignoreCase = true) ||
                it.description.contains(searchQuery, ignoreCase = true) ||
                it.badge.contains(searchQuery, ignoreCase = true)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        sheetGesturesEnabled = false,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        dragHandle = {
            IconButton(
                onClick = {
                    scope.launch {
                        sheetState.hide()
                        onDismiss()
                    }
                }
            ) { Icon(Icons.Rounded.KeyboardArrowDown, null, tint = iconColor) }
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.85f)
                .padding(horizontal = 16.dp),
        ) {
            Text(
                "Add a connection",
                style = MaterialTheme.typography.headlineSmall,
                color = titleColor,
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                textAlign = TextAlign.Center,
            )
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth(),
                shape = AppShapes.SearchField,
                singleLine = true,
                leadingIcon = { Icon(Icons.Rounded.Search, null, tint = iconColor) },
                trailingIcon = if (searchQuery.isNotEmpty()) {
                    { IconButton(onClick = { searchQuery = "" }) { Icon(Icons.Rounded.Close, "Clear", tint = iconColor) } }
                } else null,
                placeholder = { Text("Search connections", color = if (isDarkMode) Color.White.copy(alpha = 0.7f) else MaterialTheme.colorScheme.onSurfaceVariant) },
                colors = if (isDarkMode) {
                    OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedLeadingIconColor = Color.White,
                        unfocusedLeadingIconColor = Color.White,
                        focusedTrailingIconColor = Color.White,
                        unfocusedTrailingIconColor = Color.White,
                        focusedPlaceholderColor = Color.White.copy(alpha = 0.7f),
                        unfocusedPlaceholderColor = Color.White.copy(alpha = 0.5f),
                    )
                } else {
                    OutlinedTextFieldDefaults.colors()
                },
            )
            Spacer(Modifier.height(16.dp))
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                item {
                    Surface(
                        onClick = {
                            haptics.perform(HapticPattern.Pop)
                            onAddCustom()
                        },
                        shape = AppShapes.CardMedium,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = customServerContentColor,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.Add, null, modifier = Modifier.size(40.dp), tint = customServerContentColor)
                            Text(
                                "Custom MCP server",
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.titleMedium,
                                color = customServerContentColor,
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }

                itemsIndexed(filtered, key = { _, preset -> preset.id }) { index, preset ->
                    val installed = preset.id in installedPresetIds
                    val shape = when {
                        filtered.size == 1 -> AppShapes.CardMedium
                        index == 0 -> AppShapes.ListItemFirst
                        index == filtered.lastIndex -> AppShapes.ListItemLast
                        else -> AppShapes.ListItemMiddle
                    }
                    Surface(
                        onClick = {
                            haptics.perform(HapticPattern.Pop)
                            onSelect(preset)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = shape,
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = itemTextColor,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AutoAIIconWithUrl(
                                name = preset.name,
                                customIconUri = preset.iconUri,
                                modifier = Modifier.size(40.dp),
                                contentColor = itemTextColor,
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    preset.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = itemTextColor,
                                )
                                Text(
                                    preset.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (preset.authMode != McpAuthMode.NONE) {
                                        Tag(type = if (preset.authMode == McpAuthMode.OAUTH) TagType.SUCCESS else TagType.DEFAULT) {
                                            Text(preset.badge)
                                        }
                                    }
                                    if (installed) Tag(type = TagType.INFO) { Text("Added") }
                                }
                            }
                            Icon(
                                if (installed) Icons.AutoMirrored.Rounded.Login else Icons.Rounded.Add,
                                contentDescription = null,
                                tint = iconColor,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun McpServerItem(
    item: McpServerConfig,
    onSetupGuide: () -> Unit,
    onRepairLegacy: () -> Unit,
    position: ItemPosition,
    neighborOffset: Float = 0f,
    onDragProgress: ((Float, Boolean) -> Unit)? = null,
    onDragEnd: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    onDelete: () -> Unit,
    onEdit: (McpServerConfig) -> Unit,
) {
    val mcpManager = koinInject<McpManager>()
    val oauthManager = koinInject<McpOAuthManager>()
    val status by mcpManager.getStatus(item).collectAsStateWithLifecycle(McpStatus.Idle)
    val oauthStatuses by oauthManager.statuses.collectAsStateWithLifecycle()
    val oauthStatus = oauthStatuses[item.id] ?: McpOAuthStatus.Idle
    val preset = remember(item) {
        findMcpConnectionPreset(item)
    }
    val hasOAuthCredentials = remember(oauthStatuses, item.id) {
        oauthManager.hasCredentials(item.id)
    }
    val haptics = rememberPremiumHaptics()
    val retryScope = rememberCoroutineScope()
    val networkIssue = (status as? McpStatus.Error)?.networkUnreachable == true
    val setupNeeded = !hasOAuthCredentials && CanvaMcp.needsSetup(item, BuildConfig.CANVA_MCP_CLIENT_METADATA_URL)
    var confirmRepair by remember(item.id) { mutableStateOf(false) }
    if (confirmRepair) {
        AlertDialog(onDismissRequest = { confirmRepair = false },
            title = { Text("Use the current Canva server?") },
            text = { Text("Your LastChat plugin entry will stay. Any sign-in saved on this device for the old server will be removed, not sent to the new server. This does not change your Canva account.") },
            confirmButton = { TextButton(onClick = { confirmRepair = false; onRepairLegacy() }) { Text("Update connection") } },
            dismissButton = { TextButton(onClick = { confirmRepair = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }

    PhysicsSwipeToDelete(
        onDelete = onDelete,
        position = position,
        neighborOffset = neighborOffset,
        onDragProgress = onDragProgress,
        onDragEnd = onDragEnd,
        modifier = modifier
    ) { animatedShape ->
        // Define the normal card color (used for both enabled background and disabled border)
        val normalCardColor = MaterialTheme.colorScheme.surfaceContainerLow
        
        val disabledBackground = MaterialTheme.colorScheme.surfaceContainerHighest
        
        // Grayscale modifier for disabled items
        val saturationMatrix = remember { 
            android.graphics.ColorMatrix().apply { setSaturation(0f) } 
        }
        val colorFilter = remember(saturationMatrix) {
            android.graphics.ColorMatrixColorFilter(saturationMatrix)
        }
        val grayscalePaint = remember { 
            android.graphics.Paint().apply {
                this.colorFilter = colorFilter
            }
        }
        
        val grayscaleModifier = if (!item.commonOptions.enable) {
            Modifier
                .graphicsLayer { alpha = 0.99f }
                .drawWithContent {
                    drawIntoCanvas { canvas ->
                        canvas.nativeCanvas.saveLayer(null, grayscalePaint)
                        drawContent()
                        canvas.nativeCanvas.restore()
                    }
                }
        } else {
            Modifier
        }
        
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(animatedShape)
                .then(
                    if (!item.commonOptions.enable) {
                        Modifier
                            .background(disabledBackground, animatedShape)
                            .border(3.dp, normalCardColor, animatedShape)
                    } else {
                        Modifier.background(normalCardColor)
                    }
                )
                .clickable {
                    haptics.perform(HapticPattern.Pop)
                    onEdit(item)
                }
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(modifier = grayscaleModifier) {
                if (preset != null) {
                    AutoAIIconWithUrl(
                        name = preset.name,
                        customIconUri = preset.iconUri,
                        modifier = Modifier.size(40.dp),
                    )
                } else {
                    McpServerFavicon(
                        url = item.endpointUrl,
                        modifier = Modifier.size(40.dp),
                        fallback = {
                            when (status) {
                                McpStatus.Idle -> Icon(Icons.Rounded.Extension, null)
                                McpStatus.Connecting -> CircularProgressIndicator(modifier = Modifier.size(24.dp))
                                McpStatus.Connected -> Icon(Icons.Rounded.Extension, null)
                                is McpStatus.Error -> Icon(Icons.Rounded.ErrorOutline, null)
                            }
                        }
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = item.commonOptions.name,
                    style = MaterialTheme.typography.titleMedium,
                )

                val needsSignIn = item.commonOptions.authMode == McpAuthMode.OAUTH && !hasOAuthCredentials
                val signInError = oauthStatus as? McpOAuthStatus.Error
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    when {
                        setupNeeded -> Tag(type = TagType.INFO) { Text("App setup required") }
                        signInError != null -> Tag(type = TagType.ERROR) {
                            Text(if (signInError.networkUnreachable) "Network unavailable" else "Sign-in issue")
                        }
                        networkIssue -> Tag(type = TagType.ERROR) { Text("Network unavailable") }
                        status is McpStatus.Error -> Tag(type = TagType.ERROR) { Text("Connection error") }
                        oauthStatus == McpOAuthStatus.WaitingForUser -> Tag(type = TagType.INFO) { Text("Waiting for sign-in") }
                        needsSignIn -> Tag(type = TagType.DEFAULT) { Text("Sign-in required") }
                        !item.commonOptions.enable -> Tag(type = TagType.DEFAULT) { Text(stringResource(R.string.setting_provider_page_disabled)) }
                    }
                    Tag(type = TagType.SUCCESS) {
                        when (item) {
                            is McpServerConfig.SseTransportServer -> Text(stringResource(R.string.setting_mcp_transport_sse))
                            is McpServerConfig.StreamableHTTPServer -> Text("HTTP")
                        }
                    }
                }
                val currentOAuthStatus = oauthStatus
                val currentStatus = status
                val errorMessage = when {
                    setupNeeded -> CanvaMcp.SETUP_NOTE
                    currentOAuthStatus is McpOAuthStatus.Error -> currentOAuthStatus.message
                    currentStatus is McpStatus.Error -> currentStatus.message
                    else -> null
                }
                if (errorMessage != null) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (setupNeeded) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (CanvaMcp.isLegacyPreset(item)) {
                TextButton(onClick = { confirmRepair = true }) { Text("Update server") }
            } else if (setupNeeded) {
                TextButton(onClick = onSetupGuide) { Text("Setup guide") }
            } else if (networkIssue && item.commonOptions.enable) {
                TextButton(onClick = { retryScope.launch { mcpManager.retryConnection(item) } }) { Text("Retry") }
            } else if (item.commonOptions.authMode == McpAuthMode.OAUTH && !hasOAuthCredentials) {
                FilledTonalIconButton(
                    onClick = {
                        haptics.perform(HapticPattern.Pop)
                        oauthManager.startAuthorization(item)
                    }
                ) {
                    if (oauthStatus is McpOAuthStatus.Discovering || oauthStatus is McpOAuthStatus.ExchangingCode) {
                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.AutoMirrored.Rounded.Login,
                            if (oauthStatus is McpOAuthStatus.Error) "Retry connection" else "Sign in")
                    }
                }
            } else {
                IconButton(onClick = { onEdit(item) }) {
                    Icon(Icons.Rounded.Settings, null)
                }
            }
        }
    }
}


@Composable
private fun McpServerConfigModal(
    state: EditState<McpServerConfig>,
    isCreating: Boolean,
    originalUrl: String?,
    onSaveAndSignIn: (McpServerConfig) -> Unit,
    onSignOut: ((McpServerConfig) -> Unit)?,
) {
    state.EditStateContent { config, updateValue ->
        val pagerState = rememberPagerState { 2 }
        val scope = rememberCoroutineScope()
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val oauthManager = koinInject<McpOAuthManager>()
        val oauthStatuses by oauthManager.statuses.collectAsStateWithLifecycle()
        val oauthStatus = oauthStatuses[config.id] ?: McpOAuthStatus.Idle
        val hasOAuthCredentials = remember(oauthStatuses, config.id, isCreating) {
            !isCreating && oauthManager.hasCredentials(config.id)
        }
        val urlChanged = !isCreating && originalUrl != null &&
            originalUrl.trim() != config.endpointUrl.trim()
        val isSignedIn = hasOAuthCredentials && !urlChanged
        val canSave = config.commonOptions.name.isNotBlank()
        val canStartOAuth = canSave && config.endpointUrl.isNotBlank()
        val haptics = rememberPremiumHaptics()

        ModalBottomSheet(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            onDismissRequest = {
                state.dismiss()
            },
            sheetState = sheetState,
            sheetGesturesEnabled = false,
            dragHandle = {
                IconButton(
                    onClick = {
                        scope.launch {
                            sheetState.hide()
                            state.dismiss()
                        }
                    }
                ) {
                    Icon(Icons.Rounded.KeyboardArrowDown, null)
                }
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.8f)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SecondaryTabRow(
                    selectedTabIndex = pagerState.currentPage,
                    containerColor = Color.Transparent
                ) {
                    Tab(
                        selected = pagerState.currentPage == 0,
                        onClick = {
                            scope.launch {
                                pagerState.animateScrollToPage(0)
                            }
                        },
                        text = {
                            Text(stringResource(R.string.setting_mcp_page_basic_settings))
                        }
                    )
                    Tab(
                        selected = pagerState.currentPage == 1,
                        onClick = {
                            scope.launch {
                                pagerState.animateScrollToPage(1)
                            }
                        },
                        text = {
                            Text(stringResource(R.string.setting_mcp_page_tools))
                        }
                    )
                }
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) { page ->
                    when (page) {
                        0 -> {
                            McpCommonOptionsConfigure(
                                config = config,
                                update = updateValue,
                                isSignedIn = isSignedIn,
                                oauthStatus = oauthStatus,
                                canStartOAuth = canStartOAuth,
                                onSaveAndSignIn = {
                                    haptics.perform(HapticPattern.Pop)
                                    onSaveAndSignIn(config)
                                },
                                onSignOut = onSignOut?.let { handler ->
                                    {
                                        haptics.perform(HapticPattern.Pop)
                                        handler(config)
                                    }
                                },
                            )
                        }

                        1 -> {
                            McpToolsConfigure(
                                config = config,
                                update = updateValue,
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        enabled = canSave,
                        onClick = {
                            haptics.perform(HapticPattern.Pop)
                            state.confirm()
                        }
                    ) {
                        Text(stringResource(R.string.setting_mcp_page_save))
                    }
                    if (config.commonOptions.authMode == McpAuthMode.OAUTH && !isSignedIn) {
                        Button(
                            enabled = canStartOAuth,
                            onClick = {
                                haptics.perform(HapticPattern.Pop)
                                onSaveAndSignIn(config)
                            }
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (CanvaMcp.needsSetup(config, BuildConfig.CANVA_MCP_CLIENT_METADATA_URL))
                                "Canva setup guide" else stringResource(R.string.setting_mcp_page_oauth_sign_in))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun McpCommonOptionsConfigure(
    config: McpServerConfig,
    update: (McpServerConfig) -> Unit,
    isSignedIn: Boolean,
    oauthStatus: McpOAuthStatus,
    canStartOAuth: Boolean,
    onSaveAndSignIn: () -> Unit,
    onSignOut: (() -> Unit)?,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
            .imePadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 启用/禁用开关
        FormItem(
            label = {
                Text(stringResource(R.string.setting_mcp_page_enable))
            },
            description = {
                Text(stringResource(R.string.setting_mcp_page_enable_desc))
            }
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.setting_mcp_page_enable))
                Spacer(Modifier.weight(1f))
                HapticSwitch(
                    checked = config.commonOptions.enable,
                    onCheckedChange = { enabled ->
                        update(
                            when (config) {
                                is McpServerConfig.SseTransportServer -> config.copy(
                                    commonOptions = config.commonOptions.copy(enable = enabled)
                                )

                                is McpServerConfig.StreamableHTTPServer -> config.copy(
                                    commonOptions = config.commonOptions.copy(enable = enabled)
                                )
                            }
                        )
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // 名称输入框
        FormItem(
            label = {
                Text(stringResource(R.string.setting_mcp_page_name))
            },
            description = {
                Text(stringResource(R.string.setting_mcp_page_name_desc))
            }
        ) {
            OutlinedTextField(
                value = config.commonOptions.name,
                onValueChange = { name ->
                    update(
                        when (config) {
                            is McpServerConfig.SseTransportServer -> config.copy(
                                commonOptions = config.commonOptions.copy(name = name)
                            )

                            is McpServerConfig.StreamableHTTPServer -> config.copy(
                                commonOptions = config.commonOptions.copy(name = name)
                            )
                        }
                    )
                },
                label = { Text(stringResource(R.string.setting_mcp_page_name)) },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(stringResource(R.string.setting_mcp_page_name_placeholder)) },
                shape = me.rerere.rikkahub.ui.theme.AppShapes.InputField,
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // 传输类型选择
        FormItem(
            label = {
                Text(stringResource(R.string.setting_mcp_page_transport_type))
            },
            description = {
                Text(stringResource(R.string.setting_mcp_page_transport_type_desc))
            }
        ) {
            val transportTypes = listOf(
                stringResource(R.string.setting_mcp_transport_sse),
                stringResource(R.string.setting_mcp_transport_streamable_http)
            )
            val currentTypeIndex = when (config) {
                is McpServerConfig.SseTransportServer -> 0
                is McpServerConfig.StreamableHTTPServer -> 1
            }

            SingleChoiceSegmentedButtonRow(
                modifier = Modifier.fillMaxWidth()
            ) {
                transportTypes.forEachIndexed { index, type ->
                    SegmentedButton(
                        shape = SegmentedButtonDefaults.itemShape(index, transportTypes.size),
                        onClick = {
                            if (index != currentTypeIndex) {
                                val newConfig = when (index) {
                                    0 -> McpServerConfig.SseTransportServer(
                                        id = config.id,
                                        commonOptions = config.commonOptions,
                                        url = when (config) {
                                            is McpServerConfig.SseTransportServer -> config.url
                                            is McpServerConfig.StreamableHTTPServer -> config.url
                                        }
                                    )

                                    1 -> McpServerConfig.StreamableHTTPServer(
                                        id = config.id,
                                        commonOptions = config.commonOptions,
                                        url = when (config) {
                                            is McpServerConfig.SseTransportServer -> config.url
                                            is McpServerConfig.StreamableHTTPServer -> config.url
                                        }
                                    )

                                    else -> config
                                }
                                update(newConfig)
                            }
                        },
                        selected = index == currentTypeIndex
                    ) {
                        Text(type)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // 服务器地址配置
        FormItem(
            label = {
                Text(stringResource(R.string.setting_mcp_page_server_url))
            },
            description = {
                Text(
                    when (config) {
                        is McpServerConfig.SseTransportServer -> stringResource(R.string.setting_mcp_page_sse_url_desc)
                        is McpServerConfig.StreamableHTTPServer -> stringResource(R.string.setting_mcp_page_streamable_http_url_desc)
                    }
                )
            }
        ) {
            OutlinedTextField(
                value = when (config) {
                    is McpServerConfig.SseTransportServer -> config.url
                    is McpServerConfig.StreamableHTTPServer -> config.url
                },
                onValueChange = { url ->
                    update(
                        when (config) {
                            is McpServerConfig.SseTransportServer -> config.copy(url = url)
                            is McpServerConfig.StreamableHTTPServer -> config.copy(url = url)
                        }
                    )
                },
                label = { Text(stringResource(R.string.setting_mcp_page_url_label)) },
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text(
                        when (config) {
                            is McpServerConfig.SseTransportServer -> stringResource(R.string.setting_mcp_page_sse_url_placeholder)
                            is McpServerConfig.StreamableHTTPServer -> stringResource(R.string.setting_mcp_page_streamable_http_url_placeholder)
                        }
                    )
                },
                shape = me.rerere.rikkahub.ui.theme.AppShapes.InputField,
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Authentication mode
        FormItem(
            label = {
                Text(stringResource(R.string.setting_mcp_page_auth_mode))
            },
            description = {
                Text(stringResource(R.string.setting_mcp_page_auth_mode_desc))
            }
        ) {
            val authModes = listOf(
                McpAuthMode.NONE to stringResource(R.string.setting_mcp_page_auth_none),
                McpAuthMode.OAUTH to stringResource(R.string.setting_mcp_page_auth_oauth),
                McpAuthMode.CUSTOM_HEADERS to stringResource(R.string.setting_mcp_page_auth_headers),
            )
            val selectedAuthMode = when (config.commonOptions.authMode) {
                McpAuthMode.NONE -> McpAuthMode.NONE
                McpAuthMode.OAUTH, McpAuthMode.EXTERNAL_OAUTH_SETUP -> McpAuthMode.OAUTH
                McpAuthMode.CUSTOM_HEADERS -> McpAuthMode.CUSTOM_HEADERS
            }
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    authModes.forEachIndexed { index, (mode, label) ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(index, authModes.size),
                            selected = selectedAuthMode == mode,
                            onClick = {
                                if (config.commonOptions.authMode != mode) {
                                    update(
                                        config.clone(
                                            commonOptions = config.commonOptions.copy(authMode = mode)
                                        )
                                    )
                                }
                            },
                        ) {
                            Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                if (selectedAuthMode == McpAuthMode.OAUTH) {
                    Surface(
                        shape = AppShapes.CardSmall,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Tag(type = if (isSignedIn) TagType.SUCCESS else TagType.DEFAULT) {
                                    Text(
                                        stringResource(
                                            if (isSignedIn) {
                                                R.string.setting_mcp_page_oauth_signed_in
                                            } else {
                                                R.string.setting_mcp_page_oauth_not_signed_in
                                            }
                                        )
                                    )
                                }
                                if (oauthStatus == McpOAuthStatus.WaitingForUser) {
                                    Tag(type = TagType.INFO) { Text("Waiting for sign-in") }
                                }
                            }
                            Text(
                                text = stringResource(R.string.setting_mcp_page_oauth_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (oauthStatus is McpOAuthStatus.Error) {
                                Text(
                                    text = oauthStatus.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                            if (isSignedIn) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    if (onSignOut != null) {
                                        OutlinedButton(
                                            onClick = onSignOut,
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Icon(
                                                Icons.AutoMirrored.Rounded.Logout,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(stringResource(R.string.setting_mcp_page_oauth_sign_out))
                                        }
                                    }
                                    Button(
                                        enabled = canStartOAuth,
                                        onClick = onSaveAndSignIn,
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Rounded.Login,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (CanvaMcp.needsSetup(config, BuildConfig.CANVA_MCP_CLIENT_METADATA_URL))
                                            "Canva setup guide" else stringResource(R.string.setting_mcp_page_oauth_reconnect))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (config.commonOptions.authMode == McpAuthMode.CUSTOM_HEADERS || config.commonOptions.headers.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))

            // 请求头配置
            FormItem(
                label = {
                    Text(stringResource(R.string.setting_mcp_page_custom_headers))
                },
                description = {
                    Text(stringResource(R.string.setting_mcp_page_custom_headers_desc))
                }
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    config.commonOptions.headers.forEachIndexed { index, header ->
                        var headerName by remember(header.first) { mutableStateOf(header.first) }
                        var headerValue by remember(header.second) { mutableStateOf(header.second) }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                OutlinedTextField(
                                    value = headerName,
                                    onValueChange = {
                                        headerName = it
                                        val updatedHeaders =
                                            config.commonOptions.headers.toMutableList()
                                        updatedHeaders[index] =
                                            it.trim() to updatedHeaders[index].second
                                        update(
                                            when (config) {
                                                is McpServerConfig.SseTransportServer -> config.copy(
                                                    commonOptions = config.commonOptions.copy(headers = updatedHeaders)
                                                )

                                                is McpServerConfig.StreamableHTTPServer -> config.copy(
                                                    commonOptions = config.commonOptions.copy(headers = updatedHeaders)
                                                )
                                            }
                                        )
                                    },
                                    label = { Text(stringResource(R.string.setting_mcp_page_header_name)) },
                                    modifier = Modifier.fillMaxWidth(),
                                    placeholder = { Text(stringResource(R.string.setting_mcp_page_header_name_placeholder)) },
                                    shape = me.rerere.rikkahub.ui.theme.AppShapes.InputField,
                                )
                                Spacer(Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = headerValue,
                                    onValueChange = {
                                        headerValue = it
                                        val updatedHeaders =
                                            config.commonOptions.headers.toMutableList()
                                        updatedHeaders[index] = updatedHeaders[index].first to it.trim()
                                        update(
                                            when (config) {
                                                is McpServerConfig.SseTransportServer -> config.copy(
                                                    commonOptions = config.commonOptions.copy(headers = updatedHeaders)
                                                )

                                                is McpServerConfig.StreamableHTTPServer -> config.copy(
                                                    commonOptions = config.commonOptions.copy(headers = updatedHeaders)
                                                )
                                            }
                                        )
                                    },
                                    label = { Text(stringResource(R.string.setting_mcp_page_header_value)) },
                                    modifier = Modifier.fillMaxWidth(),
                                    placeholder = { Text(stringResource(R.string.setting_mcp_page_header_value_placeholder)) },
                                    shape = me.rerere.rikkahub.ui.theme.AppShapes.InputField,
                                )
                            }
                            IconButton(onClick = {
                                val updatedHeaders = config.commonOptions.headers.toMutableList()
                                updatedHeaders.removeAt(index)
                                update(
                                    when (config) {
                                        is McpServerConfig.SseTransportServer -> config.copy(
                                            commonOptions = config.commonOptions.copy(headers = updatedHeaders)
                                        )

                                        is McpServerConfig.StreamableHTTPServer -> config.copy(
                                            commonOptions = config.commonOptions.copy(headers = updatedHeaders)
                                        )
                                    }
                                )
                            }) {
                                Icon(
                                    Icons.Rounded.Delete,
                                    contentDescription = stringResource(R.string.setting_mcp_page_delete_header)
                                )
                            }
                        }
                    }

                    Button(
                        onClick = {
                            val updatedHeaders = config.commonOptions.headers.toMutableList()
                            updatedHeaders.add("" to "")
                            update(
                                when (config) {
                                    is McpServerConfig.SseTransportServer -> config.copy(
                                        commonOptions = config.commonOptions.copy(headers = updatedHeaders)
                                    )

                                    is McpServerConfig.StreamableHTTPServer -> config.copy(
                                        commonOptions = config.commonOptions.copy(headers = updatedHeaders)
                                    )
                                }
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.setting_mcp_page_add_header)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.setting_mcp_page_add_header))
                    }
                }
            }
        }
    }
}

@Composable
private fun McpToolsConfigure(
    config: McpServerConfig,
    update: (McpServerConfig) -> Unit,
) {
    val mcpManager = koinInject<McpManager>()
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (mcpManager.getClient(config) == null) {
            item {
                Text(stringResource(R.string.setting_mcp_page_tools_unavailable_message))
            }
        }
        items(config.commonOptions.tools) { tool ->
            Card(
                shape = me.rerere.rikkahub.ui.theme.AppShapes.CardLarge,
                colors = androidx.compose.material3.CardDefaults.cardColors(
                    containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainerLow
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = tool.name,
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = tool.description ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            tool.inputSchema?.let { it as InputSchema.Obj }?.let { schema ->
                                schema.properties.forEach { (key, _) ->
                                    Tag(
                                        type = if (schema.required?.contains(key) == true) TagType.INFO else TagType.DEFAULT
                                    ) {
                                        Text(
                                            text = key,
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    HapticSwitch(
                        checked = tool.enable,
                        onCheckedChange = { newVal ->
                            update(
                                config.clone(
                                    commonOptions = config.commonOptions.copy(
                                        tools = config.commonOptions.tools.map {
                                            if (tool.name == it.name) {
                                                it.copy(enable = newVal)
                                            } else {
                                                it
                                            }
                                        }
                                    )
                                )
                            )
                        }
                    )
                }
            }
        }
    }
}

internal fun normalizeMcpConfig(
    config: McpServerConfig,
    hasOAuthCredentials: Boolean,
): McpServerConfig {
    val trimmedName = config.commonOptions.name.trim()
    val trimmedUrl = config.endpointUrl.trim()
    val cleanedHeaders = config.commonOptions.headers
        .map { (key, value) -> key.trim() to value.trim() }
        .filter { (key, _) -> key.isNotBlank() }
    val resolvedEnable = if (config.commonOptions.authMode == McpAuthMode.OAUTH && !hasOAuthCredentials) {
        false
    } else {
        config.commonOptions.enable
    }
    val updatedCommon = config.commonOptions.copy(
        name = trimmedName,
        headers = cleanedHeaders,
        enable = resolvedEnable,
    )
    return when (config) {
        is McpServerConfig.SseTransportServer -> config.copy(
            commonOptions = updatedCommon,
            url = trimmedUrl,
        )

        is McpServerConfig.StreamableHTTPServer -> config.copy(
            commonOptions = updatedCommon,
            url = trimmedUrl,
        )
    }
}

internal fun parseMcpServersFromJson(json: String): List<McpServerConfig> {
    val root = JsonInstant.parseToJsonElement(json) as? JsonObject ?: return emptyList()
    val mcpServers = root["mcpServers"] as? JsonObject ?: return emptyList()
    return mcpServers.entries.mapNotNull { (name, element) ->
        val configObject = element as? JsonObject ?: return@mapNotNull null
        val originalUrl = (configObject["url"] as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()
        if (originalUrl.isBlank()) return@mapNotNull null

        val type = (configObject["type"] as? JsonPrimitive)?.contentOrNull?.lowercase().orEmpty()
        val headers = (configObject["headers"] as? JsonObject)
            ?.entries
            ?.mapNotNull { (key, value) ->
                (value as? JsonPrimitive)?.contentOrNull?.let { key to it }
            }
            .orEmpty()
        val explicitAuth = ((configObject["authMode"] ?: configObject["auth"]) as? JsonPrimitive)
            ?.contentOrNull
            ?.trim()
            ?.lowercase()
        val url = CanvaMcp.urlForImport(originalUrl, type, explicitAuth, headers.isNotEmpty())
        val matchedPreset = if (headers.isEmpty()) {
            findMcpConnectionPreset(presetId = null, url = url, name = null)
        } else {
            null
        }
        val authMode = when (explicitAuth) {
            "oauth" -> McpAuthMode.OAUTH
            "none" -> McpAuthMode.NONE
            "headers", "custom_headers", "custom-headers" -> McpAuthMode.CUSTOM_HEADERS
            else -> matchedPreset?.authMode ?: McpAuthMode.CUSTOM_HEADERS
        }
        val commonOptions = McpCommonOptions(
            enable = authMode != McpAuthMode.OAUTH,
            name = name,
            headers = headers,
            authMode = authMode,
            presetId = matchedPreset?.id,
        )
        when (type) {
            "sse" -> McpServerConfig.SseTransportServer(commonOptions = commonOptions, url = url)
            else -> McpServerConfig.StreamableHTTPServer(commonOptions = commonOptions, url = url)
        }
    }
}

@Composable
private fun McpImportModal(
    onDismiss: () -> Unit,
    onImport: (List<McpServerConfig>) -> Unit,
) {
    var jsonText by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val noValidConfigMessage = stringResource(R.string.setting_mcp_page_import_no_valid_config)
    val parseErrorMessage = stringResource(R.string.setting_mcp_page_import_parse_error)

    ModalBottomSheet(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.7f)
                .padding(16.dp)
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.setting_mcp_page_import_title),
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = stringResource(R.string.setting_mcp_page_import_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = jsonText,
                onValueChange = {
                    jsonText = it
                    errorMessage = null
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                placeholder = {
                    Text(stringResource(R.string.setting_mcp_import_placeholder))
                },
                isError = errorMessage != null,
                supportingText = errorMessage?.let { message ->
                    {
                        Text(
                            text = message,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                },
                shape = me.rerere.rikkahub.ui.theme.AppShapes.InputField,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
            ) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.cancel))
                }
                Button(
                    onClick = {
                        runCatching {
                            parseMcpServersFromJson(jsonText.trim())
                        }.onSuccess { configs ->
                            if (configs.isEmpty()) {
                                errorMessage = noValidConfigMessage
                            } else {
                                onImport(configs)
                            }
                        }.onFailure { error ->
                            errorMessage = parseErrorMessage.format(error.message ?: "")
                        }
                    }
                ) {
                    Text(stringResource(R.string.setting_mcp_page_import_confirm))
                }
            }
        }
    }
}
