package me.rerere.rikkahub.ui.pages.weather

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import me.rerere.rikkahub.R
import me.rerere.rikkahub.ui.theme.LocalDarkMode
import me.rerere.rikkahub.weather.*
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.roundToInt

internal val paper: Color @Composable get() = if (LocalDarkMode.current) Color(0xff141414) else MaterialTheme.colorScheme.background
internal val panel: Color @Composable get() = if (LocalDarkMode.current) Color(0xff242424) else MaterialTheme.colorScheme.surfaceContainer
internal val tile: Color @Composable get() = if (LocalDarkMode.current) Color(0xff303030) else MaterialTheme.colorScheme.surfaceContainerHighest
internal val ink: Color @Composable get() = if (LocalDarkMode.current) Color(0xfff6f4ed) else MaterialTheme.colorScheme.onSurface
internal val muted: Color @Composable get() = if (LocalDarkMode.current) Color(0xffc8c7bf) else MaterialTheme.colorScheme.onSurfaceVariant
internal val border: Color @Composable get() = ink.copy(alpha = .12f)
internal val round = RoundedCornerShape(19.dp)

@Composable internal fun WxCard(
    modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, color: Color = panel,
    content: @Composable () -> Unit,
) {
    if (onClick == null) Surface(modifier, shape = round, color = color, contentColor = ink,
        border = BorderStroke(1.dp, border), content = content)
    else Surface(onClick = onClick, modifier = modifier, shape = round, color = color, contentColor = ink,
        border = BorderStroke(1.dp, border), content = content)
}
@Composable internal fun Heading(text: String, modifier: Modifier = Modifier) =
    Text(text, modifier, color = ink, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

@Composable internal fun Hint(text: String, modifier: Modifier = Modifier) =
    Text(text, modifier, color = muted, style = MaterialTheme.typography.bodySmall)

internal fun WeatherKind.label(): Int = when (this) {
    WeatherKind.Clear -> R.string.wx_clear; WeatherKind.MainlyClear -> R.string.wx_mainly_clear
    WeatherKind.PartlyCloudy -> R.string.wx_partly; WeatherKind.Overcast -> R.string.wx_overcast
    WeatherKind.Fog -> R.string.wx_fog; WeatherKind.Drizzle -> R.string.wx_drizzle
    WeatherKind.FreezingRain -> R.string.wx_freezing; WeatherKind.Rain -> R.string.wx_rain_kind
    WeatherKind.Snow -> R.string.wx_snow; WeatherKind.Showers -> R.string.wx_showers
    WeatherKind.SnowShowers -> R.string.wx_snow_showers; WeatherKind.Thunderstorm -> R.string.wx_storm
    WeatherKind.Unknown -> R.string.wx_unknown
}

internal fun WeatherIssue.label(): Int = when (this) {
    WeatherIssue.Network -> R.string.wx_network; WeatherIssue.RateLimited -> R.string.wx_limit
    WeatherIssue.Service -> R.string.wx_service; WeatherIssue.InvalidData -> R.string.wx_invalid
}
internal fun WeatherDetail.label(): Int = when (this) {
    WeatherDetail.Hourly -> R.string.wx_hours; WeatherDetail.FourDays -> R.string.wx_days
    WeatherDetail.Day -> R.string.wx_day; WeatherDetail.Humidity -> R.string.wx_humidity
    WeatherDetail.Wind -> R.string.wx_wind; WeatherDetail.Precipitation -> R.string.wx_precipitation
    WeatherDetail.UV -> R.string.wx_uv; WeatherDetail.Sun -> R.string.wx_sun
    WeatherDetail.Planner -> R.string.wx_planner; WeatherDetail.Irrigation -> R.string.wx_irrigation
    WeatherDetail.Fieldwork -> R.string.wx_fieldwork; WeatherDetail.Crop -> R.string.wx_crop
    WeatherDetail.Soil -> R.string.wx_soil; WeatherDetail.Sources -> R.string.wx_source
}
internal fun uvBand(uv: Double): Int = when (uv.roundToInt()) {
    in 0..2 -> R.string.wx_uv_low; in 3..5 -> R.string.wx_uv_moderate
    in 6..7 -> R.string.wx_uv_high; in 8..10 -> R.string.wx_uv_very_high
    else -> R.string.wx_uv_extreme
}

/** Local vector artwork: no remote icon requests, font substitutions, or bitmap pack. */
@Composable internal fun WeatherGlyph(kind: WeatherKind?, isDay: Boolean?, modifier: Modifier) {
    val neutral = muted
    Canvas(modifier) {
        val s = minOf(size.width / 64f, size.height / 64f)
        withTransform({
            translate((size.width - 64*s) / 2, (size.height - 64*s) / 2)
            scale(s,s,Offset.Zero)
        }) {
            val night = isDay == false
            val cloudy = kind !in setOf(WeatherKind.Clear, WeatherKind.Unknown, null)
            val sun = kind in setOf(WeatherKind.Clear, WeatherKind.MainlyClear, WeatherKind.PartlyCloudy)
            if (kind == null || kind == WeatherKind.Unknown) {
                drawCircle(neutral.copy(alpha=.35f), 19f, Offset(32f,32f), style=Stroke(2.5f))
                drawLine(neutral,Offset(25f,32f),Offset(39f,32f),2.5f, cap=StrokeCap.Round)
            }
            if (sun) {
                val c = if (cloudy) Offset(24f,24f) else Offset(32f,32f)
                if (night) {
                    val moon = Path().apply {
                        moveTo(c.x+5,c.y-13); cubicTo(c.x-21,c.y-14,c.x-20,c.y+18,c.x+4,c.y+15)
                        quadraticTo(c.x+13,c.y+14,c.x+16,c.y+6)
                        cubicTo(c.x,c.y+10,c.x-5,c.y-3,c.x+5,c.y-13); close()
                    }
                    drawPath(moon,Color(0xffe1ddff))
                } else {
                    for (i in 0 until 8) {
                        val a = i*Math.PI/4; val dx = cos(a).toFloat(); val dy = sin(a).toFloat()
                        drawLine(Color(0xffffc434),Offset(c.x+dx*17,c.y+dy*17),Offset(c.x+dx*21,c.y+dy*21),3f,StrokeCap.Round)
                    }
                    drawCircle(Brush.linearGradient(listOf(Color(0xffffe78a),Color(0xffffaa0a)),Offset(c.x-5,c.y-14),Offset(c.x+9,c.y+12)),13f,c)
                }
            }
            if (cloudy) {
                val y = if (sun) 1f else -4f
                val cloud = Path().apply {
                    moveTo(12f,50f+y); cubicTo(1f,48f+y,6f,32f+y,18f,33f+y)
                    cubicTo(19f,18f+y,38f,17f+y,43f,30f+y)
                    cubicTo(57f,27f+y,65f,46f+y,51f,50f+y);close()
                }
                drawPath(cloud,Brush.verticalGradient(listOf(Color(0xfffbfcff),Color(0xffa1adbf)),20f+y,52f+y))
                when (kind) {
                    WeatherKind.Rain, WeatherKind.Drizzle, WeatherKind.FreezingRain, WeatherKind.Showers ->
                        listOf(22f,33f,44f).forEach { x -> drawLine(Color(0xff87d4fa),Offset(x,49f),Offset(x-2f,54f),3f,StrokeCap.Round) }
                    WeatherKind.Snow,WeatherKind.SnowShowers ->
                        listOf(20f,31f,43f).forEach { x -> drawCircle(Color(0xffb1dff5),2f,Offset(x,51f)) }
                    WeatherKind.Fog -> for (i in 0..1) drawLine(neutral,Offset(14f,49f+5*i),Offset(50f,49f+5*i),2f,StrokeCap.Round)
                    WeatherKind.Thunderstorm -> {
                        val bolt=Path().apply {moveTo(33f,41f);lineTo(24f,54f);lineTo(31f,53f);lineTo(28f,61f);lineTo(42f,46f);lineTo(35f,47f);close()}
                        drawPath(bolt,Color(0xffffcd44))
                    }
                    else -> Unit
                }
            }
        }
    }
}
@Composable internal fun DaylightArc(fraction: Float?, modifier: Modifier) {
    val tint = muted
    Canvas(modifier) {
        val w=size.width; val h=size.height; val r=3.dp.toPx()
        if (w < 2*r || h <= 2*r) return@Canvas
        val y=h-r
        val arc=Path().apply { moveTo(r,y); quadraticTo(w/2,-h*.42f,w-r,y) }
        drawPath(arc,tint,style=Stroke(1.2.dp.toPx(), pathEffect=PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(),3.dp.toPx()))))
        drawCircle(tint,r,Offset(r,y));drawCircle(tint,r,Offset(w-r,y))
        fraction?.let { f ->
            val x=r+(w-2*r)*f; val top=(1-f)*(1-f)*y+2*(1-f)*f*(-h*.42f)+f*f*y
            drawCircle(Color(0xffffc734),4.5.dp.toPx(),Offset(x,top))
        }
    }
}
