@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package me.rerere.rikkahub.ui.components.avatar.animated

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.asSkiaPath
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.useContents
import kotlinx.cinterop.usePinned
import org.jetbrains.skia.IRect
import org.jetbrains.skia.Matrix33
import org.jetbrains.skia.Path as SkPath
import org.jetbrains.skia.PathMeasure as SkPathMeasure
import org.jetbrains.skia.Region
import platform.Foundation.NSBundle
import platform.Foundation.NSData
import platform.Foundation.NSDate
import platform.Foundation.dataWithContentsOfFile
import platform.Foundation.timeIntervalSince1970
import platform.posix.memcpy
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

actual class MarkLock actual constructor() {
    private val lock = platform.Foundation.NSRecursiveLock()

    actual fun <T> withLock(action: () -> T): T {
        lock.lock()
        try {
            return action()
        } finally {
            lock.unlock()
        }
    }
}

actual class MarkContourMeasure actual constructor() {
    private var measure = SkPathMeasure(SkPath(), false, 1f)

    actual fun setPath(path: Path, forceClosed: Boolean) {
        measure = SkPathMeasure(path.asSkiaPath(), forceClosed, 1f)
    }

    actual val length: Float
        get() = measure.length

    actual fun getPosTan(distance: Float, pos: FloatArray) {
        val point = measure.getPosition(distance)
        if (point != null && pos.size >= 2) {
            pos[0] = point.x
            pos[1] = point.y
        }
    }

    actual fun nextContour(): Boolean = measure.nextContour()
}

private fun scaleThenTranslate(scaleX: Float, scaleY: Float, tx: Float, ty: Float, pre: Boolean): Matrix33 {
    val scale = Matrix33.makeScale(scaleX, scaleY)
    val translate = Matrix33.makeTranslate(tx, ty)
    return if (pre) scale.makeConcat(translate) else translate.makeConcat(scale)
}

private fun transformedCopy(path: Path, matrix: Matrix33): Path {
    val copy = SkPath()
    copy.addPath(path.asSkiaPath())
    copy.transform(matrix, copy, false)
    return copy.asComposePath()
}

actual fun markFitViewBox(path: Path, scale: Float, preTranslateX: Float, preTranslateY: Float): Path {
    val skia = path.asSkiaPath()
    skia.transform(scaleThenTranslate(scale, scale, preTranslateX, preTranslateY, pre = true), skia, false)
    return path
}

actual fun markScalePostTranslate(
    path: Path,
    scaleX: Float,
    scaleY: Float,
    translateX: Float,
    translateY: Float,
): Path = transformedCopy(path, scaleThenTranslate(scaleX, scaleY, translateX, translateY, pre = false))

actual fun markStrokeFill(path: Path, strokeWidth: Float): Path {
    val radius = strokeWidth / 2f
    if (radius <= 0f) return Path()
    val measure = MarkContourMeasure()
    measure.setPath(path, false)
    val out = Path()
    val pos = FloatArray(2)
    do {
        val len = measure.length
        if (len <= 0f) continue
        val steps = (len / 2f).toInt().coerceIn(12, 480)
        val points = ArrayList<Offset>(steps)
        for (i in 0 until steps) {
            measure.getPosTan(len * i / steps, pos)
            points += Offset(pos[0], pos[1])
        }
        val outer = offsetClosed(points, radius)
        val inner = offsetClosed(points, -radius)
        if (outer.size < 3) continue
        out.addPath(
            Path().apply {
                moveTo(outer[0].x, outer[0].y)
                for (i in 1 until outer.size) lineTo(outer[i].x, outer[i].y)
                close()
                if (inner.size >= 3) {
                    moveTo(inner[0].x, inner[0].y)
                    for (i in 1 until inner.size) lineTo(inner[i].x, inner[i].y)
                    close()
                }
            },
        )
    } while (measure.nextContour())
    return out
}

private fun offsetClosed(points: List<Offset>, radius: Float): List<Offset> {
    val n = points.size
    if (n < 3) return emptyList()
    val out = ArrayList<Offset>(n)
    for (i in points.indices) {
        val prev = points[(i + n - 1) % n]
        val cur = points[i]
        val next = points[(i + 1) % n]
        val n1 = unitNormal(prev, cur)
        val n2 = unitNormal(cur, next)
        val a1 = atan2(n1.y, n1.x)
        var sweep = atan2(n2.y, n2.x) - a1
        if (sweep > PI) sweep -= (2f * PI).toFloat()
        if (sweep < -PI) sweep += (2f * PI).toFloat()
        val arcSteps = (kotlin.math.abs(sweep) / 0.45f).toInt().coerceIn(1, 6)
        for (step in 0..arcSteps) {
            val angle = a1 + sweep * step / arcSteps
            out += Offset(cur.x + cos(angle) * radius, cur.y + sin(angle) * radius)
        }
    }
    return out
}

private fun unitNormal(a: Offset, b: Offset): Offset {
    val dx = b.x - a.x
    val dy = b.y - a.y
    val len = kotlin.math.hypot(dx, dy).coerceAtLeast(1e-4f)
    return Offset(-dy / len, dx / len)
}

