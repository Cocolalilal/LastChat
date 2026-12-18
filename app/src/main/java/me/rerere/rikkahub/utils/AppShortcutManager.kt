package me.rerere.rikkahub.utils

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ShortcutManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.os.Build
import android.util.Log
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.IconCompat
import androidx.core.net.toUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withContext
import me.rerere.common.platform.PlatformHttpClient
import me.rerere.common.platform.PlatformHttpRequest
import me.rerere.rikkahub.R
import me.rerere.rikkahub.RouteActivity
import me.rerere.rikkahub.data.model.Assistant
import me.rerere.rikkahub.data.model.Avatar
import me.rerere.rikkahub.ui.activity.ShortcutActionActivity
import me.rerere.rikkahub.ui.activity.ShortcutHandlerActivity
import org.koin.core.context.GlobalContext
import kotlin.uuid.Uuid

private const val TAG = "AppShortcutManager"
private const val PREFS = "lastchat_app_shortcuts"
private const val KEY_SIGNATURE = "published_signature"
private const val CATEGORY_QUICK_ACTION = "me.rerere.rikkahub.category.QUICK_ACTION"

/**
 * Manages the app's dynamic shortcuts: the fixed quick actions plus recently used assistants.
 * These shortcuts appear when long-pressing the app icon, and the quick-action IDs match the
 * static declarations in res/xml/shortcuts.xml (APK-parsing pickers only see those).
 */
