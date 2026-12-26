package com.aqua.clockwidgets

import java.time.Instant
import org.junit.Assert.*
import org.junit.Test

class PanelTest {
    private val hanoi=Place("vn","Hà Nội",21.03,105.85)
    private val fixture="""{"timezone":"Asia/Ho_Chi_Minh","utc_offset_seconds":25200,
        "current":{"temperature_2m":26.2,"time":1735664400,"is_day":0,"weather_code":1},
        "hourly":{"time":[1735664400,1735668000,1735671600],"temperature_2m":[26,25,null]},
        "daily":{"time":[1735664400],"temperature_2m_max":[32],"temperature_2m_min":[23]}}"""
    @Test fun forecastWindowsAndMissingValues() {
        val now=1735664400L
        val f=WeatherJson.parse(fixture,hanoi,now)
        assertEquals("2025-01-01",f.days.single().date)
        assertEquals("00:00",f.clock(now))
        assertEquals(2,f.upcoming(now+3600).size)
        assertTrue(f.daily(now+86400).isEmpty())
        assertFalse(f.stale(now))
        assertTrue(f.stale(now+5401))
        assertTrue(f.stale(now-100))
        assertNull(f.hours.last().temp)
        assertNull(f.current.rain)
        assertNull(f.air)
        assertEquals("32°",0.0.temp(true))
        assertEquals("1.00 in",25.4.water(true))
        assertEquals("—",f.hours.last().temp.temp(false))
        assertEquals("Thunderstorm",skyLabel(95,false))
        assertEquals("Mưa to",skyLabel(65,true))
    }
    @Test fun noLiveHttpAndAirFailureIsIsolated() {
        val now=Instant.now().epochSecond
        var count=0
        val api=Meteo { url ->
            count++
            when {
                "geocoding" in url -> """{"results":[{"id":1,"name":"Hà Nội","latitude":21,"longitude":105}]}"""
                "air-quality" in url -> throw WeatherHttp(429)
                else -> fixture.replace("\"time\":1735664400","\"time\":$now")
            }
        }
        val p=api.search("Hà Nội","vi").single()
        assertTrue(p.valid())
        assertNull(api.load(p).air)
        assertEquals(3,count)
        assertEquals(54, WeatherJson.air("""{"current":{"us_aqi":54}}""").aqi)
        assertThrows(IllegalArgumentException::class.java) {WeatherJson.parse(fixture.replace("26.2","null"),p,1735664400)}
        assertFalse(hanoi.copy(lat=91.0).valid())
        assertTrue(WeatherJson.places("{}").isEmpty())
    }
    @Test fun dstAndMidnight() {
        val f=WeatherJson.parse(fixture,hanoi,1735664400).copy(zone="America/New_York")
        val t=Instant.parse("2025-03-09T06:00:00Z").epochSecond
        assertEquals("01:00",f.clock(t))
        assertEquals("03:00",f.clock(t+3600))
        assertEquals(1000L,delayToNextDay(Instant.parse("2026-01-01T16:59:59Z")))
        assertEquals(86400000L,delayToNextDay(Instant.parse("2026-01-01T17:00:00Z")))
    }
    @Test fun distinctCitiesAndOptOut() {
        val prefs=WeatherPrefs(true,listOf(hanoi,hanoi.copy(id="two")),active="vn")
        val p=Panel(parts=listOf(Module.WEATHER))
        val list=listOf(p,p,p.copy(city="two"),p.copy(city="removed"),Panel())
        assertEquals(setOf("vn","two"),locationsFor(prefs,list))
        assertTrue(locationsFor(prefs.copy(enabled=false),list).isEmpty())
    }
    @Test fun legacyAndCustomization() {
        val c=Config("tidal")
        val legacy=Codec.encode(Library().put(1,c))
        assertFalse(legacy.contains("\"panel\""))
        val next=Panel(parts=listOf(Module.TIME,Module.LUNAR),colors=mapOf(Module.TIME to -1),
            weights=mapOf(Module.LUNAR to 80))
        val data=Codec.decode(legacy).put(2,c.copy(panel=next))
        assertEquals(data,Codec.decode(Codec.encode(data)))
        assertEquals(c,data.installed[1])
        for(bad in listOf(next.copy(hours=13),next.copy(city="../bad"),next.copy(parts=listOf(Module.TIME,Module.TIME)),
            next.copy(days=15),next.copy(weights=mapOf(Module.NOTE to 0)))) {
            assertThrows(IllegalArgumentException::class.java) {Codec.validate(c.copy(panel=bad))}
        }
    }
    @Test fun allLayoutsStayInsideBounds() {
        assertEquals(64,PanelCatalog.all.size)
        assertEquals(64,PanelCatalog.all.map {it.pattern to it.parts}.distinct().size)
        val boxes=commonSizes.map(::sizeFor)+listOf(Box(24,24),Box(56,162),Box(372,220),Box(372,144),Box(220,68),Box(296,220))
        for(face in PanelCatalog.faces) for(box in boxes) for(gap in listOf(0,4,16)) {
            val initial=face.defaults()
            val c=initial.copy(panel=initial.panel.copy(spacing=gap))
            val m=measure(box,c)
            val cells=arrange(c,m.width,m.height)
            assertEquals(c.panel.parts.first(),cells.first().part)
            for((i,a) in cells.withIndex()) {
                assertTrue(a.x>=0 && a.y>=0 && a.w>0 && a.h>0 && a.x+a.w<=m.width && a.y+a.h<=m.height)
                for(b in cells.drop(i+1)) assertTrue(a.x+a.w<=b.x || b.x+b.w<=a.x || a.y+a.h<=b.y || b.y+b.h<=a.y)
            }
        }
    }
}
