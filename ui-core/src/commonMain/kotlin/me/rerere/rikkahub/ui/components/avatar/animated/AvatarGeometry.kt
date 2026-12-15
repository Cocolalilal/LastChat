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
