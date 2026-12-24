package me.rerere.rikkahub.ui.pages.security

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

val AppLockBackspaceIcon: ImageVector = ImageVector.Builder(
    name = "AppLockBackspace",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f
).apply {
    path(
        stroke = SolidColor(Color(0xFF0F172A)),
        strokeLineWidth = 1.5f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round
    ) {
        moveTo(12f, 9.75f)
        lineTo(14.25f, 12f)
        moveTo(14.25f, 12f)
        lineTo(16.5f, 14.25f)
        moveTo(14.25f, 12f)
        lineTo(16.5f, 9.75f)
        moveTo(14.25f, 12f)
        lineTo(12f, 14.25f)
        moveTo(9.42051f, 19.1705f)
        lineTo(3.04551f, 12.7955f)
        curveTo(2.60617f, 12.3562f, 2.60617f, 11.6438f, 3.04551f, 11.2045f)
        lineTo(9.42051f, 4.82951f)
        curveTo(9.63149f, 4.61853f, 9.91764f, 4.5f, 10.216f, 4.5f)
        lineTo(19.5f, 4.5f)
        curveTo(20.7427f, 4.5f, 21.75f, 5.50736f, 21.75f, 6.75f)
        verticalLineTo(17.25f)
        curveTo(21.75f, 18.4926f, 20.7427f, 19.5f, 19.5f, 19.5f)
        horizontalLineTo(10.216f)
        curveTo(9.91764f, 19.5f, 9.63149f, 19.3815f, 9.42051f, 19.1705f)
        close()
    }
}.build()

val AppLockFingerprintIcon: ImageVector = ImageVector.Builder(
    name = "AppLockFingerprint",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 960f,
    viewportHeight = 960f
).apply {
    path(fill = SolidColor(Color(0xFF000000))) {
        moveTo(481f, 179f)
        quadToRelative(106f, 0f, 200f, 45.5f)
        reflectiveQuadTo(838f, 356f)
        quadToRelative(7f, 9f, 4.5f, 16f)
        reflectiveQuadToRelative(-8.5f, 12f)
        reflectiveQuadToRelative(-14f, 4.5f)
        reflectiveQuadToRelative(-14f, -8.5f)
        quadToRelative(-55f, -78f, -141.5f, -119.5f)
        reflectiveQuadTo(481f, 219f)
        reflectiveQuadToRelative(-182f, 41.5f)
        reflectiveQuadTo(158f, 380f)
        quadToRelative(-6f, 9f, -14f, 10f)
        reflectiveQuadToRelative(-14f, -4f)
        quadToRelative(-7f, -5f, -8.5f, -12.5f)
        reflectiveQuadTo(126f, 358f)
        quadToRelative(62f, -85f, 155.5f, -132f)
        reflectiveQuadTo(481f, 179f)
        moveToRelative(0f, 94f)
        quadToRelative(135f, 0f, 232f, 90f)
        reflectiveQuadToRelative(97f, 223f)
        quadToRelative(0f, 50f, -35.5f, 83.5f)
        reflectiveQuadTo(688f, 703f)
        reflectiveQuadToRelative(-87.5f, -33.5f)
        reflectiveQuadTo(564f, 586f)
        quadToRelative(0f, -33f, -24.5f, -55.5f)
        reflectiveQuadTo(481f, 508f)
        reflectiveQuadToRelative(-58.5f, 22.5f)
        reflectiveQuadTo(398f, 586f)
        quadToRelative(0f, 97f, 57.5f, 162f)
        reflectiveQuadTo(604f, 839f)
        quadToRelative(9f, 3f, 12f, 10f)
        reflectiveQuadToRelative(1f, 15f)
        quadToRelative(-2f, 7f, -8f, 12f)
        reflectiveQuadToRelative(-15f, 3f)
        quadToRelative(-104f, -26f, -170f, -103.5f)
        reflectiveQuadTo(358f, 586f)
        quadToRelative(0f, -50f, 36f, -84f)
        reflectiveQuadToRelative(87f, -34f)
        reflectiveQuadToRelative(87f, 34f)
        reflectiveQuadToRelative(36f, 84f)
        quadToRelative(0f, 33f, 25f, 55.5f)
        reflectiveQuadToRelative(59f, 22.5f)
        reflectiveQuadToRelative(58f, -22.5f)
        reflectiveQuadToRelative(24f, -55.5f)
        quadToRelative(0f, -116f, -85f, -195f)
        reflectiveQuadToRelative(-203f, -79f)
        reflectiveQuadToRelative(-203f, 79f)
        reflectiveQuadToRelative(-85f, 194f)
        quadToRelative(0f, 24f, 4.5f, 60f)
        reflectiveQuadToRelative(21.5f, 84f)
        quadToRelative(3f, 9f, -0.5f, 16f)
        reflectiveQuadTo(208f, 755f)
        reflectiveQuadToRelative(-15.5f, -0.5f)
        reflectiveQuadTo(182f, 743f)
        quadToRelative(-15f, -39f, -21.5f, -77.5f)
        reflectiveQuadTo(154f, 586f)
        quadToRelative(0f, -133f, 96.5f, -223f)
        reflectiveQuadTo(481f, 273f)
        moveToRelative(0f, -192f)
        quadToRelative(64f, 0f, 125f, 15.5f)
        reflectiveQuadTo(724f, 141f)
        quadToRelative(9f, 5f, 10.5f, 12f)
        reflectiveQuadToRelative(-1.5f, 14f)
        reflectiveQuadToRelative(-10f, 11f)
        reflectiveQuadToRelative(-17f, -1f)
        quadToRelative(-53f, -27f, -109.5f, -41.5f)
        reflectiveQuadTo(481f, 121f)
        quadToRelative(-58f, 0f, -114f, 13.5f)
        reflectiveQuadTo(260f, 177f)
        quadToRelative(-8f, 5f, -16f, 2.5f)
        reflectiveQuadTo(232f, 169f)
        reflectiveQuadToRelative(-2f, -14.5f)
        reflectiveQuadToRelative(10f, -11.5f)
        quadToRelative(56f, -30f, 117f, -46f)
        reflectiveQuadToRelative(124f, -16f)
        moveToRelative(0f, 289f)
        quadToRelative(93f, 0f, 160f, 62.5f)
        reflectiveQuadTo(708f, 586f)
        quadToRelative(0f, 9f, -5.5f, 14.5f)
        reflectiveQuadTo(688f, 606f)
        quadToRelative(-8f, 0f, -14f, -5.5f)
        reflectiveQuadToRelative(-6f, -14.5f)
        quadToRelative(0f, -75f, -55.5f, -125.5f)
        reflectiveQuadTo(481f, 410f)
        reflectiveQuadToRelative(-130.5f, 50.5f)
        reflectiveQuadTo(296f, 586f)
        quadToRelative(0f, 81f, 28f, 137.5f)
        reflectiveQuadTo(406f, 837f)
        quadToRelative(6f, 6f, 6f, 14f)
        reflectiveQuadToRelative(-6f, 14f)
        reflectiveQuadToRelative(-14f, 6f)
        reflectiveQuadToRelative(-14f, -6f)
        quadToRelative(-59f, -62f, -90.5f, -126.5f)
        reflectiveQuadTo(256f, 586f)
        quadToRelative(0f, -91f, 66f, -153.5f)
        reflectiveQuadTo(481f, 370f)
        moveToRelative(-1f, 196f)
        quadToRelative(9f, 0f, 14.5f, 6f)
        reflectiveQuadToRelative(5.5f, 14f)
        quadToRelative(0f, 75f, 54f, 123f)
        reflectiveQuadToRelative(126f, 48f)
        quadToRelative(6f, 0f, 17f, -1f)
        reflectiveQuadToRelative(23f, -3f)
        quadToRelative(9f, -2f, 15.5f, 2.5f)
        reflectiveQuadTo(744f, 769f)
        quadToRelative(2f, 8f, -3f, 14f)
        reflectiveQuadToRelative(-13f, 8f)
        quadToRelative(-18f, 5f, -31.5f, 5.5f)
        reflectiveQuadToRelative(-16.5f, 0.5f)
        quadToRelative(-89f, 0f, -154.5f, -60f)
        reflectiveQuadTo(460f, 586f)
        quadToRelative(0f, -8f, 5.5f, -14f)
        reflectiveQuadToRelative(14.5f, -6f)
    }
}.build()

