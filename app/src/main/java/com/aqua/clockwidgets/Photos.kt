package com.aqua.clockwidgets

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import java.io.File
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

suspend fun Context.copyPhoto(uri: Uri) =
    withContext(Dispatchers.IO) {
        require(uri.scheme == "content")
        val source = File.createTempFile("picked", ".tmp", cacheDir)
        try {
            contentResolver.openInputStream(uri)!!.use { input ->
                source.outputStream().use { out ->
                    val buffer = ByteArray(32768)
                    var count = 0
                    while (true) {
                        ensureActive()
                        val n = input.read(buffer)
                        if (n < 0) break
                        count += n
                        require(n > 0 && count <= 20 * 1024 * 1024)
                        out.write(buffer, 0, n)
                    }
                }
            }
            val bitmap =
                ImageDecoder.decodeBitmap(ImageDecoder.createSource(source)) { decoder, info, _ ->
                    val w = info.size.width
                    val h = info.size.height
                    require(w in 1..20000 && h in 1..20000 && w.toLong() * h <= 100000000L)
                    val ratio = minOf(1.0, 1024.0 / maxOf(w, h))
                    decoder.setTargetSize(
                        maxOf(1, (w * ratio).toInt()),
                        maxOf(1, (h * ratio).toInt()),
                    )
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                }
            val directory = File(filesDir, "photos").apply { mkdirs() }
            val target = File(directory, UUID.randomUUID().toString())
            // Publish a photo only after a complete successful encode. A
            // canceled/failed copy cannot leave a partial referenced JPEG.
            val pending = File.createTempFile("photo-", ".tmp", directory)
            try {
                pending.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it)) }
                ensureActive()
                check(pending.renameTo(target))
                target.name
            } finally {
                pending.delete()
            }
        } finally {
            source.delete()
        }
    }

fun Context.prunePhotos(lib: Library) {
    val keep =
        (lib.presets.map { it.config } +
                lib.installed.values +
                lib.pending.values.map { it.config })
            .mapNotNull { it.photo }
            .toSet()
    val cutoff = System.currentTimeMillis() - 86400000L
    File(filesDir, "photos")
        .listFiles()
        ?.filter { it.isFile && it.name !in keep && it.lastModified() < cutoff }
        ?.forEach { it.delete() }
}
