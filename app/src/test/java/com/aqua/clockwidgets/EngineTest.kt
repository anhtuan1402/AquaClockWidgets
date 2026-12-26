package com.aqua.clockwidgets

import java.time.Instant
import java.util.Locale
import org.junit.Assert.*
import org.junit.Test

class EngineTest {
    private val c = Config("tidal", zone = "Asia/Ho_Chi_Minh")

    @Test
    fun midnightAndFormats() {
        val at = Instant.parse("2026-01-01T17:00:00Z")
        assertEquals("00:00", ClockTime.label(at, c, true, Locale.US))
        assertEquals("12:00 AM", ClockTime.label(at, c, false, Locale.US))
        assertEquals(
            "23:59:59",
            ClockTime.label(
                at.minusSeconds(1),
                c.copy(format = Format.H24, seconds = true),
                false,
                Locale.US,
            ),
        )
        assertEquals(
            "12:00",
            ClockTime.label(at, c.copy(format = Format.H12, period = false), true, Locale.US),
        )
        assertEquals(2, ClockTime.at(at, c.zone).dayOfMonth)
    }

    @Test
    fun daylightSaving() {
        val before = Instant.parse("2026-03-08T06:59:59Z")
        val zone = "America/New_York"
        assertEquals(1, ClockTime.at(before, zone).hour)
        assertEquals(3, ClockTime.at(before.plusSeconds(1), zone).hour)
        val fold = Instant.parse("2026-11-01T05:30:00Z")
        assertEquals(ClockTime.at(fold, zone).hour, ClockTime.at(fold.plusSeconds(3600), zone).hour)
        assertNotEquals(
            ClockTime.at(fold, zone).offset,
            ClockTime.at(fold.plusSeconds(3600), zone).offset,
        )
    }

    @Test
    fun configSurvivesRestart() {
        val lib = Library(presets = listOf(Preset("X", c))).put(1, c).put(2, Config("meridian"))
        val loaded = Codec.decode(Codec.encode(lib))
        assertEquals(lib, loaded)
        val restored = loaded.remap(intArrayOf(1, 2), intArrayOf(2, 3)).delete(setOf(3))
        assertEquals(mapOf(2 to c), restored.installed)
        assertEquals(lib.presets, restored.presets)
    }

    @Test
    fun migration() {
        val legacy = """{"version":1,"saved":[{"name":"Test","config":{"face":"tidal"}}]}"""
        assertEquals("tidal", Codec.decode(legacy).presets.single().config.face)
    }

    @Test
    fun invalidImport() {
        listOf("""{"version":3}""", "{}", "bad", "{", """{"version":2,"unknown":true}""").forEach {
            assertThrows(Exception::class.java) { Codec.decode(it) }
        }
        listOf(
                c.copy(zone = "unknown"),
                c.copy(face = "?"),
                c.copy(photo = "../x"),
                c.copy(scale = 800),
            )
            .forEach {
                assertThrows(IllegalArgumentException::class.java) { Codec.validate(it) }
            }
    }

    @Test
    fun sizes() {
        (commonSizes.map(::sizeFor) + listOf(Box(-1, 0), Box(10000, 120))).forEach {
            val plan = measure(it, c.copy(padding = 32))
            assertTrue(plan.width > 0 && plan.height > 0 && plan.width <= 1200)
        }
        assertFalse(measure(Box(60, 60), c).details)
        assertTrue(measure(Box(270, 80), c).side)
    }

    @Test
    fun catalogAndTheme() {
        assertEquals(Catalog.all.size, Catalog.byId.size)
        Catalog.all.forEach { Codec.validate(it.defaults()) }
        assertFalse(Catalog["meridian"].supportsZone(30))
        assertTrue(Catalog["meridian"].supportsZone(31))
        assertTrue(useDark(ThemeMode.BLACK, false))
        assertTrue(useDark(ThemeMode.SYSTEM, true))
        assertFalse(useDark(ThemeMode.LIGHT, true))
    }
}
