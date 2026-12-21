package me.rerere.rikkahub.ui.components.richtext

import androidx.compose.foundation.clickable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.DefaultAlpha
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.request.crossfade
import coil3.request.placeholder
import me.rerere.rikkahub.R
import me.rerere.rikkahub.ui.components.ui.ImagePreviewDialog
import me.rerere.rikkahub.ui.components.ui.LocalExportContext
import me.rerere.rikkahub.ui.modifier.shimmer
import me.rerere.rikkahub.ui.theme.LocalDarkMode

@Composable
fun ZoomableAsyncImage(
    model: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    alignment: Alignment = Alignment.Center,
    contentScale: ContentScale = ContentScale.Fit,
    alpha: Float = DefaultAlpha,
    onSizeResolved: ((Size) -> Unit)? = null,
    onSuccess: (() -> Unit)? = null,
    onError: (() -> Unit)? = null,
) {
    var showImageViewer by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val placeholder = if (LocalDarkMode.current) R.drawable.placeholder_dark else R.drawable.placeholder
    val export = LocalExportContext.current
    val coilModel = remember(context, model, placeholder, export) {
        ImageRequest.Builder(context)
            .data(model)
            .placeholder(placeholder)
            .crossfade(false)
            .allowHardware(!export)
            .apply {
                if (model != null && model.startsWith("data:")) {
                    // Avoid hashing massive base64 strings on the main thread
                    memoryCacheKey(model.take(200))
                }
            }
            .build()
    }
    var loading by remember(model) { mutableStateOf(!model.isNullOrBlank()) }
    var failed by remember(model) { mutableStateOf(false) }
    AsyncImage(
        model = coilModel,
        contentDescription = contentDescription,
        modifier = modifier
            .shimmer(isLoading = loading)
            .then(
                if (!failed && !model.isNullOrBlank()) {
                    Modifier.clickable { showImageViewer = true }
                } else {
                    Modifier
                }
            ),
        contentScale = contentScale,
        alpha = alpha,
        alignment = alignment,
        onLoading = {
            loading = true
            failed = false
        },
        onSuccess = { state ->
            loading = false
            failed = false
            val size = state.painter.intrinsicSize
            if (onSizeResolved != null && size.isSpecified && size.height > 0f && size.width > 0f) {
                onSizeResolved(size)
            }
            onSuccess?.invoke()
        },
        onError = {
            loading = false
            failed = true
            onError?.invoke()
        },
    )
    if (showImageViewer && !failed) {
        ImagePreviewDialog(
            images = listOf(model ?: ""),
            onDismissRequest = { showImageViewer = false }
        )
    }
}
