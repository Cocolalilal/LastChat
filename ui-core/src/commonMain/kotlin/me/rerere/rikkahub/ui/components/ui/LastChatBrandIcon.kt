package me.rerere.rikkahub.ui.components.ui

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import me.rerere.rikkahub.ui.core.generated.resources.Res
import org.jetbrains.compose.resources.ExperimentalResourceApi

private val parsedIcons = mutableMapOf<String, ImageVector?>()

/** Catalog slug for a provider or model name. Matches Android `getProviderSlugFromName` plus family names. */
fun lastChatIconSlug(name: String): String? {
    val lower = name.lowercase()
    return when {
        "deepseek" in lower -> "deepseek"
        "claude" in lower || "anthropic" in lower -> "claude"
        "gemini" in lower -> "gemini"
        "qwen" in lower || "alibaba" in lower -> "qwen"
        "glm" in lower || "zhipu" in lower -> "zhipu"
        "kimi" in lower || "moonshot" in lower -> "moonshot"
        "mimo" in lower || "xiaomi" in lower -> "mimo"
        "minimax" in lower -> "minimax"
        "stepfun" in lower || lower.contains("step") -> "stepfun"
        "hunyuan" in lower || Regex("""\bhy\d""").containsMatchIn(lower) || "tencent" in lower -> "tencent"
        "openai" in lower || "gpt" in lower || "chatgpt" in lower -> "openai"
        "opencode" in lower -> "opencode"
        "grok" in lower || "xai" in lower -> "grok"
        "mistral" in lower -> "mistral"
        "meta" in lower || "llama" in lower -> "meta"
        "cohere" in lower -> "cohere"
        "perplexity" in lower -> "perplexity"
        "groq" in lower -> "groq"
        "openrouter" in lower -> "openrouter"
        "google" in lower -> "google"
        else -> null
    }
}

@OptIn(ExperimentalResourceApi::class)
@Composable
fun LastChatBrandIcon(
    name: String,
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    tint: Color = LocalContentColor.current,
) {
    val slug = remember(name) { lastChatIconSlug(name) } ?: return
    var image by remember(slug) { mutableStateOf(parsedIcons[slug]) }
    LaunchedEffect(slug) {
        if (parsedIcons.containsKey(slug)) {
            image = parsedIcons[slug]
            return@LaunchedEffect
        }
        val parsed = runCatching {
            val bytes = Res.readBytes("files/icons/${slug.replace('-', '_')}.svg")
            svgToImageVector(bytes.decodeToString())
        }.getOrNull()
        parsedIcons[slug] = parsed
        image = parsed
    }
    val vector = image ?: return
    Icon(
        imageVector = vector,
        contentDescription = name,
        modifier = modifier.size(size),
        tint = tint,
    )
}

internal fun svgToImageVector(svg: String): ImageVector {
    val box = Regex("""viewBox\s*=\s*"([^"]+)"""").find(svg)?.groupValues?.get(1)
        ?.trim()?.split(Regex("\\s+"))?.mapNotNull { it.toFloatOrNull() }
    val width = box?.getOrNull(2) ?: 24f
    val height = box?.getOrNull(3) ?: 24f
    val paths = Regex("""<path\b[^>]*\bd\s*=\s*"([^"]+)"""").findAll(svg).map { it.groupValues[1] }.toList()
    require(paths.isNotEmpty())
    val builder = ImageVector.Builder(
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = width,
        viewportHeight = height,
    )
    paths.forEach { data ->
        builder.addPath(
            pathData = PathParser().parsePathString(data).toNodes(),
            fill = SolidColor(Color.Black),
            pathFillType = PathFillType.EvenOdd,
        )
    }
    return builder.build()
}
