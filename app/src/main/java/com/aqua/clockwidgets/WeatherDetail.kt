package com.aqua.clockwidgets

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment as Align
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import java.time.*
import java.time.format.DateTimeFormatter

fun skyLabel(code:Int?,vi:Boolean,night:Boolean=false):String = when(code) {
    0 -> if(night) if(vi)"Đêm quang" else "Clear night" else if(vi)"Trời quang" else "Clear"
    1,2 -> if(vi)"Ít mây" else "Partly cloudy"
    3 -> if(vi)"Nhiều mây" else "Overcast"
    45,48 -> if(vi)"Sương mù" else "Fog"
    in 51..57 -> if(vi)"Mưa phùn" else "Drizzle"
    65,67,82 -> if(vi)"Mưa to" else "Heavy rain"
    in 61..67,80,81 -> if(vi)"Mưa" else "Rain"
    in 71..77,85,86 -> if(vi)"Tuyết" else "Snow"
    in 95..99 -> if(vi)"Dông" else "Thunderstorm"
    else -> "—"
}

@Composable
private fun Properties(rows:List<Pair<String,String>>) {
    Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainer,
        RoundedCornerShape(24.dp)).padding(16.dp),verticalArrangement=Arrangement.spacedBy(9.dp)) {
        for ((k,v) in rows) if(v!="—") Row {
            Text(k,Modifier.weight(1f),color=MaterialTheme.colorScheme.onSurfaceVariant)
            Text(v)
        }
    }
}

