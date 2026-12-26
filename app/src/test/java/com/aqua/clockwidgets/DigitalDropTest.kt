package com.aqua.clockwidgets

import org.junit.Assert.*
import org.junit.Test

class DigitalDropTest {
    @Test fun nativeDigitalDefaults() {
        assertEquals(48, Catalog.all.count { !it.analog && it.panelSpec == null })
        assertEquals(4, DigitalDrop.glass.size)
        assertEquals(4, DigitalDrop.round.size)
        assertEquals(DigitalDrop.all.toSet(), DigitalDrop.featured.toSet())
        DigitalDrop.all.forEach { face ->
            val c = face.defaults(Settings(zone = "Asia/Ho_Chi_Minh", format = Format.H24))
            assertFalse(face.analog || c.seconds)
            assertEquals(Format.H24, c.format)
            assertEquals("Asia/Ho_Chi_Minh", c.zone)
            assertEquals(c, Codec.validate(c))
        }
    }

    @Test fun depthValidationAndCompatibility() {
        val old = Codec.decode("""{"version":2,"installed":{"1":{"face":"tidal"}}}""")
        assertEquals(72, old.installed.getValue(1).glassDepth)
        assertFalse(Codec.encode(old).contains("glassDepth"))
        for (depth in listOf(0, 35, 100)) {
            val changed = old.put(2, Catalog["dew"].defaults().copy(glassDepth = depth))
            assertEquals(changed, Codec.decode(Codec.encode(changed)))
        }
        assertThrows(IllegalArgumentException::class.java) {
            Codec.validate(Config("dew", glassDepth = 101))
        }
    }
}