val AppLockTimerIcon: ImageVector = ImageVector.Builder(
    name = "AppLockTimer",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 960f,
    viewportHeight = 960f
).apply {
    path(fill = SolidColor(Color(0xFF000000))) {
        moveTo(360f, 120f)
        verticalLineToRelative(-80f)
        horizontalLineToRelative(240f)
        verticalLineToRelative(80f)
        close()
        moveToRelative(80f, 440f)
        horizontalLineToRelative(80f)
        verticalLineToRelative(-240f)
        horizontalLineToRelative(-80f)
        close()
        moveToRelative(40f, 320f)
        quadToRelative(-74f, 0f, -139.5f, -28.5f)
        reflectiveQuadTo(226f, 774f)
        reflectiveQuadToRelative(-77.5f, -114.5f)
        reflectiveQuadTo(120f, 520f)
        reflectiveQuadToRelative(28.5f, -139.5f)
        reflectiveQuadTo(226f, 266f)
        reflectiveQuadToRelative(114.5f, -77.5f)
        reflectiveQuadTo(480f, 160f)
        quadToRelative(62f, 0f, 119f, 20f)
        reflectiveQuadToRelative(107f, 58f)
        lineToRelative(56f, -56f)
        lineToRelative(56f, 56f)
        lineToRelative(-56f, 56f)
        quadToRelative(38f, 50f, 58f, 107f)
        reflectiveQuadToRelative(20f, 119f)
        quadToRelative(0f, 74f, -28.5f, 139.5f)
        reflectiveQuadTo(734f, 774f)
        reflectiveQuadToRelative(-114.5f, 77.5f)
        reflectiveQuadTo(480f, 880f)
        moveToRelative(0f, -80f)
        quadToRelative(116f, 0f, 198f, -82f)
        reflectiveQuadToRelative(82f, -198f)
        reflectiveQuadToRelative(-82f, -198f)
        reflectiveQuadToRelative(-198f, -82f)
        reflectiveQuadToRelative(-198f, 82f)
        reflectiveQuadToRelative(-82f, 198f)
        reflectiveQuadToRelative(82f, 198f)
        reflectiveQuadToRelative(198f, 82f)
        moveToRelative(0f, -280f)
    }
}.build()
