package me.rerere.rikkahub.ui.pages.imggen

import android.content.ClipData
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Crop169
import androidx.compose.material.icons.rounded.CropPortrait
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Photo
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemContentType
import androidx.paging.compose.itemKey
import coil3.compose.AsyncImage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import me.rerere.ai.provider.Modality
import me.rerere.ai.provider.ModelType
import me.rerere.ai.ui.ImageAspectRatio
import me.rerere.rikkahub.R
import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.data.datastore.findModelById
import me.rerere.rikkahub.ui.components.ai.ModelSelector
import me.rerere.rikkahub.ui.components.nav.BackButton
import me.rerere.rikkahub.ui.components.ui.ImagePreviewDialog
import me.rerere.rikkahub.ui.components.ui.LastChatDestructiveConfirmDialog
import me.rerere.rikkahub.ui.components.ui.ToastType
import me.rerere.rikkahub.ui.context.LocalToaster
import me.rerere.rikkahub.ui.hooks.HapticPattern
import me.rerere.rikkahub.ui.hooks.rememberPremiumHaptics
import me.rerere.rikkahub.ui.theme.LocalDarkMode
import me.rerere.rikkahub.utils.saveMessageImage
import org.koin.androidx.compose.koinViewModel
import java.io.File

@Composable
fun ImageGenPage(
    modifier: Modifier = Modifier,
    vm: ImgGenVM = koinViewModel()
) {
    val isGenerating by vm.isGenerating.collectAsStateWithLifecycle()
    val activeBatchCount by vm.activeBatchCount.collectAsStateWithLifecycle()

    var showGallery by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showCancelDialog by remember { mutableStateOf(false) }

    BackHandler(showGallery || isGenerating) {
        when {
            showGallery -> showGallery = false
            isGenerating -> showCancelDialog = true
        }
    }

    if (showCancelDialog) {
        CancelDialog(
            activeCount = activeBatchCount,
            onDismiss = { showCancelDialog = false },
            onConfirm = {
                showCancelDialog = false
                vm.cancelGeneration()
            }
        )
    }

    val canvasColor = if (LocalDarkMode.current) Color.Black else MaterialTheme.colorScheme.background

    Scaffold(
        topBar = {
            TopBar(
                showGallery = showGallery,
                activeBatchCount = activeBatchCount,
                onToggleView = { showGallery = !showGallery },
                onShowSettings = { showSettingsSheet = true }
            )
        },
        containerColor = canvasColor
    ) { innerPadding ->
        AnimatedContent(
            targetState = showGallery,
            transitionSpec = {
                fadeIn(ImgGenMotion.effects()) togetherWith fadeOut(ImgGenMotion.effects())
            },
            modifier = modifier.padding(innerPadding),
            label = "view_crossfade"
        ) { isGallery ->
            if (isGallery) {
                ImageGalleryScreen(vm = vm)
            } else {
                ImageGenScreen(
                    vm = vm,
                    showSettingsSheet = showSettingsSheet,
                    sheetState = sheetState,
                    onShowSettings = { showSettingsSheet = true },
                    onDismissSettings = { showSettingsSheet = false }
                )
            }
        }
    }
}

@Composable
private fun TopBar(
    showGallery: Boolean,
    activeBatchCount: Int,
    onToggleView: () -> Unit,
    onShowSettings: () -> Unit
) {
    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        navigationIcon = {
            BackButton()
        },
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AnimatedContent(
                    targetState = showGallery,
                    transitionSpec = {
                        fadeIn(ImgGenMotion.effects()) togetherWith fadeOut(ImgGenMotion.effects())
                    },
                    label = "title_crossfade"
                ) { isGallery ->
                    Text(
                        text = stringResource(
                            if (isGallery) R.string.imggen_page_gallery
                            else R.string.imggen_page_title
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                AnimatedVisibility(
                    visible = activeBatchCount > 0,
                    enter = fadeIn(ImgGenMotion.effects()) + expandHorizontally(ImgGenMotion.spatialFast()),
                    exit = fadeOut(ImgGenMotion.effects()) + shrinkHorizontally(ImgGenMotion.spatialFast())
                ) {
                    ActiveBatchPill(activeCount = activeBatchCount)
                }
            }
        },
        actions = {
            if (!showGallery) {
                IconButton(onClick = onShowSettings) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = stringResource(R.string.imggen_page_settings_title)
                    )
                }
            }
            IconButton(onClick = onToggleView) {
                AnimatedContent(
                    targetState = showGallery,
                    transitionSpec = {
                        fadeIn(ImgGenMotion.effects()) togetherWith fadeOut(ImgGenMotion.effects())
                    },
                    label = "action_crossfade"
                ) { isGallery ->
                    Icon(
                        imageVector = if (isGallery) Icons.Rounded.Palette else Icons.Rounded.Collections,
                        contentDescription = stringResource(
                            if (isGallery) R.string.imggen_page_title else R.string.imggen_page_gallery
                        )
                    )
                }
            }
        }
    )
}

