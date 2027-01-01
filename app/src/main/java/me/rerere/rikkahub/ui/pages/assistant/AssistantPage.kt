package me.rerere.rikkahub.ui.pages.assistant

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import me.rerere.rikkahub.ui.hooks.rememberSwipeNeighborState
import me.rerere.rikkahub.ui.hooks.rememberReorderableItems
import me.rerere.rikkahub.ui.hooks.reorderedByKeys

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds

import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEach
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.runtime.derivedStateOf
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import me.rerere.rikkahub.R
import me.rerere.rikkahub.Screen
import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.data.datastore.resolveGroupMembers
import me.rerere.rikkahub.data.model.Assistant
import me.rerere.rikkahub.data.model.AssistantMemory
import me.rerere.rikkahub.ui.components.nav.BackButton
import me.rerere.rikkahub.ui.components.nav.OneUITopAppBar
import me.rerere.rikkahub.ui.components.ui.FormItem
import me.rerere.rikkahub.ui.components.ui.GroupAvatar
import me.rerere.rikkahub.ui.components.ui.Tag
import me.rerere.rikkahub.ui.components.ui.TagType
import me.rerere.rikkahub.ui.components.ui.UIAvatar
import me.rerere.rikkahub.ui.context.LocalNavController
import me.rerere.rikkahub.ui.hooks.EditState
import me.rerere.rikkahub.ui.hooks.EditStateContent
import me.rerere.rikkahub.ui.hooks.useEditState
import me.rerere.rikkahub.ui.modifier.onClick
import org.koin.androidx.compose.koinViewModel
import me.rerere.rikkahub.ui.hooks.AppReorderableItem
import me.rerere.rikkahub.ui.hooks.rememberAppReorderableLazyListState
import kotlin.uuid.Uuid
import androidx.compose.foundation.lazy.items as lazyItems

import androidx.compose.foundation.lazy.itemsIndexed
import me.rerere.rikkahub.ui.components.ui.ItemPosition
import me.rerere.rikkahub.ui.components.ui.listItemShape
import me.rerere.rikkahub.ui.components.ui.PhysicsSwipeToDelete
import me.rerere.rikkahub.ui.hooks.HapticPattern
import me.rerere.rikkahub.ui.hooks.heroAnimation
import me.rerere.rikkahub.ui.hooks.rememberPremiumHaptics
import me.rerere.rikkahub.ui.pages.setting.LocalSettingsWideLayout
import me.rerere.rikkahub.utils.AssistantExportImport
import kotlinx.coroutines.launch


