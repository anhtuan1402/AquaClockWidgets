package com.aqua.clockwidgets

import org.junit.Assert.*
import org.junit.Test

class EditorTest {
    @Test
    fun boundedHistoryAndBranch() {
        val start = History(Config("tidal"))
        val changed = start.change(start.current.copy(scale = 90))
        assertEquals(start.current, changed.undo().current)
        assertEquals(changed.current, changed.undo().redo().current)
        assertTrue(changed.undo().change(Config("meridian")).future.isEmpty())
        var long = start
        for (i in 60..139) long = long.change(long.current.copy(scale = i))
        assertEquals(40, long.past.size)
    }

    @Test
    fun saveAndRenameKeepInstalledIndependent() {
        val p = Preset("First", Config("tidal"))
        val a = Library().put(4, p.config).save(p)
        val b = a.save(p.copy(name = "Next", config = Config("meridian")))
        assertEquals(1, b.presets.size)
        assertEquals("Next", b.presets.single().name)
        assertEquals("tidal", b.installed[4]!!.face)
        val duplicate = b.save(Preset("Copy", p.config))
        assertEquals(2, duplicate.presets.size)
        assertEquals(1, duplicate.copy(presets = duplicate.presets.drop(1)).presets.size)
    }

    @Test
    fun privatePhotosRemoved() {
        val c = Config("tidal", surface = SurfaceMode.PHOTO, photo = "media")
        assertNull(c.portable().photo)
        assertEquals(SurfaceMode.SOLID, c.portable().surface)
    }

    @Test
    fun resizingDoesNotDiscardPreferencesOrHistory() {
        val c = Config("tidal", seconds = true, battery = true, dynamic = true)
        val history = History(c)
        val small = ClockCapabilities.forConfig(history.current, Box(68, 68), 30)
        assertFalse(small.secondsAvailable)
        assertFalse(small.batteryAvailable)
        assertFalse(small.dynamicActive)
        val large = ClockCapabilities.forConfig(history.current, Box(296, 144), 37)
        assertTrue(large.secondsAvailable)
        assertTrue(large.batteryAvailable)
        assertTrue(large.dynamicActive)
        assertEquals(c, history.current)
        assertTrue(history.past.isEmpty())
    }
}
