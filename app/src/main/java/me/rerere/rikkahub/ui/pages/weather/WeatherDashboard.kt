package me.rerere.rikkahub.ui.pages.weather

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.rerere.rikkahub.R
import me.rerere.rikkahub.ui.motion.LocalMotionPolicy
import me.rerere.rikkahub.ui.theme.LocalDarkMode
import me.rerere.rikkahub.weather.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable internal fun ForecastDashboard(
    state: ForecastUi, hours:Int, setHours:(Int)->Unit, locale:Locale, use24:Boolean,
    choose:()->Unit, refresh:()->Unit, open:(WeatherDetail,Int)->Unit,
) {
    val data=state.snapshot?.report
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal=12.dp),
        verticalArrangement=Arrangement.spacedBy(10.dp)) {
        Column(Modifier.padding(start=9.dp,top=5.dp,bottom=1.dp)) {
            Text(stringResource(R.string.wx_brand),style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold,color=ink)
            Text(stringResource(R.string.wx_tagline),style=MaterialTheme.typography.bodyMedium,color=muted)
        }
        WxCard {
            Column(Modifier.fillMaxWidth().padding(14.dp),verticalArrangement=Arrangement.spacedBy(9.dp)) {
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                    Column(Modifier.weight(1.55f),verticalArrangement=Arrangement.spacedBy(5.dp)) {
                        Surface(onClick=choose,color=tile,shape=RoundedCornerShape(22.dp)) {
                            Row(Modifier.heightIn(min=44.dp).padding(horizontal=9.dp),verticalAlignment=Alignment.CenterVertically,
                                horizontalArrangement=Arrangement.spacedBy(4.dp)){
                                Icon(Icons.Rounded.LocationOn,null,Modifier.size(16.dp),tint=ink)
                                Text(state.place?.let { listOf(it.name,it.region).filter(String::isNotBlank).distinct().joinToString(", ") }
                                    ?:stringResource(R.string.wx_choose),Modifier.weight(1f,fill=false),maxLines=2,overflow=TextOverflow.Ellipsis,
                                    style=MaterialTheme.typography.labelLarge,color=ink)
                                Icon(Icons.Rounded.KeyboardArrowDown,null,Modifier.size(16.dp),tint=muted)
                            }
                        }
                        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(2.dp)) {
                            Text(if (data!=null) measure(data.now.temperatureC,"°C",locale,0) else "—",
                                color=ink,fontSize=37.sp,lineHeight=43.sp,fontWeight=FontWeight.Bold)
                            WeatherGlyph(data?.now?.condition,data?.now?.isDay,Modifier.size(43.dp))
                        }
                        Text(stringResource(data?.now?.condition?.label()?:R.string.wx_no_live),
                            color=ink,style=MaterialTheme.typography.titleSmall)
                    }
                    Image(painterResource(R.drawable.weather_namaste),null,
                        Modifier.weight(1f).heightIn(max=134.dp).aspectRatio(.84f),
                        contentScale=ContentScale.Fit,alignment=Alignment.BottomCenter)
                }
                HorizontalDivider(color=border)
                val first= data?.let(::forecastAtHour)
                val uv=first?.uvIndex
                val metrics=listOf(
                    Triple(WeatherDetail.Humidity,Icons.Rounded.Opacity,measure(data?.now?.humidityPercent?.toDouble(),"%",locale,0)),
                    Triple(WeatherDetail.Wind,Icons.Rounded.Air,measure(data?.now?.windKmh," km/h",locale,0)),
                    Triple(WeatherDetail.Precipitation,Icons.Rounded.Umbrella,measure(data?.now?.precipitationMm," mm",locale)),
                    Triple(WeatherDetail.UV,Icons.Rounded.WbSunny,if(uv!=null) number(uv,locale) + " · " + stringResource(uvBand(uv)) else "—")
                )
                BoxWithConstraints {
                    val columns=if(maxWidth < 280.dp || LocalDensity.current.fontScale>1.25f) 2 else 4
                    Column { metrics.chunked(columns).forEach { group ->
                        Row(Modifier.fillMaxWidth()) {
                            group.forEach { (detail,icon,value) ->
                                Column(Modifier.weight(1f).clickable(role=Role.Button){open(detail,0)}.heightIn(min=54.dp)
                                    .padding(horizontal=4.dp,vertical=4.dp),verticalArrangement=Arrangement.spacedBy(1.dp)) {
                                    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(3.dp)) {
                                        Icon(icon,null,Modifier.size(14.dp),tint=muted)
                                        Text(stringResource(if(detail==WeatherDetail.Precipitation) R.string.wx_rain else detail.label()),
                                            style=MaterialTheme.typography.labelSmall,color=muted)
                                    }
                                    Text(value,color=ink,style=MaterialTheme.typography.bodySmall,fontWeight=FontWeight.SemiBold)
                                }
                            }
                        }
                    } }
                }
                HorizontalDivider(color=border)
                val day=data?.days?.firstOrNull { it.date==data.now.time.toLocalDate() }
                Row(Modifier.fillMaxWidth().clickable(role=Role.Button){open(WeatherDetail.Sun,0)}.heightIn(min=52.dp),
                    verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                    Column { Hint(stringResource(R.string.wx_rise));Text(timeLabel(day?.sunrise,locale,use24),color=ink,style=MaterialTheme.typography.titleSmall) }
                    DaylightArc(daylightPosition(data?.now?.time,day?.sunrise,day?.sunset),Modifier.weight(1f).height(30.dp))
                    Column(horizontalAlignment=Alignment.End) { Hint(stringResource(R.string.wx_set));Text(timeLabel(day?.sunset,locale,use24),color=ink,style=MaterialTheme.typography.titleSmall) }
                }
                WeatherStatus(state,choose,refresh)
            }
        }
        WxCard {
            Column(Modifier.fillMaxWidth().padding(13.dp),verticalArrangement=Arrangement.spacedBy(7.dp)) {
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                    Heading(stringResource(R.string.wx_hours),Modifier.weight(1f).clickable(role=Role.Button){open(WeatherDetail.Hourly,0)}.padding(vertical=8.dp))
                    RangeMenu(hours,setHours)
                }
                val points=summaryPoints(data?.upcomingHours(hours).orEmpty(),if (LocalDensity.current.fontScale>1.25f) 4 else 6)
                Box(Modifier.fillMaxWidth().clickable(role=Role.Button){open(WeatherDetail.Hourly,0)}) {
                    if (points.isEmpty()) Hint(stringResource(if(data==null) R.string.wx_no_live else R.string.wx_missing_data),Modifier.padding(vertical=14.dp))
                    else HourChart(points,locale,use24)
                }
            }
        }
        WxCard {
            Column(Modifier.fillMaxWidth().padding(13.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                SectionLink(stringResource(R.string.wx_days)){open(WeatherDetail.FourDays,0)}
                val days=data?.days.orEmpty()
                if(days.isEmpty()) Hint(stringResource(if(data==null) R.string.wx_no_live else R.string.wx_missing_data))
                else {
                    val cols=if(LocalDensity.current.fontScale>1.25f) 2 else 4
                    days.take(4).withIndex().toList().chunked(cols).forEach { row ->
                        Row(Modifier.fillMaxWidth()){
                            row.forEach { (idx,d) ->
                                Column(Modifier.weight(1f).clickable(role=Role.Button){open(WeatherDetail.Day,idx)}.padding(vertical=4.dp),
                                    horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(4.dp)) {
                                    Text(dayLabel(d.date,data!!.now.time.toLocalDate(),locale),style=MaterialTheme.typography.labelMedium,color=ink)
                                    WeatherGlyph(d.condition,true,Modifier.size(33.dp))
                                    Text(highLow(d,locale),fontWeight=FontWeight.SemiBold,color=ink,style=MaterialTheme.typography.bodySmall,textAlign=TextAlign.Center)
                                    Hint(measure(d.precipitationSumMm," mm",locale))
                                }
                            }
                            repeat(cols-row.size){Spacer(Modifier.weight(1f))}
                        }
                    }
                }
            }
        }
        WxCard {
            Column(Modifier.padding(10.dp),verticalArrangement=Arrangement.spacedBy(7.dp)) {
                Heading(stringResource(R.string.wx_tools),Modifier.padding(4.dp))
                val tools=listOf(
                    Tool(WeatherDetail.Planner,R.string.wx_planner_short,Icons.Rounded.CalendarToday,Color(0xffccb4f4)),
                    Tool(WeatherDetail.Irrigation,R.string.wx_irrigation_short,Icons.Rounded.WaterDrop,Color(0xff8bcce9)),
                    Tool(WeatherDetail.Fieldwork,R.string.wx_fieldwork_short,Icons.Rounded.Air,Color(0xff9ddde0)),
                    Tool(WeatherDetail.Crop,R.string.wx_crop_short,Icons.Rounded.Grass,Color(0xffa1dc86))
                )
                BoxWithConstraints {
                    val cols=if(maxWidth<275.dp||LocalDensity.current.fontScale>1.25f) 1 else 2
                    Column(verticalArrangement=Arrangement.spacedBy(7.dp)) {
                        tools.chunked(cols).forEach { pair ->
                            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min),horizontalArrangement=Arrangement.spacedBy(7.dp)){
                                pair.forEach { tool ->
                                    WxCard(Modifier.weight(1f).fillMaxHeight(),{open(tool.detail,0)},tile) {
                                        Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
                                            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                                                Icon(tool.icon,null,Modifier.size(23.dp),tint=if(LocalDarkMode.current) tool.tint else MaterialTheme.colorScheme.primary)
                                                Spacer(Modifier.weight(1f))
                                                Icon(Icons.Rounded.KeyboardArrowRight,null,Modifier.size(16.dp),tint=muted)
                                            }
                                            Text(stringResource(tool.detail.label()),color=ink,fontWeight=FontWeight.Bold,style=MaterialTheme.typography.bodyMedium)
                                            Hint(stringResource(tool.desc))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                WxCard(Modifier.fillMaxWidth(),{open(WeatherDetail.Soil,0)},tile) {
                    Row(Modifier.padding(12.dp),horizontalArrangement=Arrangement.spacedBy(10.dp),verticalAlignment=Alignment.CenterVertically){
                        Icon(Icons.Rounded.Sensors,null,Modifier.size(26.dp),tint=muted)
                        Column(Modifier.weight(1f)){Text(stringResource(R.string.wx_soil),color=ink,fontWeight=FontWeight.SemiBold);Hint(stringResource(R.string.wx_not_connected))}
                        Icon(Icons.Rounded.KeyboardArrowRight,null,Modifier.size(18.dp),tint=muted)
                    }
                }
            }
        }
        WxCard(Modifier.fillMaxWidth(),{open(WeatherDetail.FourDays,0)}) {
            Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
                Heading(stringResource(R.string.wx_summary))
                if(data?.days.isNullOrEmpty()) Hint(stringResource(R.string.wx_summary_empty))
                else for (d in data!!.days.take(4)) Hint(dayLabel(d.date,data.now.time.toLocalDate(),locale)+" · "+highLow(d,locale)+" · "+measure(d.precipitationSumMm," mm",locale))
            }
        }
        TextButton(onClick={open(WeatherDetail.Sources,0)},modifier=Modifier.fillMaxWidth()){Text(stringResource(R.string.wx_about),textAlign=TextAlign.Center)}
        Spacer(Modifier.height(8.dp))
    }
}
private data class Tool(val detail:WeatherDetail,val desc:Int,val icon:ImageVector,val tint:Color)
@Composable internal fun dayLabel(date:LocalDate,today:LocalDate,locale:Locale)=when(date) {
    today -> stringResource(R.string.wx_today)
    today.plusDays(1) -> stringResource(R.string.wx_tomorrow)
    else -> date.format(DateTimeFormatter.ofPattern("EEE d",locale))
}
internal fun highLow(d:WeatherDay,locale:Locale) = measure(d.maxC,"°",locale,0)+" / "+measure(d.minC,"°",locale,0)

@Composable internal fun SectionLink(title:String,action:()->Unit){
    Row(Modifier.fillMaxWidth().clickable(role=Role.Button,onClick=action).heightIn(min=44.dp),
        verticalAlignment=Alignment.CenterVertically){Heading(title,Modifier.weight(1f));Icon(Icons.Rounded.KeyboardArrowRight,null,Modifier.size(19.dp),tint=muted)}
}
@Composable internal fun RangeMenu(hours:Int,onRange:(Int)->Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick={expanded=true},contentPadding=PaddingValues(horizontal=9.dp,vertical=4.dp)){
            Text(stringResource(R.string.wx_range,hours),style=MaterialTheme.typography.labelMedium,color=ink)
            Icon(Icons.Rounded.KeyboardArrowDown,null,Modifier.size(15.dp),tint=muted)
        }
        DropdownMenu(expanded,{expanded=false}) { listOf(12,24).forEach { count ->
            DropdownMenuItem(text={Text(stringResource(R.string.wx_range,count))},onClick={expanded=false;onRange(count)})
        } }
    }
}