@Composable
fun AssistantPage(vm: AssistantVM = koinViewModel()) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val useWideSettingsLayout = LocalSettingsWideLayout.current
    val createState = useEditState<Assistant> {
        vm.addAssistant(it)
    }
    val navController = LocalNavController.current
    val toaster = me.rerere.rikkahub.ui.context.LocalToaster.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()

    var pendingAssistantDelete by remember { mutableStateOf<Assistant?>(null) }
    var pendingAssistantImpact by remember { mutableStateOf<AssistantDeleteImpact?>(null) }
    var pendingAssistantRename by remember { mutableStateOf<Assistant?>(null) }
    var renameText by remember { mutableStateOf("") }
    // 0 = Characters, 1 = Groups
    var selectedTabIndex by remember { mutableStateOf(0) }

    fun showAssistantDeletedToast(assistant: Assistant) {
        toaster.show(
            message = context.getString(R.string.assistant_deleted, assistant.name),
            duration = me.rerere.rikkahub.data.deletion.DESTRUCTIVE_UNDO_WINDOW_MS,
            action = me.rerere.rikkahub.ui.components.ui.ToastAction(
                label = context.getString(R.string.undo),
                onClick = {
                    if (!vm.undoRemoveAssistant(assistant)) {
                        toaster.show(
                            message = context.getString(R.string.undo_no_longer_available),
                            type = me.rerere.rikkahub.ui.components.ui.ToastType.Error,
                        )
                    }
                }
            )
        )
    }

    fun requestDeleteAssistant(assistant: Assistant) {
        scope.launch {
            pendingAssistantImpact = vm.loadDeleteImpact(assistant)
            pendingAssistantDelete = assistant
        }
    }

    // Import state
    var pendingImportResult by remember { mutableStateOf<AssistantExportImport.ImportResult.Configurable?>(null) }
    
    val importLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
             scope.launch {
                 val res = AssistantExportImport.parseImport(uri, context)
                 when (res) {
                     is AssistantExportImport.ImportResult.Error -> toaster.show(res.message)
                     is AssistantExportImport.ImportResult.Success -> {
                         vm.addAssistant(res.assistant)
                         toaster.show(context.getString(R.string.assistant_import_success))
                     }
                     is AssistantExportImport.ImportResult.Configurable -> {
                         pendingImportResult = res
                     }
                 }
             }
        }
    }

    // Search query state
    var searchQuery by remember { mutableStateOf("") }
    
    // Tag filter state
    var selectedTagIds by remember { mutableStateOf(emptySet<kotlin.uuid.Uuid>()) }
    
    // Filter assistants by tab, search query, and tags
    val assistantOrder = rememberReorderableItems(settings.assistants, key = { it.id }) { order ->
        vm.updateSettings { latest -> latest.copy(assistants = latest.assistants.reorderedByKeys(order) { it.id }) }
    }
    val showGroupsTab = selectedTabIndex == 1
    val filteredAssistants = remember(assistantOrder.items, showGroupsTab, searchQuery, selectedTagIds) {
        var result = assistantOrder.items.filter { it.isGroup == showGroupsTab }

        // Filter by search query
        if (searchQuery.isNotBlank()) {
            result = result.filter { assistant ->
                assistant.name.contains(searchQuery, ignoreCase = true)
            }
        }

        // Filter by tags (characters tab only)
        if (!showGroupsTab && selectedTagIds.isNotEmpty()) {
            result = result.filter { assistant ->
                assistant.tags.containsAll(selectedTagIds)
            }
        }

        result
    }

    val isFiltering = (!showGroupsTab && selectedTagIds.isNotEmpty()) || searchQuery.isNotBlank() || showGroupsTab
    
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    
    // Move lazyListState outside for canScroll detection
    val lazyListState = rememberLazyListState()

    Scaffold(
        topBar = {
            OneUITopAppBar(
                title = stringResource(R.string.assistant_page_title),
                scrollBehavior = scrollBehavior,
                navigationIcon = {
                    BackButton()
                },
                actions = {
                    IconButton(
                        onClick = {
                            if (showGroupsTab) {
                                navController.navigate(Screen.GroupDetail(id = null))
                            } else {
                                createState.open(Assistant())
                            }
                        }
                    ) {
                        Icon(Icons.Rounded.Add, stringResource(R.string.assistant_page_add))
                    }
                }
            )
        },
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(it)
                .consumeWindowInsets(it),
        ) {
            // Search bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(stringResource(R.string.assistant_page_search_placeholder)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                shape = me.rerere.rikkahub.ui.theme.AppShapes.SearchField,
                singleLine = true,
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                trailingIcon = if (searchQuery.isNotEmpty()) {
                    {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.clear_search))
                        }
                    }
                } else null
            )

            // Characters / Groups tab switcher
            val tabLabels = listOf(
                stringResource(R.string.assistant_tab_characters),
                stringResource(R.string.assistant_tab_groups),
            )
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 8.dp),
            ) {
                tabLabels.forEachIndexed { index, label ->
                    SegmentedButton(
                        selected = selectedTabIndex == index,
                        onClick = { selectedTabIndex = index },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = tabLabels.size,
                        ),
                        label = { Text(label) },
                    )
                }
            }

            // Tag filter row - only show on Characters tab when there are tags
            if (!showGroupsTab && settings.assistantTags.isNotEmpty()) {
                AssistantTagsFilterRow(
                    settings = settings,
                    vm = vm,
                    selectedTagIds = selectedTagIds,
                    onUpdateSelectedTagIds = { ids ->
                        selectedTagIds = ids
                    }
                )
            }

            val haptics = rememberPremiumHaptics(enabled = settings.displaySetting.enableUIHaptics)
            val nonGroupCount = remember(settings.assistants) { settings.assistants.count { !it.isGroup } }
            val canDeleteItem: (Assistant) -> Boolean = { item ->
                if (item.isGroup) true else nonGroupCount > 1
            }

            if (showGroupsTab && filteredAssistants.isEmpty() && searchQuery.isBlank()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Group,
                        contentDescription = null,
                        modifier = Modifier.size(56.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.group_empty_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.group_empty_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = {
                            haptics.perform(HapticPattern.Pop)
                            navController.navigate(Screen.GroupDetail(id = null))
                        },
                        shape = me.rerere.rikkahub.ui.theme.AppShapes.ButtonPill,
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(stringResource(R.string.group_create_title))
                    }
                }
            } else androidx.compose.runtime.key(useWideSettingsLayout, showGroupsTab) {
                if (useWideSettingsLayout) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .imePadding(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        state = lazyListState,
                    ) {
                        itemsIndexed(filteredAssistants, key = { _, assistant -> assistant.id }) { index, assistant ->
                            val position = when {
                                filteredAssistants.size == 1 -> ItemPosition.ONLY
                                index == 0 -> ItemPosition.FIRST
                                index == filteredAssistants.lastIndex -> ItemPosition.LAST
                                else -> ItemPosition.MIDDLE
                            }
                            val memories by vm.getMemories(assistant).collectAsStateWithLifecycle(
                                initialValue = emptyList(),
                            )

                            PhysicsSwipeToDelete(
                                position = position,
                                deleteEnabled = canDeleteItem(assistant),
                                onDelete = {
                                    requestDeleteAssistant(assistant)
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { _ ->
                                AssistantItemContent(
                                    assistant = assistant,
                                    settings = settings,
                                    memories = memories,
                                    position = position,
                                    haptics = haptics,
                                    onClick = {
                                        if (assistant.isGroup) {
                                            navController.navigate(Screen.GroupDetail(id = assistant.id.toString()))
                                        } else {
                                            navController.navigate(Screen.AssistantDetail(id = assistant.id.toString()))
                                        }
                                    },
                                    onRename = if (assistant.isGroup) {
                                        {
                                            renameText = assistant.name
                                            pendingAssistantRename = assistant
                                        }
                                    } else null,
                                    onCopy = {
                                        vm.copyAssistant(assistant)
                                    },
                                    dragHandle = {
                                        IconButton(
                                            onClick = {
                                                haptics.perform(HapticPattern.Pop)
                                                if (assistant.isGroup) {
                                                    navController.navigate(Screen.GroupDetail(id = assistant.id.toString()))
                                                } else {
                                                    navController.navigate(Screen.AssistantDetail(id = assistant.id.toString()))
                                                }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Settings,
                                                contentDescription = stringResource(R.string.settings)
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    }
                } else {
                    val reorderableState = rememberAppReorderableLazyListState(
                        lazyListState, assistantOrder,
                        enabled = !isFiltering,
                    )

                val swipeNeighbors = rememberSwipeNeighborState()

                LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                state = lazyListState,
            ) {
                itemsIndexed(filteredAssistants, key = { _, assistant -> assistant.id }) { index, assistant ->
                    val position = when {
                        filteredAssistants.size == 1 -> ItemPosition.ONLY
                        index == 0 -> ItemPosition.FIRST
                        index == filteredAssistants.lastIndex -> ItemPosition.LAST
                        else -> ItemPosition.MIDDLE
                    }
                    
                    val neighborOffset = swipeNeighbors.offsetFor(index, filteredAssistants) { it.id }
                    

                    // Collect memories OUTSIDE of ReorderableItem to prevent recomposition issues during drag
                    val memories by vm.getMemories(assistant).collectAsStateWithLifecycle(
                        initialValue = emptyList(),
                    )

                    AppReorderableItem(
                        state = reorderableState,
                        key = assistant.id
                    ) { isDragging ->
                        PhysicsSwipeToDelete(
                            position = position,
                            deleteEnabled = canDeleteItem(assistant),
                            neighborOffset = neighborOffset,
                            onDragProgress = { offset, unlocked -> swipeNeighbors.update(assistant.id, offset, unlocked) },
                            onDragEnd = { swipeNeighbors.end(assistant.id) },
                            onDelete = {
                                requestDeleteAssistant(assistant)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                    ) { _ ->
                        AssistantItemContent(
                            assistant = assistant,
                            settings = settings,
                            memories = memories,
                            haptics = haptics,
                            onClick = {
                                if (assistant.isGroup) {
                                    navController.navigate(Screen.GroupDetail(id = assistant.id.toString()))
                                } else {
                                    navController.navigate(Screen.AssistantDetail(id = assistant.id.toString()))
                                }
                            },
                            onRename = if (assistant.isGroup) {
                                {
                                    renameText = assistant.name
                                    pendingAssistantRename = assistant
                                }
                            } else null,
                            onCopy = {
                                vm.copyAssistant(assistant)
                            },
                            dragHandle = {
                                if (!isFiltering) {
                                    IconButton(
                                        onClick = {},
                                        modifier = Modifier.longPressDraggableHandle(
                                            onDragStarted = {
                                                haptics.perform(HapticPattern.Pop)
                                            },
                                            onDragStopped = {
                                                haptics.perform(HapticPattern.Thud)
                                            }
                                        )
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DragIndicator,
                                            contentDescription = null
                                        )
                                    }
                                }
                            }
                        )
                        }  // end PhysicsSwipeToDelete content
                    }  // ReorderableItem
                }
            }
            }
            }
            
        }
    }

    pendingAssistantDelete?.let { assistant ->
        val impact = pendingAssistantImpact
        val referencingGroups = remember(assistant.id, settings.assistants) {
            if (assistant.isGroup) emptyList() else vm.groupsReferencing(assistant.id)
        }
        val baseMessage = stringResource(
            R.string.assistant_delete_confirm_message,
            impact?.conversationCount ?: 0,
            impact?.memoryCount ?: 0,
        )
        val groupWarning = if (referencingGroups.isNotEmpty()) {
            val groupNames = referencingGroups.joinToString(", ") { it.name.ifBlank { "Group" } }
            stringResource(R.string.group_delete_member_warning, groupNames)
        } else {
            ""
        }
        AlertDialog(
            onDismissRequest = {
                pendingAssistantDelete = null
                pendingAssistantImpact = null
            },
            title = { Text(stringResource(R.string.assistant_delete_confirm_title)) },
            text = {
                Text(baseMessage + groupWarning)
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingAssistantDelete = null
                        pendingAssistantImpact = null
                        vm.removeAssistant(assistant)
                        showAssistantDeletedToast(assistant)
                    }
                ) {
                    Text(stringResource(R.string.delete))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        pendingAssistantDelete = null
                        pendingAssistantImpact = null
                    }
                ) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    pendingAssistantRename?.let { groupToRename ->
        AlertDialog(
            onDismissRequest = { pendingAssistantRename = null },
            title = { Text(stringResource(R.string.group_rename_title)) },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.group_name_placeholder)) },
                    shape = me.rerere.rikkahub.ui.theme.AppShapes.InputField,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    enabled = renameText.isNotBlank(),
                    onClick = {
                        vm.renameAssistant(groupToRename.id, renameText)
                        pendingAssistantRename = null
                    }
                ) {
                    Text(stringResource(R.string.assistant_page_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingAssistantRename = null }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    if (pendingImportResult != null) {
        val res = pendingImportResult!!
        ImportConfigDialog(
            onDismissRequest = { pendingImportResult = null },
            hasMemories = res.hasMemories,
            hasLorebooks = res.hasLorebooks,
            missingModels = res.missingModels,
            onConfirm = { m, l ->
                 scope.launch {
                     val assistant = if (res.exportV1 != null) {
                         AssistantExportImport.finalizeLastChatImport(res.exportV1, context, m, l)
                     } else {
                         res.assistant
                     }
                     // Clear missing models
                     val finalAssistant = AssistantExportImport.clearMissingModels(assistant)
                     
                     vm.addAssistant(finalAssistant)
                     toaster.show(context.getString(R.string.assistant_import_success))
                     pendingImportResult = null
                 }
            }
        )
    }

    AssistantCreationSheet(
        state = createState,
        onImportClick = {
            createState.dismiss()
            importLauncher.launch(arrayOf("*/*"))
        }
    )
}

@Composable
fun AssistantCreationSheet(
    state: EditState<Assistant>,
    onImportClick: () -> Unit,
) {
    state.EditStateContent { assistant, update ->
        ModalBottomSheet(
containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainerLow,
            onDismissRequest = {
                state.dismiss()
            },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            dragHandle = {},
            sheetGesturesEnabled = false
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 32.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    FormItem(
                        label = {
                            Text(stringResource(R.string.assistant_page_name))
                        },
                    ) {
                        OutlinedTextField(
                            value = assistant.name, onValueChange = {
                                update(
                                    assistant.copy(
                                name = it
                                    )
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = me.rerere.rikkahub.ui.theme.AppShapes.InputField
                        )
                    }

                    OutlinedButton(
                        onClick = onImportClick,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FileOpen,
                            contentDescription = null,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Text(stringResource(R.string.assistant_importer_import_character))
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                ) {
                    TextButton(
                        onClick = {
                            state.dismiss()
                        }) {
                        Text(stringResource(R.string.assistant_page_cancel))
                    }
                    TextButton(
                        onClick = {
                            state.confirm()
                        }) {
                        Text(stringResource(R.string.assistant_page_save))
                    }
                }
            }
        }
    }
}

@Composable
private fun AssistantItemContent(
    assistant: Assistant,
    settings: Settings,
    memories: List<AssistantMemory>,
    position: ItemPosition = ItemPosition.ONLY,
    haptics: me.rerere.rikkahub.ui.hooks.PremiumHaptics,
    onClick: () -> Unit,
    onRename: (() -> Unit)? = null,
    onCopy: () -> Unit,
    dragHandle: @Composable () -> Unit
) {
    val useWideSettingsLayout = LocalSettingsWideLayout.current
    val groupMembers = remember(assistant.isGroup, assistant.memberIds, settings.assistants) {
        if (assistant.isGroup) settings.resolveGroupMembers(assistant) else emptyList()
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(if (useWideSettingsLayout) assistantItemShape(position) else RoundedCornerShape(0.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .clickable {
                haptics.perform(HapticPattern.Pop)
                onClick()
            }
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (assistant.isGroup) {
            GroupAvatar(
                group = assistant,
                members = groupMembers,
                size = 40.dp,
                borderColor = MaterialTheme.colorScheme.surfaceContainerLow,
            )
        } else {
            UIAvatar(
                name = assistant.name.ifBlank { stringResource(R.string.assistant_page_default_assistant) },
                value = assistant.avatar,
                modifier = Modifier
                    .size(40.dp)
                    .let { modifier ->
                        if (useWideSettingsLayout) {
                            modifier
                        } else {
                            modifier.heroAnimation(key = "assistant_avatar_${assistant.id}")
                        }
                    }
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = assistant.name.ifBlank { stringResource(R.string.assistant_page_default_assistant) },
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (assistant.isGroup) {
                val defaultName = stringResource(R.string.assistant_page_default_assistant)
                val memberSummary = if (groupMembers.isNotEmpty()) {
                    groupMembers.joinToString(", ") { it.name.ifBlank { defaultName } }
                } else {
                    stringResource(R.string.group_members_count, 0)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = memberSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            } else {
                // Only show tag row when there are tags or memory
                val hasContent = assistant.enableMemory || assistant.tags.isNotEmpty()
                if (hasContent) {
                    Spacer(modifier = Modifier.height(8.dp))
                    // Non-interactive tag row with fixed height - fades to card background at right edge
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(24.dp)
                            .clipToBounds()
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.wrapContentWidth(align = Alignment.Start, unbounded = true)
                        ) {
                            if (assistant.enableMemory) {
                                Tag(type = TagType.SUCCESS) {
                                    Text(stringResource(R.string.assistant_page_memory_count, memories.size))
                                }
                            }
                            if (assistant.tags.isNotEmpty()) {
                                assistant.tags.fastForEach { tagId ->
                                    val tag = settings.assistantTags.find { it.id == tagId } ?: return@fastForEach
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.tertiaryContainer,
                                    ) {
                                        Text(
                                            text = tag.name,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                        )
                                    }
                                }
                            }
                        }
                        // Fade gradient overlay to card background color
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .size(width = 40.dp, height = 24.dp)
                                .background(
                                    brush = Brush.horizontalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            MaterialTheme.colorScheme.surfaceContainerLow
                                        )
                                    )
                                )
                        )
                    }
                }
            }
        }
        if (onRename != null) {
            Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = stringResource(R.string.group_rename_action),
                modifier = Modifier
                    .onClick {
                        haptics.perform(HapticPattern.Pop)
                        onRename()
                    }
                    .size(20.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        // Copy button
        Icon(
            imageVector = Icons.Rounded.ContentCopy,
            contentDescription = stringResource(R.string.assistant_page_clone),
            modifier = Modifier
                .onClick {
                    onCopy()
                }
                .size(20.dp),
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.75f)
        )
        dragHandle()
    }
}

private fun assistantItemShape(position: ItemPosition): RoundedCornerShape {
    return position.listItemShape()
}

@Composable
fun AssistantTagsFilterRow(
    settings: Settings,
    vm: AssistantVM,
    selectedTagIds: Set<Uuid>,
    onUpdateSelectedTagIds: (Set<Uuid>) -> Unit
) {
    val tags = settings.assistantTags
    val scrollState = rememberLazyListState()
    val canScrollBackward by remember { derivedStateOf { scrollState.canScrollBackward } }
    val canScrollForward by remember { derivedStateOf { scrollState.canScrollForward } }
    
    LazyRow(
        state = scrollState,
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .drawWithContent {
                drawContent()
                // Left edge fade (only if can scroll backward)
                if (canScrollBackward) {
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color.Black, Color.Transparent),
                            startX = 0f,
                            endX = 24.dp.toPx()
                        ),
                        blendMode = BlendMode.DstOut
                    )
                }
                // Right edge fade (only if can scroll forward)
                if (canScrollForward) {
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, Color.Black),
                            startX = size.width - 24.dp.toPx(),
                            endX = size.width
                        ),
                        blendMode = BlendMode.DstOut
                    )
                }
            }
    ) {
        lazyItems(tags) { tag ->
            FilterChip(
                selected = tag.id in selectedTagIds,
                onClick = {
                    val newSelection = if (tag.id in selectedTagIds) {
                        selectedTagIds - tag.id
                    } else {
                        selectedTagIds + tag.id
                    }
                    onUpdateSelectedTagIds(newSelection)
                },
                label = { Text(tag.name) }
            )
        }
    }
}
