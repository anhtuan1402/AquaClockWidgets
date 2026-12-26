package com.aqua.clockwidgets

import android.content.ContentValues
import android.provider.MediaStore
import androidx.test.platform.app.InstrumentationRegistry
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class StorageTest {
    @Test
    fun safePortableImportAndPhotoCopy() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val resolver = context.contentResolver
        fun document(mime: String) =
            resolver.insert(
                MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, UUID.randomUUID().toString())
                    put(MediaStore.MediaColumns.MIME_TYPE, mime)
                },
            )!!
        val uri = document("application/json")
        try {
            val c =
                Config(
                    "words",
                    photo = "secret",
                    surface = SurfaceMode.PHOTO,
                    zone = "Europe/Paris",
                )
            val before = Library().put(19, c).save(Preset("Mẫu", c))
            val export = before.portable(context)
            resolver.openOutputStream(uri, "wt")!!.use {
                it.write(Codec.encode(export).encodeToByteArray())
            }
            val imported = context.readDocument(uri)
            assertTrue(imported.installed.isEmpty())
            assertEquals(2, imported.presets.size)
            assertTrue(
                imported.presets.all { it.config.photo == null && it.config.zone == "Europe/Paris" }
            )
            resolver.openOutputStream(uri, "wt")!!.use {
                it.write(Codec.encode(before).encodeToByteArray())
            }
            assertThrows(Exception::class.java) { context.readDocument(uri) }
            resolver.openOutputStream(uri, "wt")!!.use { it.write("{}".encodeToByteArray()) }
            assertThrows(Exception::class.java) { context.readDocument(uri) }
        } finally {
            resolver.delete(uri, null, null)
        }
        val image = document("image/png")
        try {
            val bitmap =
                android.graphics.Bitmap.createBitmap(
                    1800,
                    900,
                    android.graphics.Bitmap.Config.ARGB_8888,
                )
            resolver.openOutputStream(image)!!.use {
                bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
            }
            val key = context.copyPhoto(image)
            val file = java.io.File(context.filesDir, "photos/$key")
            try {
                val copied = android.graphics.BitmapFactory.decodeFile(file.path)
                assertEquals(1024, copied.width)
                assertEquals(512, copied.height)
            } finally {
                file.delete()
            }
        } finally {
            resolver.delete(image, null, null)
        }
        Unit
    }

    @Test
    fun invalidImageDoesNotCreatePrivatePhoto() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val resolver = context.contentResolver
        val directory = java.io.File(context.filesDir, "photos")
        val original = directory.list()?.toSet().orEmpty()
        val uri = resolver.insert(
            MediaStore.Downloads.EXTERNAL_CONTENT_URI,
            ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, UUID.randomUUID().toString() + ".png")
                put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
            },
        )!!
        try {
            resolver.openOutputStream(uri, "wt")!!.use { it.write("not a PNG".encodeToByteArray()) }
            assertTrue(runCatching { context.copyPhoto(uri) }.isFailure)
            assertEquals(original, directory.list()?.toSet().orEmpty())
        } finally {
            resolver.delete(uri, null, null)
        }
        Unit
    }
}