class AppShortcutManager(
    private val context: Context,
) {
    private data class CoreShortcutSpec(
        val id: String,
        val shortLabelRes: Int,
        val longLabelRes: Int,
        val iconRes: Int,
        val action: String,
    )

    private val coreShortcutSpecs = listOf(
        CoreShortcutSpec(
            id = "ask_lastchat",
            shortLabelRes = R.string.shortcut_ask_lastchat_short,
            longLabelRes = R.string.shortcut_ask_lastchat_long,
            iconRes = R.drawable.ic_shortcut_ask_lastchat,
            action = ShortcutActionActivity.ACTION_ASK_LASTCHAT,
        ),
        CoreShortcutSpec(
            id = "android_assistant",
            shortLabelRes = R.string.shortcut_android_assistant_short,
            longLabelRes = R.string.shortcut_android_assistant_long,
            iconRes = R.drawable.ic_shortcut_android_assistant,
            action = ShortcutActionActivity.ACTION_ANDROID_ASSISTANT,
        ),
        CoreShortcutSpec(
            id = "new_chat",
            shortLabelRes = R.string.shortcut_new_chat_short,
            longLabelRes = R.string.shortcut_new_chat_long,
            iconRes = R.drawable.ic_shortcut_new_chat,
            action = ShortcutActionActivity.ACTION_NEW_CHAT,
        ),
        CoreShortcutSpec(
            id = "open_studio",
            shortLabelRes = R.string.shortcut_studio_short,
            longLabelRes = R.string.shortcut_studio_long,
            iconRes = R.drawable.ic_shortcut_studio,
            action = ShortcutActionActivity.ACTION_OPEN_STUDIO,
        ),
        CoreShortcutSpec(
            id = "open_library",
            shortLabelRes = R.string.shortcut_library_short,
            longLabelRes = R.string.shortcut_library_long,
            iconRes = R.drawable.ic_shortcut_library,
            action = ShortcutActionActivity.ACTION_OPEN_LIBRARY,
        ),
    )

    private val shortcutManager: ShortcutManager? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1) {
            context.getSystemService(ShortcutManager::class.java)
        } else null
    }

    /**
     * Publishes the dynamic shortcuts: the five quick actions ranked first (same IDs as the
     * static shortcuts.xml entries), then the recently used assistants if the device allows
     * more slots. Safe to call from the foreground: when nothing changed this returns after
     * a cheap signature check without rebuilding avatar icons.
     *
     * @param recentlyUsedIds List of assistant IDs in order of most recent use
     * @param assistants List of all available assistants
     */
    suspend fun updateAssistantShortcuts(
        recentlyUsedIds: List<Uuid>,
        assistants: List<Assistant>
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return

        val coreShortcuts = buildCoreShortcuts()
        val maxShortcuts = ShortcutManagerCompat.getMaxShortcutCountPerActivity(context)
            .let { if (it <= 0) 5 else it }
        val assistantSlots = (maxShortcuts - coreShortcuts.size).coerceAtLeast(0)
        val assistantSpecs = recentlyUsedIds
            .take(3)
            .mapNotNull { id -> assistants.find { it.id == id } }
            .take(assistantSlots)

        val signature = buildString {
            append(coreShortcuts.joinToString(",") { it.id })
            append('|')
            append(assistantSpecs.joinToString(",") { "${it.id}:${it.name}:${it.avatar}" })
        }
        val desiredIds = coreShortcuts.map { it.id } + assistantSpecs.map { "assistant_${it.id}" }

        // Cheap skip when the published set is unchanged and still present in the system.
        // The signature is only written after a successful publish (see below), so a
        // rate-limited or rejected attempt is always retried on the next foreground visit.
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val currentIds = runCatching {
            ShortcutManagerCompat.getDynamicShortcuts(context).map { it.id }.toSet()
        }.getOrDefault(emptySet<String>())
        if (prefs.getString(KEY_SIGNATURE, null) == signature && currentIds.containsAll(desiredIds)) {
            return
        }

        val assistantShortcuts = assistantSpecs.mapIndexed { index, assistant ->
            val name = assistant.name.ifEmpty { "Assistant" }
            val intent = Intent(context, ShortcutHandlerActivity::class.java).apply {
                action = Intent.ACTION_VIEW
                data = "lastchat://assistant/${assistant.id}".toUri()
            }
            ShortcutInfoCompat.Builder(context, "assistant_${assistant.id}")
                .setShortLabel(name)
                .setLongLabel(context.getString(R.string.shortcut_chat_with, name))
                .setIcon(createAvatarIcon(assistant.avatar, name))
                .setIntent(intent)
                .setActivity(ComponentName(context, RouteActivity::class.java))
                .setCategories(setOf(CATEGORY_QUICK_ACTION))
                .setRank(coreShortcuts.size + index)
                .build()
        }

        val shortcuts = coreShortcuts + assistantShortcuts
        val applied = try {
            ShortcutManagerCompat.setDynamicShortcuts(context, shortcuts)
        } catch (e: Exception) {
            // Shortcuts are not critical; log and retry on the next foreground visit.
            Log.e(TAG, "Error setting shortcuts", e)
            false
        }
        if (!applied) {
            // Rate-limited or rejected: do NOT cache the signature, so the next foreground
            // refresh republishes instead of staying empty.
            Log.w(TAG, "Dynamic shortcut publish rejected (rate limited?)")
            return
        }

        prefs.edit().putString(KEY_SIGNATURE, signature).apply()
        Log.i(TAG, "Published ${shortcuts.size} dynamic shortcuts")
    }

    private fun buildCoreShortcuts(): List<ShortcutInfoCompat> {
        return coreShortcutSpecs.mapIndexed { index, spec ->
            ShortcutInfoCompat.Builder(context, spec.id)
                .setShortLabel(context.getString(spec.shortLabelRes))
                .setLongLabel(context.getString(spec.longLabelRes))
                .setIcon(IconCompat.createWithResource(context, spec.iconRes))
                .setIntent(
                    Intent(context, ShortcutActionActivity::class.java)
                        .setAction(spec.action)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                )
                .setActivity(ComponentName(context, RouteActivity::class.java))
                .setCategories(setOf(CATEGORY_QUICK_ACTION))
                .setRank(index)
                .build()
        }
    }

    /**
     * Creates an Icon from the assistant's avatar.
     */
    private suspend fun createAvatarIcon(avatar: Avatar, fallbackName: String): IconCompat {
        return when (avatar) {
            is Avatar.Emoji -> {
                // Create a bitmap with the emoji
                createEmojiIcon(avatar.content)
            }
            is Avatar.Image -> {
                // Try to load image from URL, fallback to default
                try {
                    loadImageIcon(avatar.url) ?: createTextIcon(fallbackName)
                } catch (e: Exception) {
                    createTextIcon(fallbackName)
                }
            }
            is Avatar.Resource -> {
                // Use the resource directly without circle cropping
                // This preserves the original icon shape (like Generical)
                IconCompat.createWithResource(context, avatar.id)
            }
            is Avatar.Animated -> {
                createMarkIcon(avatar) ?: createTextIcon(fallbackName)
            }
            is Avatar.Dummy -> {
                // Create icon with first letter of name
                createTextIcon(fallbackName)
            }
        }
    }
    
    /**
     * Creates a circular adaptive icon from a bitmap.
     * Adaptive icons have a safe zone in the center (inner 66%), so we need to
     * scale the content to fit within that area with proper padding.
     */
    private fun createCircularAdaptiveIcon(sourceBitmap: Bitmap): IconCompat {
        val fullSize = 108 // Full adaptive icon size
        val safeSize = 72 // Inner safe zone (66% of 108)
        val padding = (fullSize - safeSize) / 2 // 18dp padding on each side
        
        // Scale source to fit in safe zone
        val scaledBitmap = Bitmap.createScaledBitmap(sourceBitmap, safeSize, safeSize, true)
        val resultBitmap = createBitmap(fullSize, fullSize)
        val canvas = Canvas(resultBitmap)
        
        // Fill with background color
        val bgPaint = Paint().apply {
            color = 0xFFE0E0E0.toInt()
            isAntiAlias = true
        }
        canvas.drawCircle(fullSize / 2f, fullSize / 2f, fullSize / 2f, bgPaint)
        
        // Create shader for the circular image, positioned in center
        val matrix = android.graphics.Matrix()
        matrix.setTranslate(padding.toFloat(), padding.toFloat())
        
        val shader = android.graphics.BitmapShader(
            scaledBitmap,
            android.graphics.Shader.TileMode.CLAMP,
            android.graphics.Shader.TileMode.CLAMP
        )
        shader.setLocalMatrix(matrix)
        
        val paint = Paint().apply {
            isAntiAlias = true
            this.shader = shader
        }
        canvas.drawCircle(fullSize / 2f, fullSize / 2f, safeSize / 2f, paint)
        
        if (sourceBitmap != scaledBitmap) {
            scaledBitmap.recycle()
        }
        
        return IconCompat.createWithAdaptiveBitmap(resultBitmap)
    }

    /**
     * Animated mark as a still adaptive icon: the calm mark on a light backdrop, sized
     * inside the launcher's safe zone (no circle crop of the mark itself).
     */
    private fun createMarkIcon(avatar: Avatar.Animated): IconCompat? {
        val size = 324 // 108 dp adaptive canvas at 3x
        val mark = me.rerere.rikkahub.ui.components.avatar.animated.MarkBitmap
            .render(context, avatar, size, markFraction = 0.6f) ?: return null
        val bitmap = createBitmap(size, size)
        val canvas = Canvas(bitmap)
        canvas.drawColor(0xFFF1F1F4.toInt())
        canvas.drawBitmap(mark, 0f, 0f, null)
        mark.recycle()
        return IconCompat.createWithAdaptiveBitmap(bitmap)
    }

    /**
     * Creates an icon with an emoji.
     */
    private fun createEmojiIcon(emoji: String): IconCompat {
        val size = 108 // Adaptive icon size
        val bitmap = createBitmap(size, size)
        val canvas = Canvas(bitmap)
        
        // Draw background
        val bgPaint = Paint().apply {
            color = 0xFFE8E8E8.toInt()
            isAntiAlias = true
        }
        canvas.drawCircle(size / 2f, size / 2f, size / 2f, bgPaint)
        
        // Draw emoji
        val textPaint = Paint().apply {
            textSize = size * 0.5f
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
        }
        val bounds = Rect()
        textPaint.getTextBounds(emoji, 0, emoji.length, bounds)
        val y = size / 2f + bounds.height() / 2f
        canvas.drawText(emoji, size / 2f, y, textPaint)
        
        return IconCompat.createWithAdaptiveBitmap(bitmap)
    }

    /**
     * Creates an icon with the first letter of the name.
     */
    private fun createTextIcon(name: String): IconCompat {
        val size = 108
        val bitmap = createBitmap(size, size)
        val canvas = Canvas(bitmap)
        
        // Draw background
        val bgPaint = Paint().apply {
            color = 0xFF6750A4.toInt() // Material You primary color
            isAntiAlias = true
        }
        canvas.drawCircle(size / 2f, size / 2f, size / 2f, bgPaint)
        
        // Draw letter
        val letter = name.firstOrNull()?.uppercase() ?: "A"
        val textPaint = Paint().apply {
            color = 0xFFFFFFFF.toInt()
            textSize = size * 0.45f
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }
        val bounds = Rect()
        textPaint.getTextBounds(letter, 0, letter.length, bounds)
        val y = size / 2f + bounds.height() / 2f
        canvas.drawText(letter, size / 2f, y, textPaint)
        
        return IconCompat.createWithAdaptiveBitmap(bitmap)
    }

    /**
     * Loads an avatar image and creates a circular adaptive icon.
     *
     * Assistant/user avatars are stored as local URIs (`file://` or `content://`) far more
     * often than as remote URLs, so those must be resolved through the ContentResolver.
     * Only http(s) URLs are fetched over the network.
     */
    private suspend fun loadImageIcon(url: String): IconCompat? = withContext(Dispatchers.IO) {
        try {
            val body = loadAvatarBytes(url) ?: return@withContext null
            decodeCircularAdaptiveIcon(body)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private suspend fun loadAvatarBytes(url: String): ByteArray? {
        val uri = url.toUri()
        return when (uri.scheme?.lowercase()) {
            "http", "https" -> {
                val response = withTimeout(5_000L) {
                    GlobalContext.get().get<PlatformHttpClient>().execute(
                        PlatformHttpRequest(
                            method = "GET",
                            url = url,
                        )
                    )
                }
                if (response.statusCode != 200) null else response.body
            }
            // file://, content://, android.resource:// — the common case for saved avatars
            else -> context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        }
    }

    private fun decodeCircularAdaptiveIcon(body: ByteArray): IconCompat? {
        val options = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
        android.graphics.BitmapFactory.decodeByteArray(body, 0, body.size, options)
        options.inJustDecodeBounds = false
        options.inSampleSize = calculateInSampleSize(options.outWidth, options.outHeight, 108, 108)
        val bitmap = android.graphics.BitmapFactory.decodeByteArray(body, 0, body.size, options)
            ?: return null

        // Create circular adaptive icon
        val size = 108
        val scaledBitmap = Bitmap.createScaledBitmap(bitmap, size, size, true)
        val circularBitmap = createBitmap(size, size)
        val canvas = Canvas(circularBitmap)

        val paint = Paint().apply {
            isAntiAlias = true
            shader = android.graphics.BitmapShader(
                scaledBitmap,
                android.graphics.Shader.TileMode.CLAMP,
                android.graphics.Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(size / 2f, size / 2f, size / 2f, paint)

        if (scaledBitmap != bitmap) {
            scaledBitmap.recycle()
        }
        bitmap.recycle()

        return IconCompat.createWithAdaptiveBitmap(circularBitmap)
    }

    /**
     * Removes all dynamic assistant shortcuts.
     */
    fun clearAssistantShortcuts() {
        val manager = shortcutManager ?: return
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return
        
        try {
            manager.removeAllDynamicShortcuts()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun calculateInSampleSize(srcWidth: Int, srcHeight: Int, reqWidth: Int, reqHeight: Int): Int {
        var inSampleSize = 1
        if (srcHeight > reqHeight || srcWidth > reqWidth) {
            var halfHeight = srcHeight / 2
            var halfWidth = srcWidth / 2
            while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }
}
