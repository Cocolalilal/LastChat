package me.rerere.rikkahub.ui.components.avatar.animated

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.graphics.ColorUtils

actual class MarkContourMeasure actual constructor() {
    private val measure = android.graphics.PathMeasure()

    actual fun setPath(path: Path, forceClosed: Boolean) {
        measure.setPath(path.asAndroidPath(), forceClosed)
    }

    actual val length: Float
        get() = measure.length

    actual fun getPosTan(distance: Float, pos: FloatArray) {
        measure.getPosTan(distance, pos, null)
    }

    actual fun nextContour(): Boolean = measure.nextContour()
}

actual fun markFitViewBox(path: Path, scale: Float, preTranslateX: Float, preTranslateY: Float): Path {
    val androidPath = path.asAndroidPath()
    val matrix = android.graphics.Matrix()
    matrix.setScale(scale, scale)
    matrix.preTranslate(preTranslateX, preTranslateY)
    androidPath.transform(matrix)
    return androidPath.asComposePath()
}

actual fun markScalePostTranslate(
    path: Path,
    scaleX: Float,
    scaleY: Float,
    translateX: Float,
    translateY: Float,
): Path {
    val m = android.graphics.Matrix().apply {
        setScale(scaleX, scaleY)
        postTranslate(translateX, translateY)
    }
    val out = android.graphics.Path(path.asAndroidPath())
    out.transform(m)
    return out.asComposePath()
}

actual fun markStrokeFill(path: Path, strokeWidth: Float): Path {
    val paint = android.graphics.Paint().apply {
        style = android.graphics.Paint.Style.STROKE
        this.strokeWidth = strokeWidth
        strokeJoin = android.graphics.Paint.Join.ROUND
        strokeCap = android.graphics.Paint.Cap.ROUND
    }
    val stroked = android.graphics.Path()
    paint.getFillPath(path.asAndroidPath(), stroked)
    return stroked.asComposePath()
}

actual fun markScaleAbout(path: Path, scaleX: Float, scaleY: Float, cx: Float, cy: Float) {
    path.asAndroidPath().transform(android.graphics.Matrix().apply { setScale(scaleX, scaleY, cx, cy) })
}

actual fun markRotateAbout(path: Path, degrees: Float, cx: Float, cy: Float) {
    path.asAndroidPath().transform(android.graphics.Matrix().apply { setRotate(degrees, cx, cy) })
}

actual class MarkBodyRegion actual constructor(path: Path, private val scale: Float) {
    private val region = android.graphics.Region()
    actual val center: Offset

    init {
        val bb = android.graphics.RectF()
        path.asAndroidPath().computeBounds(bb, true)
        center = Offset(bb.centerX(), bb.centerY())
        val scaled = android.graphics.Path(path.asAndroidPath())
        val matrix = android.graphics.Matrix().apply { setScale(scale, scale) }
        scaled.transform(matrix)
        val bounds = android.graphics.RectF()
        scaled.computeBounds(bounds, true)
        region.setPath(
            scaled,
            android.graphics.Region(
                bounds.left.toInt() - 2,
                bounds.top.toInt() - 2,
                bounds.right.toInt() + 2,
                bounds.bottom.toInt() + 2,
            ),
        )
    }

    actual fun contains(x: Float, y: Float): Boolean =
        region.contains((x * scale).toInt(), (y * scale).toInt())
}

actual fun markParseCssColor(hex: String): Int = android.graphics.Color.parseColor(hex)

actual fun markColorToHsl(argb: Int, out: FloatArray) {
    ColorUtils.colorToHSL(argb, out)
}

actual fun markHslToArgb(hsl: FloatArray): Int = ColorUtils.HSLToColor(hsl)

actual fun markHourOfDay(nowMs: Long): Int =
    java.util.Calendar.getInstance().apply { timeInMillis = nowMs }.get(java.util.Calendar.HOUR_OF_DAY)

actual fun markNowMillis(): Long = System.currentTimeMillis()

@Composable
actual fun rememberAvatarPackReader(): (String) -> String {
    val context = LocalContext.current.applicationContext
    return { name ->
        context.assets.open(name).bufferedReader().use { it.readText() }
    }
}

@Composable
actual fun rememberAvatarWindow(): AvatarWindowInfo {
    val view = LocalView.current.rootView
    return AvatarWindowInfo(
        key = System.identityHashCode(view),
        widthPx = view.width.toFloat(),
        heightPx = view.height.toFloat(),
    )
}

actual class MarkLock actual constructor() {
    actual fun <T> withLock(action: () -> T): T = kotlin.synchronized(this, action)
}

fun AvatarPackData.ensureLoaded(context: Context) {
    ensureLoaded { name ->
        context.applicationContext.assets.open(name).bufferedReader().use { it.readText() }
    }
}
