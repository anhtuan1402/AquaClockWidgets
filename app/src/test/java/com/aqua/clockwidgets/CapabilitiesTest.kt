package com.aqua.clockwidgets

import org.junit.Assert.*
import org.junit.Test

class CapabilitiesTest {
    @Test
    fun catalogCapabilitiesAcrossApiAndSize() {
        assertEquals(100, Catalog.all.size)
        val sizes = commonSizes.map(::sizeFor) + listOf(Box(24, 24), Box(320, 48), Box(130, 260))
        for (face in Catalog.all) for (size in sizes) for (api in 30..37) {
            val config = face.defaults().copy(seconds = true, dynamic = true, battery = true)
            val caps = ClockCapabilities.forConfig(config, size, api)
            val m = measure(size, config)
            assertEquals(api >= 31, caps.dynamicActive)
            assertEquals(!face.analog || api >= 31, caps.zoneAvailable)
            assertEquals(m.details, caps.dateAvailable)
            assertEquals(m.details && m.height >= 72, caps.batteryAvailable)
            if (caps.secondsAvailable) {
                assertTrue(face.seconds && m.width >= 146)
                val line = minOf(26, m.height / 6)
                val body = m.height - (if (caps.dateAvailable) line else 0) -
                    (if (caps.batteryAvailable) line else 0)
                assertTrue(body >= 36)
            }
            assertFalse(ClockCapabilities.forConfig(config.copy(format = Format.H24), size, api).periodAvailable)
            if (face.analog || face.split || face.special) assertFalse(caps.secondsAvailable)
        }
    }

    @Test
    fun secondsFollowInnerWidthHeightAndPadding() {
        val c = Config("tidal", seconds = true, date = false, weekday = false)
        assertFalse(ClockCapabilities.forConfig(c, Box(157, 100), 37).secondsAvailable)
        assertTrue(ClockCapabilities.forConfig(c, Box(158, 100), 37).secondsAvailable)
        assertFalse(ClockCapabilities.forConfig(c.copy(padding = 32), Box(158, 100), 37).secondsAvailable)
        assertFalse(ClockCapabilities.forConfig(c, Box(300, 42), 37).secondsAvailable)
        assertTrue(ClockCapabilities.forConfig(c, Box(300, 80), 37).secondsAvailable)
    }

    @Test
    fun legacyDynamicColorsKeepManualValuesAndPortablePreference() {
        val c = Config("tidal", dynamic = true, ink = 0xff123456.toInt())
        val restored = Codec.decode(Codec.encode(Library(presets = listOf(Preset("Test", c)))))
            .presets.single().config
        assertEquals(c, restored)
        assertFalse(ClockCapabilities.forConfig(restored, Box(240, 140), 30).dynamicActive)
        assertTrue(ClockCapabilities.forConfig(restored, Box(240, 140), 31).dynamicActive)
    }

    @Test
    fun wordClockKeepsNumeralFallbackOnSmallSizes() {
        val c = Config("words")
        assertFalse(ClockCapabilities.forConfig(c, Box(68, 68), 30).wordLabelsAvailable)
        assertTrue(ClockCapabilities.forConfig(c, Box(144, 144), 37).wordLabelsAvailable)
        assertFalse(ClockCapabilities.forConfig(c.copy(padding = 32), Box(144, 144), 37).wordLabelsAvailable)
    }
}