@Composable
private fun CancelDialog(
    activeCount: Int,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.imggen_page_cancel_generation_title)) },
        text = {
            Text(
                if (activeCount > 1) {
                    stringResource(R.string.imggen_cancel_all_message, activeCount)
                } else {
                    stringResource(R.string.imggen_page_cancel_generation_message)
                }
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = stringResource(R.string.imggen_page_confirm),
                    color = MaterialTheme.colorScheme.error
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.imggen_page_cancel))
            }
        }
    )
}

@Composable
private fun ImageGenScreen(
    vm: ImgGenVM,
    showSettingsSheet: Boolean,
    sheetState: SheetState,
    onShowSettings: () -> Unit,
    onDismissSettings: () -> Unit
) {
    val prompt by vm.prompt.collectAsStateWithLifecycle()
    val aspectRatio by vm.aspectRatio.collectAsStateWithLifecycle()
    val numberOfImages by vm.numberOfImages.collectAsStateWithLifecycle()
    val sessionBatches by vm.sessionBatches.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val settings by vm.settingsStore.settingsFlow.collectAsStateWithLifecycle()
    val selectedImageUri by vm.selectedImageUri.collectAsStateWithLifecycle()

    val scope = rememberCoroutineScope()
    val toaster = LocalToaster.current
    val haptics = rememberPremiumHaptics()
    val listState = rememberLazyListState()
    val isDark = LocalDarkMode.current
    val bgColor = if (isDark) Color.Black else MaterialTheme.colorScheme.background

    var previewBatch by remember { mutableStateOf<GenerationBatch?>(null) }
    var previewStartIndex by remember { mutableIntStateOf(0) }

    LaunchedEffect(sessionBatches.firstOrNull()?.id) {
        if (sessionBatches.isNotEmpty()) {
            listState.animateScrollToItem(0)
        }
    }

    LaunchedEffect(error) {
        error?.let { errorMessage ->
            toaster.show(message = errorMessage, type = ToastType.Error)
            vm.clearError()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (sessionBatches.isEmpty()) {
            EmptyStudioState(
                aspectRatio = aspectRatio,
                numberOfImages = numberOfImages,
                onOpenSettings = onShowSettings,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 190.dp)
            )
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 12.dp,
                    bottom = 216.dp
                ),
                verticalArrangement = Arrangement.spacedBy(22.dp)
            ) {
                items(
                    items = sessionBatches,
                    key = { it.id }
                ) { batch ->
                    AnimatedContent(
                        targetState = batch.status,
                        transitionSpec = {
                            fadeIn(ImgGenMotion.spatial()) togetherWith fadeOut(ImgGenMotion.effects())
                        },
                        label = "batch_state_${batch.id}"
                    ) { status ->
                        when (status) {
                            BatchStatus.Generating -> {
                                MorphingDotMatrixCard(
                                    prompt = batch.prompt,
                                    aspectRatio = batch.aspectRatio,
                                    count = batch.count,
                                    onCancel = {
                                        haptics.perform(HapticPattern.Thud)
                                        vm.cancelBatch(batch.id)
                                    }
                                )
                            }

                            BatchStatus.Completed -> {
                                TiltedBatchStack(
                                    batch = batch,
                                    onImageClick = { index ->
                                        haptics.perform(HapticPattern.Tick)
                                        previewBatch = batch
                                        previewStartIndex = index
                                    }
                                )
                            }

                            BatchStatus.Failed -> {
                                FailedBatchCard(
                                    batch = batch,
                                    onRetry = {
                                        haptics.perform(HapticPattern.Pop)
                                        vm.retryBatch(batch.id)
                                    },
                                    onDismiss = {
                                        vm.dismissBatch(batch.id)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom fade scrim behind floating composer
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(210.dp)
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            bgColor.copy(alpha = 0.88f),
                            bgColor
                        )
                    )
                )
        )

        FloatingExpressiveComposer(
            prompt = prompt,
            selectedImage = selectedImageUri,
            aspectRatio = aspectRatio,
            numberOfImages = numberOfImages,
            vm = vm,
            settings = settings,
            onShowSettings = onShowSettings,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }

    previewBatch?.let { batch ->
        val orderedImages = remember(batch, previewStartIndex) {
            val all = batch.images.map { "file://${it.filePath}" }
            if (previewStartIndex in all.indices) {
                listOf(all[previewStartIndex]) + all.filterIndexed { i, _ -> i != previewStartIndex }
            } else {
                all
            }
        }
        ImagePreviewDialog(
            images = orderedImages,
            onDismissRequest = { previewBatch = null },
            prompt = batch.prompt
        )
    }

    if (showSettingsSheet) {
        SettingsBottomSheet(
            vm = vm,
            settings = settings,
            aspectRatio = aspectRatio,
            numberOfImages = numberOfImages,
            scope = scope,
            sheetState = sheetState,
            onDismiss = onDismissSettings
        )
    }
}

@Composable
private fun EmptyStudioState(
    aspectRatio: ImageAspectRatio,
    numberOfImages: Int,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = MaterialTheme.colorScheme.primary
    val emblemShape = MaterialShapes.Cookie6Sided.toShape()

    Box(
        modifier = modifier.padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                modifier = Modifier.size(84.dp),
                shape = emblemShape,
                color = accent.copy(alpha = 0.14f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(36.dp),
                        tint = accent
                    )
                }
            }

            Text(
                text = stringResource(R.string.imggen_page_prompt_placeholder),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                textAlign = TextAlign.Center
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StudioConfigPill(
                    label = aspectRatioShortLabel(aspectRatio),
                    onClick = onOpenSettings
                )
                StudioConfigPill(
                    label = "${numberOfImages}×",
                    onClick = onOpenSettings
                )
            }
        }
    }
}