@Composable
fun ForecastDetail(f:Forecast,s:WeatherPrefs,now:Long) {
    val locale=localLanguage()
    val vi=locale.language=="vi"
    val us=s.imperial
    val p=f.current
    val daily=f.daily(now)
    val hourly=f.upcoming(now)
    val labels=names(R.string.wx_chart,R.string.wx_rain,R.string.wx_wind,R.string.wx_humidity,R.string.wx_hour_uv)
    val fmt=DateTimeFormatter.ofPattern("EEE d MMM",locale)
    var metric by rememberSaveable { mutableIntStateOf(0) }
    var n by rememberSaveable { mutableIntStateOf(24) }
    var days by rememberSaveable { mutableIntStateOf(7) }
    var index by rememberSaveable(f.fetched) { mutableIntStateOf(0) }
    var dIndex by rememberSaveable(f.fetched) { mutableIntStateOf(0) }
    val slots=hourly.take(n)
    val selected=slots.getOrNull(index) ?: slots.firstOrNull()
    val detail=daily.getOrNull(dIndex) ?: daily.firstOrNull()
    fun value(h:Point) = when(metric){
        1 -> h.rain?.toDouble()
        2 -> h.wind
        3 -> h.humidity?.toDouble()
        4 -> h.uv
        else -> h.temp
    }
    val values=slots.mapNotNull(::value)
    val min=values.minOrNull() ?: 0.0
    val max=values.maxOrNull() ?: 0.0
    val color=MaterialTheme.colorScheme.primary
    if(slots.isNotEmpty()) {
        Heading(R.string.wx_hours) { Pick(listOf("24 h","48 h","72 h"),n/24-1) { n=(it+1)*24;index=0 } }
        Row(Modifier.horizontalScroll(rememberScrollState())) { Pick(labels,metric) { metric=it } }
        LazyRow(horizontalArrangement=Arrangement.spacedBy(2.dp)) {
            itemsIndexed(slots,key={_,h->h.time}) { i,h ->
                val reading=when(metric) {
                    1 -> h.rain.percent()
                    2 -> h.wind.speed(us)
                    3 -> h.humidity.percent()
                    4 -> h.uv.unit("")
                    else -> h.temp.temp(us)
                }
                Column(Modifier.width(79.dp).background(if(h==selected) MaterialTheme.colorScheme.secondaryContainer
                    else MaterialTheme.colorScheme.surfaceContainerLow,RoundedCornerShape(18.dp))
                    .clickable { index=i }.padding(vertical=10.dp),horizontalAlignment=Align.CenterHorizontally) {
                    Text(f.clock(h.time),style=MaterialTheme.typography.labelMedium)
                    Text(reading,style=MaterialTheme.typography.titleMedium)
                    Canvas(Modifier.fillMaxWidth().height(66.dp)) {
                        fun y(j:Int):Float? = slots.getOrNull(j)?.let(::value)?.let {
                            size.height*(.88f-.73f*((it-min)/(max-min).coerceAtLeast(1.0)).toFloat())
                        }
                        val mid=y(i) ?: return@Canvas
                        val half=size.width/2
                        val a=((y(i-1) ?: mid)+mid)/2
                        val b=((y(i+1) ?: mid)+mid)/2
                        val path=Path().apply {
                            moveTo(0f,a); quadraticTo(half*.6f,mid,half,mid)
                            quadraticTo(half*1.4f,mid,size.width,b)
                        }
                        drawPath(path,color,style=Stroke(2.dp.toPx()))
                        path.lineTo(size.width,size.height);path.lineTo(0f,size.height);path.close()
                        drawPath(path,Brush.verticalGradient(listOf(color.copy(alpha=.32f),color.copy(alpha=.03f))))
                        drawCircle(color,3.dp.toPx(),Offset(half,mid))
                    }
                    WeatherGlyph(h.code,h.day!=false,s.icons,32)
                    Text(h.rain.percent(),style=MaterialTheme.typography.labelMedium)
                    val rain=(h.rain ?: 0)/100f
                    Canvas(Modifier.width(42.dp).height(4.dp)) { drawRect(color,size=Size(size.width*rain,size.height)) }
                    daily.firstOrNull { day -> listOfNotNull(day.rise,day.set).any { it in h.time until h.time+3600 } }?.let { day ->
                        val up=day.rise?.let { it in h.time until h.time+3600 }==true
                        Text(if(up) "↑ "+f.clock(day.rise) else "↓ "+f.clock(day.set))
                    }
                }
            }
        }
    }
    val h=selected ?: p
    Text(if(selected!=null) f.at(h.time).format(DateTimeFormatter.ofPattern("EEE d MMM · HH:mm XXX",locale))+
        " · "+skyLabel(h.code,vi,h.day==false) else stringResource(R.string.wx_time)+" "+f.clock(p.time))
    Properties(listOf(
        stringResource(R.string.wx_feel) to h.feel.temp(us),stringResource(R.string.wx_rain) to h.wet.water(us),
        stringResource(R.string.wx_wind) to (h.wind.speed(us)+"  "+h.direction?.let { "$it°" }.orEmpty()),
        stringResource(R.string.wx_gust) to h.gust.speed(us),stringResource(R.string.wx_humidity) to h.humidity.percent(),
        stringResource(R.string.wx_pressure) to h.pressure.unit(" hPa"),stringResource(R.string.wx_cloud) to h.clouds.percent(),
        stringResource(R.string.wx_dew) to h.dew.temp(us),stringResource(R.string.wx_vis) to h.visibility.unit(" m"),
        "UV" to h.uv.unit("")))
    if(detail!=null) {
        Heading(R.string.wx_days) { Pick(listOf("7","10","14"),listOf(7,10,14).indexOf(days)) { days=listOf(7,10,14)[it];dIndex=0 } }
        val lo=daily.mapNotNull{it.low}.minOrNull() ?: 0.0
        val range=((daily.mapNotNull{it.high}.maxOrNull() ?: lo)-lo).coerceAtLeast(1.0)
        daily.take(days).forEachIndexed { i,d ->
            Row(Modifier.fillMaxWidth().background(if(d==detail) MaterialTheme.colorScheme.secondaryContainer
                else MaterialTheme.colorScheme.surfaceContainerLow,RoundedCornerShape(16.dp))
                .clickable { dIndex=i }.heightIn(min=52.dp).padding(horizontal=10.dp),
                verticalAlignment=Align.CenterVertically,horizontalArrangement=Arrangement.spacedBy(7.dp)) {
                Text(LocalDate.parse(d.date).format(fmt),Modifier.weight(1.4f),style=MaterialTheme.typography.labelMedium)
                WeatherGlyph(d.code,true,s.icons,28)
                Text(d.rain.percent(),style=MaterialTheme.typography.labelSmall)
                Text(d.low.temp(us))
                Canvas(Modifier.weight(1f).height(8.dp)) {
                    if(d.low!=null && d.high!=null) drawRoundRect(color,
                        Offset(((d.low-lo)/range).toFloat()*size.width,0f),
                        Size(((d.high-d.low)/range).toFloat().coerceAtLeast(.02f)*size.width,size.height),
                        androidx.compose.ui.geometry.CornerRadius(size.height))
                }
                Text(d.high.temp(us))
            }
        }
        Text(detail.date+"  ·  "+skyLabel(detail.code,vi))
        Properties(listOf(stringResource(R.string.wx_sun) to (f.clock(detail.rise)+" · "+f.clock(detail.set)),
            stringResource(R.string.wx_light) to detail.light.unit(" min",1.0/60),
            stringResource(R.string.wx_rain) to detail.wet.water(us),
            stringResource(R.string.wx_wind) to detail.wind.speed(us),"UV" to detail.uv.unit("")))
    }
    f.air?.let { air ->
        Heading(R.string.wx_air)
        Properties(listOf("US AQI" to (air.aqi?.toString() ?: "—"),"PM2.5" to air.fine.unit(" µg/m³"),
            "PM10" to air.coarse.unit(" µg/m³"),"O₃" to air.ozone.unit(" µg/m³")))
    }
}

@Composable
fun WeatherGlyph(code:Int?,day:Boolean,family:Int,dpSize:Int) {
    Text(skyLabel(code,localLanguage().language=="vi",!day),style=MaterialTheme.typography.labelSmall)
}
