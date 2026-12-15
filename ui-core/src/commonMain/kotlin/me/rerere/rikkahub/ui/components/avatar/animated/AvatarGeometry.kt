package me.rerere.rikkahub.ui.components.avatar.animated

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import kotlin.math.PI
import kotlin.math.pow

fun markToRadians(deg: Double): Double = deg * PI / 180.0

fun markToDegrees(rad: Double): Double = rad * 180.0 / PI

fun markPow(a: Double, b: Double): Double = a.pow(b)

fun markRound(value: Double): Long = kotlin.math.round(value).toLong()

fun markRound(value: Float): Int = kotlin.math.round(value).toInt()

fun markArrayCopy(src: FloatArray, srcPos: Int, dest: FloatArray, destPos: Int, length: Int) {
    src.copyInto(dest, destPos, srcPos, srcPos + length)
}

/**
 * Platform path operations for the soft-3D mark.
 * Android keeps android.graphics. iOS uses Skia.
 */
expect class MarkContourMeasure() {
    fun setPath(path: Path, forceClosed: Boolean)
    val length: Float
    fun getPosTan(distance: Float, pos: FloatArray)
    fun nextContour(): Boolean
}

/** setScale then preTranslate, matching MarkShapes view-box fitting. */
expect fun markFitViewBox(path: Path, scale: Float, preTranslateX: Float, preTranslateY: Float): Path

/** Copy, setScale, then postTranslate. */
expect fun markScalePostTranslate(
    path: Path,
    scaleX: Float,
    scaleY: Float,
    translateX: Float,
    translateY: Float,
): Path

/** Round-joined stroke of [strokeWidth], returned as a fill path. */
expect fun markStrokeFill(path: Path, strokeWidth: Float): Path

/** In-place scale about a pivot. */
expect fun markScaleAbout(path: Path, scaleX: Float, scaleY: Float, cx: Float, cy: Float)

/** In-place clockwise rotation in degrees about a pivot. */
expect fun markRotateAbout(path: Path, degrees: Float, cx: Float, cy: Float)

expect class MarkBodyRegion(path: Path, scale: Float) {
    val center: Offset
    fun contains(x: Float, y: Float): Boolean
}

expect fun markParseCssColor(hex: String): Int

expect fun markColorToHsl(argb: Int, out: FloatArray)

expect fun markHslToArgb(hsl: FloatArray): Int

expect fun markHourOfDay(nowMs: Long): Int

expect fun markNowMillis(): Long

@Composable
expect fun rememberAvatarPackReader(): (String) -> String

data class AvatarWindowInfo(val key: Int, val widthPx: Float, val heightPx: Float)

@Composable
expect fun rememberAvatarWindow(): AvatarWindowInfo

/** Reentrant on Android. Callers must not nest locks on Kotlin/Native. */
expect class MarkLock() {
    fun <T> withLock(action: () -> T): T
}

/** Printf subset (`%s`, `%d`, `%.Nf`) for debug strings. Drawing does not use it. */
fun String.markFormat(vararg args: Any?): String {
    val out = StringBuilder()
    var index = 0
    var argIndex = 0
    while (index < length) {
        val percent = indexOf('%', index)
        if (percent < 0) {
            out.append(substring(index))
            break
        }
        out.append(substring(index, percent))
        if (percent + 1 < length && this[percent + 1] == '%') {
            out.append('%')
            index = percent + 2
            continue
        }
        var end = percent + 1
        while (end < length && this[end] !in "sdf") end++
        if (end >= length) {
            out.append(substring(percent))
            break
        }
        val value = args.getOrNull(argIndex++)
        out.append(
            when (this[end]) {
                's' -> value?.toString() ?: "null"
                'd' -> ((value as? Number)?.toLong() ?: 0L).toString()
                'f' -> formatFixed(value, substring(percent + 1, end))
                else -> value?.toString() ?: ""
            },
        )
        index = end + 1
    }
    return out.toString()
}

private fun formatFixed(value: Any?, flags: String): String {
    val number = (value as? Number)?.toDouble() ?: return value?.toString() ?: "null"
    val precision = flags.substringAfter('.', "").toIntOrNull() ?: 6
    val negative = number < 0.0
    val factor = markPow(10.0, precision.toDouble()).toLong().coerceAtLeast(1L)
    val rounded = markRound(kotlin.math.abs(number) * factor)
    val whole = rounded / factor
    val text = if (precision == 0) {
        whole.toString()
    } else {
        val frac = (rounded % factor).toString().padStart(precision, '0')
        "$whole.$frac"
    }
    return if (negative && whole == 0L && rounded == 0L) text else if (negative) "-$text" else text
}
