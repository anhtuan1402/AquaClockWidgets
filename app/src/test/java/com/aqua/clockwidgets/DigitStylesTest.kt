package com.aqua.clockwidgets

import org.junit.Assert.*
import org.junit.Test

class DigitStylesTest {
    @Test fun legacyBackupAndIndependentDigits() {
        val library = Codec.decode("""{"version":2,"installed":{"7":{"face":"tidal"}}}""")
        val before = library.installed.getValue(7)
        assertFalse(Codec.encode(library).contains("digitStyle"))
        for (style in DigitStyle.entries) {
            val selected = before.withDigits(style)
            assertEquals(before, selected.withDigits(DigitStyle.ORIGINAL))
            val after = library.put(8, selected)
            assertEquals(after, Codec.decode(Codec.encode(after)))
            assertEquals(before, after.installed.getValue(7))
            assertEquals(before, History(before).change(selected).undo().current)
        }
    }

    @Test fun shapeAndBoundsAreIndependentOfBackground() {
        for (face in Catalog.all.filterNot { it.analog }) {
            val base = face.defaults().copy(surface = SurfaceMode.PHOTO, photo = "my_photo")
            for (style in DigitStyle.entries) {
                val c = base.withDigits(style)
                assertEquals(base.surface, c.surface)
                assertEquals(base.photo, c.photo)
                assertEquals(base.bg, c.bg)
                assertEquals(base.zone, c.zone)
                for (box in commonSizes.map(::sizeFor)) {
                    val fit = c.fitDigits(box.w, box.h, 4.72f)
                    assertTrue(fit.size > 0 && fit.size <= box.h)
                    assertTrue(fit.compression in .28f..1.25f)
                }
            }
        }
        val c = Config("tidal")
        assertTrue(c.withDigits(DigitStyle.TOWER).fitDigits(184,300,4.72f).size >
            c.withDigits(DigitStyle.LINK).fitDigits(184,300,4.72f).size)
        assertThrows(IllegalArgumentException::class.java) { Codec.validate(c.copy(digitHeight = 351)) }
        assertThrows(IllegalArgumentException::class.java) { Codec.validate(c.copy(digitOpacity = 0)) }
    }
}
