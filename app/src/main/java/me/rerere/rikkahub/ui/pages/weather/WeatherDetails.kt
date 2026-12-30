package me.rerere.rikkahub.ui.pages.weather

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import me.rerere.rikkahub.R
import me.rerere.rikkahub.weather.*
import java.time.Duration
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

private const val cropSource = "https://www.icar.gov.in/sites/default/files/Circulars/India_BRICS_Agriculture_Report.pdf#page=6"
@Composable private fun SourceButton(text:String,url:String) {
    val uri=LocalUriHandler.current
    var failed by remember { mutableStateOf(false) }
    TextButton(onClick={failed=runCatching {uri.openUri(url)}.isFailure}){Text(text)}
    if(failed) Hint(stringResource(R.string.wx_source_failed))
}

@Composable internal fun WeatherDetails(
    detail:WeatherDetail,index:Int,state:ForecastUi,hours:Int,setHours:(Int)->Unit,locale:Locale,use24:Boolean,
    choose:()->Unit,open:(WeatherDetail,Int)->Unit,
) {
    val data=state.snapshot?.report
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal=14.dp,vertical=8.dp),
        verticalArrangement=Arrangement.spacedBy(10.dp)){
        when(detail) {
            WeatherDetail.Soil -> {
                DetailCard(stringResource(R.string.wx_not_connected),stringResource(R.string.wx_soil_body))
                return@Column
            }
            WeatherDetail.Sources -> {
                DetailCard(stringResource(R.string.wx_about),stringResource(R.string.wx_source_body))
                WxCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp)) {
                        SourceButton("Open-Meteo",WeatherEndpoints.SOURCE)
                        SourceButton("GeoNames",WeatherEndpoints.PLACES_SOURCE)
                        SourceButton(stringResource(R.string.wx_license),WeatherEndpoints.LICENSE)
                        SourceButton(stringResource(R.string.wx_crop_source),cropSource)
                    }
                }
                return@Column
            }
            WeatherDetail.Crop -> {
                var season by rememberSaveable { mutableIntStateOf(0) }
                val names=listOf(R.string.wx_kharif,R.string.wx_rabi,R.string.wx_zaid)
                val notes=listOf(R.string.wx_kharif_text,R.string.wx_rabi_text,R.string.wx_zaid_text)
                WxCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(15.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
                        Hint(stringResource(R.string.wx_crop_note))
                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                            names.forEachIndexed { i,n -> FilterChip(selected=season==i,onClick={season=i},label={Text(stringResource(n))}) }
                        }
                        Heading(stringResource(names[season]))
                        Text(stringResource(notes[season]),color=ink,style=MaterialTheme.typography.bodyMedium)
                        SourceButton(stringResource(R.string.wx_crop_source),cropSource)
                    }
                }
                return@Column
            }
            else -> Unit
        }
        state.place?.let { Heading(displayWeatherPlace(it, locale.language)) }
        WeatherStatus(state,choose)
        if(data==null) {
            FilledTonalButton(onClick=choose){Text(stringResource(if(state.place==null) R.string.wx_choose else R.string.wx_change))}
            return@Column
        }
        Hint(stringResource(R.string.wx_local_time, data.zone.id))
        val days=data.days
        val next=data.upcomingHours(24)
        val tf=DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
        val now=data.now
        when(detail) {
            WeatherDetail.Hourly -> {
                RangeMenu(hours,setHours)
                val period=data.upcomingHours(hours)
                if(period.isEmpty()) Hint(stringResource(R.string.wx_missing_data))
                period.forEach { h ->
                    HourRow(h,locale,use24,measure(h.temperatureC,"°C",locale,0),
                        stringResource(R.string.wx_rain)+" "+measure(h.precipitationMm," mm",locale)+" · "+
                        stringResource(R.string.wx_wind)+" "+measure(h.windKmh," km/h",locale,0))
                }
            }
            WeatherDetail.FourDays,WeatherDetail.Planner,WeatherDetail.Irrigation -> {
                if(detail==WeatherDetail.Planner) Hint(stringResource(R.string.wx_plan_note))
                if(detail==WeatherDetail.Irrigation){Hint(stringResource(R.string.wx_irrigation_note));Hint(stringResource(R.string.wx_rain_note))}
                if(days.isEmpty()) Hint(stringResource(R.string.wx_missing_data))
                days.forEachIndexed { i,d ->
                    WxCard(Modifier.fillMaxWidth(),{open(WeatherDetail.Day,i)}) {
                        Row(Modifier.padding(13.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
                            WeatherGlyph(d.condition,true,Modifier.size(40.dp))
                            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){
                                Heading(d.date.format(tf)); Hint(stringResource(d.condition.label())+" · "+highLow(d,locale))
                                Hint(stringResource(R.string.wx_precipitation)+": "+measure(d.precipitationSumMm," mm",locale)+" · "+measure(d.precipitationChancePercent?.toDouble(),"%",locale,0))
                            }
                        }
                    }
                }
            }
            WeatherDetail.Day -> {
                val d=days.getOrNull(index)
                if(d==null) Hint(stringResource(R.string.wx_missing_data))
                else WxCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(15.dp),verticalArrangement=Arrangement.spacedBy(7.dp)){
                        WeatherGlyph(d.condition,true,Modifier.size(52.dp)); Heading(d.date.format(tf)); Hint(stringResource(d.condition.label()))
                        PairLine(R.string.wx_highlow,highLow(d,locale)); PairLine(R.string.wx_precipitation,measure(d.precipitationSumMm," mm",locale))
                        PairLine(R.string.wx_chance,measure(d.precipitationChancePercent?.toDouble(),"%",locale,0))
                        PairLine(R.string.wx_peak_uv,number(d.maxUv,locale)); PairLine(R.string.wx_rise,timeLabel(d.sunrise,locale,use24))
                        PairLine(R.string.wx_set,timeLabel(d.sunset,locale,use24))
                    }
                }
            }
            WeatherDetail.Humidity,WeatherDetail.Wind,WeatherDetail.Precipitation,WeatherDetail.UV,WeatherDetail.Fieldwork -> {
                val note=when(detail){
                    WeatherDetail.Humidity -> R.string.wx_rh_note; WeatherDetail.Wind -> R.string.wx_wind_note
                    WeatherDetail.Precipitation -> R.string.wx_rain_note; WeatherDetail.UV -> R.string.wx_uv_note
                    else -> R.string.wx_field_note
                }
                Hint(stringResource(note))
                if(detail!=WeatherDetail.Fieldwork) {
                    val cur=when(detail){
                        WeatherDetail.Humidity->measure(now.humidityPercent?.toDouble(),"%",locale,0)
                        WeatherDetail.Wind->measure(now.windKmh," km/h",locale)
                        WeatherDetail.Precipitation->measure(now.precipitationMm," mm",locale)
                        else->number(forecastAtHour(data)?.uvIndex,locale)
                    }
                    DetailCard(stringResource(if(detail==WeatherDetail.UV) R.string.wx_instant_uv else R.string.wx_current),cur+
                        " · "+stringResource(R.string.wx_data_time,timeLabel(now.time,locale,use24)))
                }
                if(next.isEmpty()) Hint(stringResource(R.string.wx_missing_data))
                next.forEach { h ->
                    val value=when(detail){
                        WeatherDetail.Humidity->measure(h.humidityPercent?.toDouble(),"%",locale,0)
                        WeatherDetail.Wind,WeatherDetail.Fieldwork->measure(h.windKmh," km/h",locale)
                        WeatherDetail.Precipitation->measure(h.precipitationMm," mm",locale)
                        else -> number(h.uvIndex,locale)
                    }
                    val extra=when(detail){
                        WeatherDetail.Fieldwork -> stringResource(R.string.wx_precipitation)+" "+measure(h.precipitationMm," mm",locale)
                        WeatherDetail.Precipitation -> stringResource(R.string.wx_chance)+" "+measure(h.precipitationChancePercent?.toDouble(),"%",locale,0)
                        else -> stringResource(h.condition.label())
                    }
                    HourRow(h,locale,use24,value,extra)
                }
            }
            WeatherDetail.Sun -> {
                val daylight = homeDaylight(data, rememberDaylightNow())
                Hint(stringResource(R.string.wx_sun_note))
                if(days.isEmpty()) Hint(stringResource(R.string.wx_missing_data))
                for(d in days){
                    WxCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(5.dp)){
                            Heading(d.date.format(tf)); DaylightArc(daylight.position.takeIf { d.sunrise != null && d.sunrise == daylight.sunrise && d.sunset == daylight.sunset },Modifier.fillMaxWidth().height(40.dp))
                            PairLine(R.string.wx_rise,timeLabel(d.sunrise,locale,use24));PairLine(R.string.wx_set,timeLabel(d.sunset,locale,use24))
                            val rise=d.sunrise;val set=d.sunset
                            if(rise!=null && set!=null && set>rise){
                                val elapsed=Duration.between(rise.atZone(data.zone),set.atZone(data.zone)).toMinutes()
                                PairLine(R.string.wx_daylight,stringResource(R.string.wx_duration,elapsed/60,elapsed%60))
                            }
                        }
                    }
                }
            }
            else -> Unit
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable private fun PairLine(label:Int,value:String) {
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
        Text(stringResource(label),Modifier.weight(1f),style=MaterialTheme.typography.bodyMedium,color=muted)
        Text(value,style=MaterialTheme.typography.bodyMedium,color=ink,fontWeight=FontWeight.SemiBold)
    }
}
@Composable private fun DetailCard(title:String,body:String) {
    WxCard(Modifier.fillMaxWidth()) {Column(Modifier.padding(15.dp),verticalArrangement=Arrangement.spacedBy(7.dp)){
        Heading(title);Text(body,style=MaterialTheme.typography.bodyMedium,color=muted)
    }}
}
@Composable private fun HourRow(h:WeatherHour,locale:Locale,use24:Boolean,value:String,extra:String){
    WxCard(Modifier.fillMaxWidth()){
        Row(Modifier.padding(12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
            WeatherGlyph(h.condition,h.isDay,Modifier.size(31.dp))
            Column(Modifier.weight(1f)){
                Heading(h.time.toLocalDate().format(DateTimeFormatter.ofPattern("EEE d",locale))+" · "+timeLabel(h.time,locale,use24))
                Hint(extra)
            }
            Text(value,color=ink,style=MaterialTheme.typography.titleSmall)
        }
    }
}
