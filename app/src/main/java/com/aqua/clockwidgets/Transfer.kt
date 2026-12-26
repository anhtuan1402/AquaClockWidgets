package com.aqua.clockwidgets

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.os.LocaleListCompat
import java.util.UUID
import kotlinx.coroutines.*
import kotlinx.coroutines.launch

fun Context.note(res: Int) = Toast.makeText(this, res, Toast.LENGTH_LONG).show()

fun applyLanguage(tag: String) =
    AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))

fun Context.change(block: (Library) -> Library) {
    val app = aqua
    app.scope.launch {
        try {
            app.edit(block)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            withContext(Dispatchers.Main) { app.note(R.string.save_error) }
        }
    }
}

fun Library.save(p: Preset) = copy(presets = listOf(p) + presets.filterNot { it.id == p.id })

fun Config.portable() =
    if (photo != null)
        copy(
            photo = null,
            surface = if (surface == SurfaceMode.PHOTO) SurfaceMode.SOLID else surface,
        )
    else this

fun Library.portable(context: Context) =
    Library(
        settings = settings,
        favorites = favorites,
        presets =
            presets.map { it.copy(config = it.config.portable()) } +
                installed.map { (id, c) ->
                    Preset(
                        context.getString(
                            R.string.widget_no,
                            context.getString(Catalog[c.face].name),
                            id,
                        ),
                        c.portable(),
                    )
                },
    )

fun java.io.InputStream.readDocumentBytes(): ByteArray {
    val out = java.io.ByteArrayOutputStream()
    val buffer = ByteArray(8192)
    while (true) {
        val read = read(buffer)
        if (read < 0) break
        require(read > 0 && out.size() + read <= Codec.MAX_BYTES)
        out.write(buffer, 0, read)
    }
    return out.toByteArray()
}

fun Context.readDocument(uri: Uri): Library {
    require(uri.scheme == "content")
    val bytes = contentResolver.openInputStream(uri)!!.use { it.readDocumentBytes() }
    val raw = bytes.decodeToString(throwOnInvalidSequence = true)
    val data = Codec.decode(raw)
    val obj = Codec.json.parseToJsonElement(raw) as kotlinx.serialization.json.JsonObject
    require("presets" in obj || "saved" in obj)
    require(
        data.pending.isEmpty() &&
            data.installed.isEmpty() &&
            !data.recovered &&
            data.publishedBuild == 0L
    )
    return data.copy(
        presets =
            data.presets.map {
                it.copy(id = UUID.randomUUID().toString(), config = it.config.portable())
            }
    )
}

class Transfer(val export: (Preset?) -> Unit, val open: (Boolean) -> Unit)

@Composable
fun rememberTransfer(data: Library, onDesign: ((Config) -> Unit)? = null): Transfer {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var restore by rememberSaveable { mutableStateOf(false) }
    var pending by remember { mutableStateOf<Library?>(null) }
    var single by rememberSaveable { mutableStateOf<String?>(null) }
    fun io(block: suspend () -> Unit) {
        scope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                context.note(R.string.invalid)
            }
        }
    }
    val create =
        rememberLauncherForActivityResult(
            ActivityResultContracts.CreateDocument("application/json")
        ) { uri ->
            if (uri != null)
                io {
                    withContext(Dispatchers.IO) {
                        val lib = single?.let { Codec.decode(it) } ?: data.portable(context)
                        val bytes = Codec.encode(lib).encodeToByteArray()
                        require(bytes.size <= Codec.MAX_BYTES && uri.scheme == "content")
                        requireNotNull(context.contentResolver.openOutputStream(uri, "wt")).use {
                            it.write(bytes)
                        }
                    }
                    context.note(R.string.success)
                }
        }
    val open =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null)
                io {
                    val lib = withContext(Dispatchers.IO) { context.readDocument(uri) }
                    when {
                        restore -> pending = lib
                        onDesign != null -> onDesign(lib.presets.single().config)
                        else -> {
                            require(lib.presets.isNotEmpty())
                            context.aqua.edit { it.copy(presets = lib.presets + it.presets) }
                            context.note(R.string.imported)
                        }
                    }
                }
        }
    pending?.let { lib ->
        Confirm(stringResource(R.string.restore_ask), R.string.restore, { pending = null }) {
            pending = null
            io {
                context.aqua.edit {
                    it.copy(
                        settings = lib.settings,
                        favorites = lib.favorites,
                        presets = lib.presets,
                        recovered = false,
                    )
                }
                context.note(R.string.imported)
                applyLanguage(lib.settings.language)
                context.aqua.refreshAll()
            }
        }
    }
    return Transfer(
        { preset ->
            single = preset?.let {
                Codec.encode(Library(presets = listOf(it.copy(config = it.config.portable()))))
            }
            create.launch(if (preset == null) "aqua-backup.json" else "aqua-clock.json")
        },
        {
            restore = it
            open.launch(arrayOf("application/json", "text/plain", "application/octet-stream"))
        },
    )
}
