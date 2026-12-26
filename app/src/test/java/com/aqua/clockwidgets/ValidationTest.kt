package com.aqua.clockwidgets

import org.junit.Assert.*
import org.junit.Test

class ValidationTest {
    @Test
    fun collectionCoverage() {
        assertTrue(Catalog.all.size >= 40)
        assertEquals(28, Catalog.all.count { it.analog })
        assertEquals(Collection.entries.toSet(), Catalog.all.map { it.group }.toSet())
        assertEquals(Catalog.all.size, Catalog.all.map { it.name }.toSet().size)
        assertTrue(Catalog.all.none { it.analog && it.seconds })
    }

    @Test
    fun untrustedInput() {
        val preset = Preset("A", Config("words"))
        val duplicate = Library(presets = listOf(preset, preset))
        assertThrows(Exception::class.java) { Codec.decode(Codec.json.encodeToString(duplicate)) }
        assertThrows(Exception::class.java) { Codec.decode("[".repeat(15000) + "]".repeat(15000)) }
        assertThrows(Exception::class.java) { Codec.decode("""{"version":"2"}""") }
        assertThrows(Exception::class.java) { Codec.decode("x".repeat(Codec.MAX_BYTES + 1)) }
        assertThrows(Exception::class.java) {
            ByteArray(Codec.MAX_BYTES + 1).inputStream().readDocumentBytes()
        }
        assertThrows(Exception::class.java) {
            Codec.decode("""{"version":2,"settings":{"language":"xx"}}""")
        }
        val escaped = Library(presets = listOf(preset.copy(name = "Test { [ \" \\ [] }")))
        assertEquals(escaped, Codec.decode(Codec.encode(escaped)))
    }

    @Test
    fun dataPreservesMultipleZones() {
        var lib =
            Library(
                settings = Settings(theme = ThemeMode.BLACK, language = "vi"),
                favorites = setOf("words", "tidal"),
            )
        Catalog.all.forEachIndexed { i, face ->
            val c =
                face
                    .defaults()
                    .copy(zone = if (i % 2 == 0) "Asia/Ho_Chi_Minh" else "America/New_York")
            lib = lib.save(Preset(face.id, c)).put(i + 1, c)
        }
        val restored = Codec.decode(Codec.encode(lib))
        assertEquals(lib, restored)
        assertEquals(Catalog.all.size - 1, restored.delete(setOf(17)).installed.size)
        assertEquals(Catalog.all.size, restored.presets.size)
    }

    @Test
    fun invalidRestorationRejected() {
        val state = Library().put(9, Config("lcd"))
        assertThrows(Exception::class.java) { state.remap(intArrayOf(9), intArrayOf()) }
        assertThrows(Exception::class.java) { state.remap(intArrayOf(9), intArrayOf(-1)) }
        assertThrows(Exception::class.java) { state.remap(intArrayOf(9, 9), intArrayOf(10, 11)) }
        assertThrows(Exception::class.java) { state.remap(intArrayOf(9, 10), intArrayOf(11, 11)) }
        assertThrows(Exception::class.java) { state.remap(intArrayOf(-1), intArrayOf(11)) }
        assertEquals("lcd", state.installed[9]?.face)
    }
}
