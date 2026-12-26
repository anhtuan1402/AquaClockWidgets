package com.aqua.clockwidgets

import android.app.Application
import android.content.Context
import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.Serializer
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.dataStoreFile
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex

class AquaApp : Application() {
    override fun onCreate() {
        super.onCreate()
        observeSchedules()
        scope.launch {
            try {
                val cutoff = System.currentTimeMillis() - 3600000L
                val lib = edit { data ->
                    fun available(c: Config) =
                        if (c.photo != null && !File(filesDir, "photos/" + c.photo).isFile)
                            c.portable()
                        else c
                    data.copy(
                        installed = data.installed.mapValues { available(it.value) },
                        presets = data.presets.map { it.copy(config = available(it.config)) },
                        pending = data.pending.filterValues { it.created in cutoff..System.currentTimeMillis() }
                            .mapValues { (_, pending) -> pending.copy(config = available(pending.config)) },
                    )
                }
                prunePhotos(lib)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.w("Aqua", "Storage maintenance unavailable", e)
            }
        }
    }

    val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val updates = Mutex()
    val weather by lazy { WeatherStore(this) }
    val providerInfo by lazy {
        manager
            .getInstalledProvidersForPackage(packageName, android.os.Process.myUserHandle())
            .firstOrNull { it.provider == provider }
    }
    val store by lazy {
        DataStoreFactory.create(
            serializer =
                object : Serializer<Library> {
                    override val defaultValue = Library()

                    override suspend fun readFrom(input: InputStream): Library =
                        try {
                            Codec.decode(
                                input
                                    .readDocumentBytes()
                                    .decodeToString(throwOnInvalidSequence = true)
                            )
                        } catch (e: CancellationException) {
                            // A canceled read is not corruption and must never reset storage.
                            throw e
                        } catch (e: Exception) {
                            if (
                                e is java.io.IOException &&
                                    e !is java.nio.charset.CharacterCodingException
                            )
                                throw e
                            throw CorruptionException("Unreadable local data", e)
                        }

                    override suspend fun writeTo(t: Library, output: OutputStream) {
                        output.write(Codec.encode(t).encodeToByteArray())
                    }
                },
            corruptionHandler = ReplaceFileCorruptionHandler { Library(recovered = true) },
            scope = scope,
            produceFile = { dataStoreFile("aqua.json") },
        )
    }

    suspend fun read() = store.data.first()

    suspend fun edit(change: (Library) -> Library) = store.updateData { Codec.validate(change(it)) }
}

val Context.aqua
    get() = applicationContext as AquaApp