actual fun markScaleAbout(path: Path, scaleX: Float, scaleY: Float, cx: Float, cy: Float) {
    val matrix = Matrix33.makeTranslate(cx, cy)
        .makeConcat(Matrix33.makeScale(scaleX, scaleY))
        .makeConcat(Matrix33.makeTranslate(-cx, -cy))
    val skia = path.asSkiaPath()
    skia.transform(matrix, skia, false)
}

actual fun markRotateAbout(path: Path, degrees: Float, cx: Float, cy: Float) {
    val skia = path.asSkiaPath()
    skia.transform(Matrix33.makeRotate(degrees, cx, cy), skia, false)
}

actual class MarkBodyRegion actual constructor(path: Path, private val scale: Float) {
    private val region = Region()
    actual val center: Offset

    init {
        val bounds = path.getBounds()
        center = bounds.center
        val scaled = SkPath()
        scaled.addPath(path.asSkiaPath())
        scaled.transform(Matrix33.makeScale(scale), scaled, false)
        val box = scaled.asComposePath().getBounds()
        val clip = Region()
        clip.setRect(
            IRect.makeLTRB(
                box.left.toInt() - 2,
                box.top.toInt() - 2,
                box.right.toInt() + 2,
                box.bottom.toInt() + 2,
            ),
        )
        region.setPath(scaled, clip)
    }

    actual fun contains(x: Float, y: Float): Boolean =
        region.contains((x * scale).toInt(), (y * scale).toInt())
}

actual fun markParseCssColor(hex: String): Int {
    val raw = hex.removePrefix("#")
    val expanded = when (raw.length) {
        3 -> raw.map { "$it$it" }.joinToString("")
        4 -> raw.map { "$it$it" }.joinToString("")
        else -> raw
    }
    val value = expanded.toLong(16)
    return when (expanded.length) {
        6 -> (0xFF000000L or value).toInt()
        8 -> value.toInt()
        else -> throw IllegalArgumentException(hex)
    }
}

actual fun markColorToHsl(argb: Int, out: FloatArray) {
    val r = ((argb shr 16) and 0xFF) / 255f
    val g = ((argb shr 8) and 0xFF) / 255f
    val b = (argb and 0xFF) / 255f
    val max = maxOf(r, g, b)
    val min = minOf(r, g, b)
    val l = (max + min) / 2f
    val d = max - min
    val s = if (d == 0f) 0f else d / (1f - kotlin.math.abs(2f * l - 1f))
    val h = when {
        d == 0f -> 0f
        max == r -> ((g - b) / d).mod(6f)
        max == g -> (b - r) / d + 2f
        else -> (r - g) / d + 4f
    } * 60f
    out[0] = if (h < 0f) h + 360f else h
    out[1] = s
    out[2] = l
}

actual fun markHslToArgb(hsl: FloatArray): Int {
    val h = hsl[0]
    val s = hsl[1]
    val l = hsl[2]
    val c = (1f - kotlin.math.abs(2f * l - 1f)) * s
    val hp = h / 60f
    val x = c * (1f - kotlin.math.abs(hp.mod(2f) - 1f))
    val (r1, g1, b1) = when {
        hp < 1f -> Triple(c, x, 0f)
        hp < 2f -> Triple(x, c, 0f)
        hp < 3f -> Triple(0f, c, x)
        hp < 4f -> Triple(0f, x, c)
        hp < 5f -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }
    val m = l - c / 2f
    fun ch(v: Float) = ((v + m) * 255f).roundToInt().coerceIn(0, 255)
    return (0xFF shl 24) or (ch(r1) shl 16) or (ch(g1) shl 8) or ch(b1)
}

actual fun markHourOfDay(nowMs: Long): Int {
    val date = NSDate(timeIntervalSinceReferenceDate = nowMs / 1000.0 - 978307200.0)
    val hour = platform.Foundation.NSCalendar.currentCalendar.component(
        platform.Foundation.NSCalendarUnitHour,
        date,
    )
    return hour.toInt()
}

actual fun markNowMillis(): Long = (NSDate().timeIntervalSince1970 * 1000.0).toLong()

@Composable
actual fun rememberAvatarPackReader(): (String) -> String = { name ->
    val file = name.substringAfterLast('/')
    val root = NSBundle.mainBundle.resourcePath
    val bytes = root?.let { readBundleFile("$it/catalog/avatar/$file") }
    bytes?.decodeToString() ?: error("Missing avatar asset $file")
}

@Composable
actual fun rememberAvatarWindow(): AvatarWindowInfo {
    val bounds = platform.UIKit.UIScreen.mainScreen.bounds
    return AvatarWindowInfo(
        key = 1,
        widthPx = bounds.useContents { size.width.toFloat() },
        heightPx = bounds.useContents { size.height.toFloat() },
    )
}

private fun readBundleFile(path: String): ByteArray? {
    val data = NSData.dataWithContentsOfFile(path) ?: return null
    if (data.length == 0uL) return ByteArray(0)
    return ByteArray(data.length.toInt()).also { bytes ->
        bytes.usePinned { pinned ->
            memcpy(pinned.addressOf(0), data.bytes, data.length)
        }
    }
}
