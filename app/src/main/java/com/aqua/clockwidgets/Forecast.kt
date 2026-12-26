package com.aqua.clockwidgets

import java.time.*
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.*

@Serializable data class Place(val id:String,val name:String,val lat:Double,val lon:Double) {
    fun valid() = id.matches(Regex("[a-zA-Z0-9_-]{1,48}")) && lat in -90.0..90.0 && lon in -180.0..180.0 &&
        name.isNotBlank() && name.length<=120 && name.none(Char::isISOControl)
}
@Serializable data class Point(
    val time:Long, val temp:Double?, val code:Int?, val day:Boolean?,
    val rain:Int?=null,val wet:Double?=null,val wind:Double?=null,val humidity:Int?=null,
    val uv:Double?=null,val feel:Double?=null,val direction:Int?=null,val gust:Double?=null,
    val pressure:Double?=null,val clouds:Int?=null,val visibility:Double?=null,val dew:Double?=null,
)
@Serializable data class Outlook(val date:String,val low:Double?,val high:Double?,val code:Int?,
    val rain:Int?,val wet:Double?,val uv:Double?,val wind:Double?,val rise:Long?,val set:Long?,val light:Double?)
@Serializable data class Air(val aqi:Int?,val fine:Double?,val coarse:Double?,val ozone:Double?)
@Serializable data class Forecast(val place:Place,val fetched:Long,val zone:String,val current:Point,
    val hours:List<Point>,val days:List<Outlook>,val air:Air?) {
    fun at(t:Long) = Instant.ofEpochSecond(t).atZone(ZoneId.of(zone))
    fun clock(t:Long?) = t?.let { at(it).format(DateTimeFormatter.ofPattern("HH:mm",Locale.ROOT)) } ?: "—"
    fun upcoming(now:Long) = hours.filter { it.time<=now+72*3600 && it.time+3600>now }.take(72)
    fun daily(now:Long) = days.filter { it.date>=at(now).toLocalDate().toString() }
    fun stale(now:Long) = now-fetched !in 0L..5400L || now-current.time !in -900L..7200L
}

fun Double?.unit(suffix:String, multiplier:Double=1.0) = this?.let { "${(it*multiplier).roundToInt()}$suffix" } ?: "—"
fun Double?.temp(us:Boolean) = this?.let { if(us) it*1.8+32 else it }.unit("°")
fun Double?.speed(us:Boolean) = if(us) unit(" mph",.621371) else unit(" km/h")
fun Double?.water(us:Boolean) = this?.let { String.format(Locale.ROOT,if(us)"%.2f in" else "%.1f mm", if(us) it/25.4 else it) } ?: "—"
fun Int?.percent() = this?.let { "$it%" } ?: "—"

interface WeatherSource {
    fun search(query:String,language:String):List<Place>
    fun load(place:Place):Forecast
}

object WeatherJson {
    private fun JsonObject.value(key:String,i:Int=-1):Double? {
        val v=if(i<0) get(key) else get(key)?.jsonArray?.getOrNull(i)
        return v?.jsonPrimitive?.doubleOrNull?.takeIf { it.isFinite() && kotlin.math.abs(it)<1e11 }
    }
    private fun JsonObject.point(i:Int = -1):Point {
        fun v(key:String) = value(key,i)
        return Point(requireNotNull(v("time")).toLong(),v("temperature_2m"),v("weather_code")?.toInt(),
            v("is_day")?.let { it>0 },v("precipitation_probability")?.toInt(),v("precipitation"),
            v("wind_speed_10m"),v("relative_humidity_2m")?.toInt(),v("uv_index"),v("apparent_temperature"),
            v("wind_direction_10m")?.toInt(),v("wind_gusts_10m"),v("surface_pressure"),v("cloud_cover")?.toInt(),
            v("visibility"),v("dew_point_2m"))
    }
    fun places(raw:String) = Json.parseToJsonElement(raw).jsonObject["results"]?.jsonArray.orEmpty().take(8).mapNotNull {
        val row=it.jsonObject
        val name=listOf("name","admin1","country_code").mapNotNull { key -> row[key]?.jsonPrimitive?.contentOrNull }
            .distinct().joinToString(", ")
        Place("geo"+(row["id"]?.jsonPrimitive?.longOrNull ?: return@mapNotNull null),name,
            row.value("latitude") ?: return@mapNotNull null,row.value("longitude") ?: return@mapNotNull null).takeIf { p -> p.valid() }
    }
    fun air(raw:String):Air {
        val row=Json.parseToJsonElement(raw).jsonObject.getValue("current").jsonObject
        return Air(row.value("us_aqi")?.toInt(),row.value("pm2_5"),row.value("pm10"),row.value("ozone"))
    }
    fun parse(raw:String,place:Place,now:Long,air:Air?=null):Forecast {
        val data=Json.parseToJsonElement(raw).jsonObject
        val zone=ZoneId.of(data.getValue("timezone").jsonPrimitive.content)
        val fixed=ZoneOffset.ofTotalSeconds(data.value("utc_offset_seconds")?.toInt() ?: zone.rules.getOffset(Instant.ofEpochSecond(now)).totalSeconds)
        val current=data.getValue("current").jsonObject.point()
        require(current.temp!=null && current.temp in -110.0..75.0 && current.time-now in -86400L..3600L)
        val hourly=data.getValue("hourly").jsonObject
        val hours=hourly.getValue("time").jsonArray.indices.take(384).map { hourly.point(it) }
        val daily=data.getValue("daily").jsonObject
        val days=daily.getValue("time").jsonArray.indices.take(14).map { i ->
            fun v(key:String) = daily.value(key,i)
            val date=Instant.ofEpochSecond(requireNotNull(v("time")).toLong()).atOffset(fixed).toLocalDate()
            Outlook(date.toString(),v("temperature_2m_min"),v("temperature_2m_max"),v("weather_code")?.toInt(),
                v("precipitation_probability_max")?.toInt(),v("precipitation_sum"),v("uv_index_max"),
                v("wind_speed_10m_max"),v("sunrise")?.toLong(),v("sunset")?.toLong(),v("daylight_duration"))
        }
        require(hours.isNotEmpty() && days.isNotEmpty() && hours.zipWithNext().all { it.first.time<it.second.time })
        return Forecast(place,now,zone.id,current,hours,days,air)
    }
}
