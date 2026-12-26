package com.aqua.clockwidgets

import android.content.Context
import androidx.core.content.edit
import java.io.IOException
import java.net.URL
import java.net.URLEncoder
import java.time.Instant
import javax.net.ssl.HttpsURLConnection
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

class WeatherHttp(val status:Int): IOException()
class Meteo(private val request:(String)->String = ::readWeather) : WeatherSource {
    override fun search(query:String,language:String) = WeatherJson.places(request(
        "https://geocoding-api.open-meteo.com/v1/search?name="+URLEncoder.encode(query.trim(),"UTF-8")+
            "&count=8&language="+if(language=="vi") "vi" else "en"))
    override fun load(place:Place):Forecast {
        require(place.valid())
        val coords="latitude=${place.lat}&longitude=${place.lon}"
        val base="temperature_2m,weather_code,is_day,precipitation,wind_speed_10m,relative_humidity_2m,apparent_temperature,wind_direction_10m,wind_gusts_10m,surface_pressure,cloud_cover"
        val daily="temperature_2m_min,temperature_2m_max,weather_code,precipitation_probability_max,precipitation_sum,uv_index_max,wind_speed_10m_max,sunrise,sunset,daylight_duration"
        val raw=request("https://api.open-meteo.com/v1/forecast?$coords&timezone=auto&timeformat=unixtime&forecast_days=14&current=$base&hourly=$base,uv_index,visibility,dew_point_2m,precipitation_probability&daily=$daily")
        val air=runCatching { WeatherJson.air(request("https://air-quality-api.open-meteo.com/v1/air-quality?$coords&current=us_aqi,pm2_5,pm10,ozone")) }.getOrNull()
        return WeatherJson.parse(raw,place,Instant.now().epochSecond,air)
    }
}

private fun readWeather(url:String):String {
    val conn=URL(url).openConnection() as HttpsURLConnection
    return try {
        conn.instanceFollowRedirects=false
        conn.connectTimeout=8000
        conn.readTimeout=12000
        conn.setRequestProperty("User-Agent","AquaClockWidgets/1.0 (github.com/anhtuan1402/AquaClockWidgets)")
        val status=conn.responseCode
        if(status!=200) throw WeatherHttp(status)
        conn.inputStream.use { it.readDocumentBytes().decodeToString(throwOnInvalidSequence=true) }
    } finally { conn.disconnect() }
}

@Serializable data class WeatherPrefs(
    val enabled:Boolean=false, val cities:List<Place> = emptyList(), val active:String="",
    val refresh:Int=60, val imperial:Boolean=false, val theme:Int=0, val icons:Int=0,
) {
    fun place(id:String="") = cities.firstOrNull { it.id==id.ifEmpty { active } }
}
private val weatherCodec=Json { ignoreUnknownKeys=true }
class WeatherStore(private val app:AquaApp,private val provider:WeatherSource=Meteo()) {
    private val disk=app.getSharedPreferences("aqua_forecast",Context.MODE_PRIVATE)
    val settings=MutableStateFlow(runCatching { weatherCodec.decodeFromString<WeatherPrefs>(disk.getString("prefs","")!!) }.getOrDefault(WeatherPrefs()))
    val revision=MutableStateFlow(0L)
    private val lock=Mutex()
    private val cache=java.util.concurrent.ConcurrentHashMap<String,Forecast>()
    @Synchronized fun save(next:WeatherPrefs) {
        require(next.cities.size<=8 && next.cities.all { it.valid() })
        disk.edit {
            (settings.value.cities - next.cities.toSet()).forEach { cache.remove(it.id);remove(it.id) }
            if(!next.enabled) { cache.clear();clear() }
            putString("prefs",weatherCodec.encodeToString(next))
        }
        settings.value=next
        revision.value++
        app.refreshAll()
    }
    @Synchronized fun cached(id:String=""):Forecast? {
        val s=settings.value
        if(!s.enabled) return null
        val place=s.place(id) ?: return null
        return cache[place.id] ?: runCatching {
            weatherCodec.decodeFromString<Forecast>(disk.getString(place.id,null) ?: return null)
                .takeIf { it.place==place }?.also { cache[place.id]=it }
        }.getOrNull()
    }
    suspend fun search(q:String,lang:String) = withContext(Dispatchers.IO) {
        require(settings.value.enabled && q.trim().length in 2..80)
        provider.search(q,lang)
    }
    suspend fun refresh(id:String="",manual:Boolean=false) = withContext(Dispatchers.IO) {
        lock.withLock {
            val prefs=settings.value
            val p=prefs.place(id) ?: return@withLock
            if(!prefs.enabled) return@withLock
            val now=Instant.now().epochSecond
            val age=now-(cached(p.id)?.fetched ?: 0L)
            if(age in 0L until (if(manual) 30L else (prefs.refresh*60L-90L).coerceAtLeast(30L))) return@withLock
            if(disk.getLong("retry",0)>now) throw WeatherHttp(429)
            val f=try { provider.load(p) } catch(e:WeatherHttp) {
                if(e.status==429 && settings.value.enabled) disk.edit { putLong("retry",now+3600) }
                throw e
            }
            val encoded=weatherCodec.encodeToString(f)
            synchronized(this@WeatherStore) {
                if(settings.value.enabled && p in settings.value.cities) {
                    cache[p.id]=f
                    disk.edit { putString(p.id,encoded) }
                    revision.value++
                }
            }
        }
    }
}
