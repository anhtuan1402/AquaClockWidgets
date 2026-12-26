package com.aqua.clockwidgets

import org.junit.Assert.*
import org.junit.Test

class StudioFacesTest {
    @Test fun catalogKeepsOriginalIdsAndDistinctNewFaces() {
        assertEquals(100, Catalog.all.size)
        assertEquals(100, Catalog.byId.size)
        assertEquals(24, StudioFaces.all.size)
        assertEquals(12, StudioFaces.all.count { it.analog })
        assertEquals(7, StudioFaces.all.map { it.group }.toSet().size)
        assertTrue(listOf("tidal", "glass", "words", "rail", "bits").all { it in Catalog.byId })
        StudioFaces.all.forEach { face ->
            val config = Codec.validate(face.defaults())
            assertEquals(config, Codec.decode(Codec.encode(Library(presets = listOf(Preset("Face", config))))).presets.single().config)
        }
    }
}