@Composable private fun HourChart(points:List<WeatherHour>,locale:Locale,use24:Boolean) {
    if(points.isEmpty()) return
    val fg=ink; val reduce=LocalMotionPolicy.current.reduceMotion
    var drawn by remember(points) { mutableStateOf(false) }; LaunchedEffect(points){drawn=true}
    val reveal by animateFloatAsState(if(drawn || reduce) 1f else 0f, tween(if(reduce) 0 else 280),label="forecast_line")
    val degrees=points.map{it.temperatureC}; val min=degrees.filterNotNull().minOrNull()?:0.0; val max=degrees.filterNotNull().maxOrNull()?:min
    Column(verticalArrangement=Arrangement.spacedBy(3.dp)){
        Row(Modifier.fillMaxWidth()){
            points.forEach { p -> Text(measure(p.temperatureC,"°",locale,0),Modifier.weight(1f),color=ink,textAlign=TextAlign.Center,style=MaterialTheme.typography.labelLarge) }
        }
        Canvas(Modifier.fillMaxWidth().height(26.dp)){
            val step=size.width/points.size
            fun xy(i:Int,v:Double):Offset {
                val y=if(max==min) .5f else ((max-v)/(max-min)).toFloat()
                return Offset((i+.5f)*step,size.height*(.16f+.68f*y))
            }
            degrees.forEachIndexed { idx,v -> if(v!=null){
                val c=xy(idx,v)
                degrees.getOrNull(idx-1)?.let { p -> val before=xy(idx-1,p)
                    drawLine(fg.copy(alpha=.75f*reveal),before,c,1.5.dp.toPx(),StrokeCap.Round) }
                drawCircle(fg.copy(alpha=reveal),2.6.dp.toPx(),c)
            } }
        }
        Row(Modifier.fillMaxWidth()){
            points.forEach { p -> Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally){
                WeatherGlyph(p.condition,p.isDay,Modifier.size(23.dp)); Hint(timeLabel(p.time,locale,use24))
            } }
        }
    }
}