@Composable
private fun StudioConfigPill(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = ImgGenMotion.spatialFast(),
        label = "pill_scale"
    )
    Surface(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun FloatingExpressiveComposer(
    prompt: String,
    selectedImage: Uri?,
    aspectRatio: ImageAspectRatio,
    numberOfImages: Int,
    vm: ImgGenVM,
    settings: Settings,
    onShowSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = rememberPremiumHaptics()
    val accent = MaterialTheme.colorScheme.primary

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        vm.setSelectedImage(uri)
    }

    val model = settings.findModelById(settings.imageGenerationModelId)
    val supportsImageInput = model?.inputModalities?.contains(Modality.IMAGE) == true

    Surface(
        modifier = modifier
            .imePadding()
            .navigationBarsPadding()
            .padding(bottom = 10.dp, start = 14.dp, end = 14.dp)
            .fillMaxWidth(),
        shape = SmoothSquircleShape(30.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 4.dp,
        shadowElevation = 6.dp
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (supportsImageInput) {
                    if (selectedImage != null) {
                        Box(modifier = Modifier.size(42.dp)) {
                            AsyncImage(
                                model = selectedImage,
                                contentDescription = stringResource(R.string.a11y_selected_image),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(SmoothSquircleShape(12.dp))
                            )
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(18.dp)
                                    .clickable { vm.clearSelectedImage() }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.a11y_remove_image),
                                    modifier = Modifier.padding(3.dp),
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    } else {
                        IconButton(
                            onClick = {
                                launcher.launch(
                                    PickVisualMediaRequest(
                                        ActivityResultContracts.PickVisualMedia.ImageOnly
                                    )
                                )
                            }
                        ) {
                            Icon(
                                Icons.Rounded.Photo,
                                contentDescription = stringResource(R.string.a11y_add_image),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Surface(
                    shape = SmoothSquircleShape(20.dp),
                    color = if (LocalDarkMode.current) {
                        Color.Black.copy(alpha = 0.5f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    TextField(
                        value = prompt,
                        onValueChange = vm::updatePrompt,
                        placeholder = {
                            Text(
                                text = stringResource(R.string.imggen_page_prompt_placeholder),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 1,
                        maxLines = 4,
                        colors = TextFieldDefaults.colors(
                            unfocusedIndicatorColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            cursorColor = accent,
                        ),
                        textStyle = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StudioConfigPill(
                    label = aspectRatioShortLabel(aspectRatio),
                    onClick = onShowSettings
                )
                StudioConfigPill(
                    label = "${numberOfImages}×",
                    onClick = onShowSettings
                )

                val interactionSource = remember { MutableInteractionSource() }
                val isPressed by interactionSource.collectIsPressedAsState()
                val scale by animateFloatAsState(
                    targetValue = if (isPressed) 0.94f else 1f,
                    animationSpec = ImgGenMotion.spatialFast(),
                    label = "generate_button_scale"
                )

                Button(
                    onClick = {
                        haptics.perform(HapticPattern.Pop)
                        vm.generateImage()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        },
                    interactionSource = interactionSource,
                    shapes = ButtonDefaults.shapes(
                        shape = RoundedCornerShape(percent = 50),
                        pressedShape = RoundedCornerShape(14.dp)
                    ),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    enabled = prompt.isNotBlank()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.imggen_page_generate_image),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun ImageGalleryScreen(
    vm: ImgGenVM,
) {
    val generatedImages = vm.generatedImages.collectAsLazyPagingItems()
    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val toaster = LocalToaster.current
    val pullToRefreshState = rememberPullToRefreshState()
    var pendingDeleteImage by remember { mutableStateOf<GeneratedImage?>(null) }

    PullToRefreshBox(
        isRefreshing = false,
        onRefresh = { generatedImages.refresh() },
        state = pullToRefreshState,
        indicator = {
            PullToRefreshDefaults.LoadingIndicator(
                state = pullToRefreshState,
                isRefreshing = false,
                modifier = Modifier.align(Alignment.TopCenter),
                color = MaterialTheme.colorScheme.primary
            )
        },
        modifier = Modifier.fillMaxSize()
    ) {
        if (generatedImages.itemCount == 0) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        modifier = Modifier.size(72.dp),
                        shape = MaterialShapes.Cookie6Sided.toShape(),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Collections,
                                contentDescription = null,
                                modifier = Modifier.size(30.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.imggen_page_no_generated_images),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(
                    count = generatedImages.itemCount,
                    key = generatedImages.itemKey { it.id },
                    contentType = generatedImages.itemContentType { "GeneratedImage" }
                ) { index ->
                    val image = generatedImages[index]
                    image?.let {
                        GalleryImageCard(
                            image = it,
                            onCopy = {
                                scope.launch {
                                    clipboard.setClipEntry(
                                        ClipEntry(ClipData.newPlainText(null, it.prompt))
                                    )
                                    toaster.show(
                                        message = context.getString(R.string.imggen_page_prompt_copied),
                                        type = ToastType.Success
                                    )
                                }
                            },
                            onSave = {
                                scope.launch {
                                    try {
                                        context.saveMessageImage("file://${it.filePath}")
                                        toaster.show(
                                            message = context.getString(R.string.imggen_page_image_saved_success),
                                            type = ToastType.Success
                                        )
                                    } catch (e: Exception) {
                                        toaster.show(
                                            message = context.getString(
                                                R.string.imggen_page_save_failed,
                                                e.message
                                            ),
                                            type = ToastType.Error
                                        )
                                    }
                                }
                            },
                            onDelete = { pendingDeleteImage = it }
                        )
                    }
                }
            }
        }
    }

    pendingDeleteImage?.let { image ->
        LastChatDestructiveConfirmDialog(
            title = stringResource(R.string.imggen_page_delete_title),
            consequence = stringResource(R.string.imggen_page_delete_consequence),
            onDismiss = { pendingDeleteImage = null },
            onConfirm = {
                pendingDeleteImage = null
                vm.deleteImage(image)
            },
        )
    }
}

@Composable
private fun GalleryImageCard(
    image: GeneratedImage,
    onCopy: () -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
) {
    var showPreview by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = ImgGenMotion.spatialFast(),
        label = "gallery_card_scale"
    )
    val shape = remember { SmoothSquircleShape(24.dp) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column {
            AsyncImage(
                model = File(image.filePath),
                contentDescription = image.prompt,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = { showPreview = true }
                    ),
                contentScale = ContentScale.Crop
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = image.model,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = image.prompt,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    IconButton(onClick = onCopy, modifier = Modifier.size(30.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = stringResource(R.string.a11y_copy_prompt),
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onSave, modifier = Modifier.size(30.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Save,
                            contentDescription = stringResource(R.string.imggen_page_save),
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(30.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = stringResource(R.string.imggen_page_delete),
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }

    if (showPreview) {
        ImagePreviewDialog(
            images = listOf("file://${image.filePath}"),
            onDismissRequest = { showPreview = false },
            prompt = image.prompt
        )
    }
}

@Composable
private fun SettingsBottomSheet(
    vm: ImgGenVM,
    settings: Settings,
    aspectRatio: ImageAspectRatio,
    numberOfImages: Int,
    scope: CoroutineScope,
    sheetState: SheetState,
    onDismiss: () -> Unit
) {
    val haptics = rememberPremiumHaptics()

    ModalBottomSheet(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = SmoothSquircleShape(topStart = 36.dp, topEnd = 36.dp, bottomEnd = 0.dp, bottomStart = 0.dp),
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = stringResource(R.string.imggen_page_settings_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
            )

            // Group 1: Model Selection (top rounded)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = SmoothSquircleShape(topStart = 24.dp, topEnd = 24.dp, bottomEnd = 6.dp, bottomStart = 6.dp),
                color = MaterialTheme.colorScheme.surfaceContainer
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.imggen_page_model_selection),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = stringResource(R.string.imggen_page_model_selection_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    ModelSelector(
                        modelId = settings.imageGenerationModelId,
                        providers = settings.providers,
                        type = ModelType.IMAGE,
                        onlyIcon = false,
                        onSelect = { model ->
                            scope.launch {
                                vm.settingsStore.update { oldSettings ->
                                    oldSettings.copy(imageGenerationModelId = model.id)
                                }
                            }
                        }
                    )
                }
            }

            // Group 2: Aspect Ratio (middle tight corners)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = SmoothSquircleShape(6.dp),
                color = MaterialTheme.colorScheme.surfaceContainer
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.imggen_page_aspect_ratio),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = stringResource(R.string.imggen_page_aspect_ratio_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    val ratios = ImageAspectRatio.entries
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                    ) {
                        ratios.forEachIndexed { index, ratio ->
                            val selected = aspectRatio == ratio
                            val shapes = when (index) {
                                0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                ratios.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                            }
                            ToggleButton(
                                checked = selected,
                                onCheckedChange = {
                                    haptics.perform(HapticPattern.Tick)
                                    vm.updateAspectRatio(ratio)
                                },
                                shapes = shapes,
                                colors = ToggleButtonDefaults.toggleButtonColors(
                                    checkedContainerColor = MaterialTheme.colorScheme.primary,
                                    checkedContentColor = MaterialTheme.colorScheme.onPrimary,
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = when (ratio) {
                                        ImageAspectRatio.SQUARE -> Icons.Rounded.CropSquare
                                        ImageAspectRatio.LANDSCAPE -> Icons.Rounded.Crop169
                                        ImageAspectRatio.PORTRAIT -> Icons.Rounded.CropPortrait
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = aspectRatioShortLabel(ratio),
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Group 3: Image Variations Count (1–4, bottom rounded)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = SmoothSquircleShape(topStart = 6.dp, topEnd = 6.dp, bottomEnd = 24.dp, bottomStart = 24.dp),
                color = MaterialTheme.colorScheme.surfaceContainer
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.imggen_page_generation_count),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = stringResource(R.string.imggen_page_generation_count_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    val counts = listOf(1, 2, 3, 4)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                    ) {
                        counts.forEachIndexed { index, count ->
                            val selected = numberOfImages == count
                            val shapes = when (index) {
                                0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                counts.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                            }
                            ToggleButton(
                                checked = selected,
                                onCheckedChange = {
                                    haptics.perform(HapticPattern.Tick)
                                    vm.updateNumberOfImages(count)
                                },
                                shapes = shapes,
                                colors = ToggleButtonDefaults.toggleButtonColors(
                                    checkedContainerColor = MaterialTheme.colorScheme.primary,
                                    checkedContentColor = MaterialTheme.colorScheme.onPrimary,
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "$count",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

private fun aspectRatioShortLabel(ratio: ImageAspectRatio): String = when (ratio) {
    ImageAspectRatio.SQUARE -> "1:1"
    ImageAspectRatio.LANDSCAPE -> "16:9"
    ImageAspectRatio.PORTRAIT -> "9:16"
}
