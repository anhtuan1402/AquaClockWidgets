package com.aqua.clockwidgets

import android.app.PendingIntent
import android.appwidget.*
import android.content.*
import android.os.Build
import android.os.Bundle
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.util.Log
import android.util.SizeF
import android.widget.RemoteViews
import androidx.core.net.toUri
import androidx.core.os.BundleCompat
import java.util.UUID
import kotlin.math.roundToInt
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.withLock

private const val REFRESH = "com.aqua.clockwidgets.REFRESH"
private const val TTL = 3600000L
val Context.manager
    get() = AppWidgetManager.getInstance(this)
val Context.provider
    get() = ComponentName(this, ClockProvider::class.java)

fun Context.owns(id: Int) = id > 0 && manager.getAppWidgetInfo(id)?.provider == provider

fun Intent.widgetId() = getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 0)

fun Intent.widgetId(id: Int) = putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)

private fun Context.action(id: Int, tap: Tap): PendingIntent? {
    val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    val intent =
        when (tap) {
            Tap.EDIT -> Intent(this, ConfigureActivity::class.java).widgetId(id)
            Tap.APP -> Intent(this, MainActivity::class.java)
            Tap.ALARMS,
            Tap.CALENDAR -> Intent(this, ExternalActionActivity::class.java).setAction(tap.name)
            Tap.REFRESH ->
                return PendingIntent.getBroadcast(
                    this,
                    id,
                    Intent(this, ClockProvider::class.java).setAction(REFRESH).widgetId(id),
                    flags,
                )
            Tap.NONE -> return null
        }
    return PendingIntent.getActivity(this, id, intent, flags)
}

class ExternalActionActivity : android.app.Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val action =
            if (intent.action == Tap.ALARMS.name) Intent(AlarmClock.ACTION_SHOW_ALARMS)
            else
                Intent(
                    Intent.ACTION_VIEW,
                    CalendarContract.CONTENT_URI.buildUpon()
                        .appendPath("time")
                        .appendPath(System.currentTimeMillis().toString())
                        .build(),
                )
        try {
            startActivity(action)
        } catch (e: ActivityNotFoundException) {
            note(R.string.not_available)
        } catch (e: SecurityException) {
            note(R.string.not_available)
        }
        finish()
    }
}

fun Bundle.sizes(): List<Box> {
    if (Build.VERSION.SDK_INT >= 31) {
        val sizes =
            BundleCompat.getParcelableArrayList(
                    this,
                    AppWidgetManager.OPTION_APPWIDGET_SIZES,
                    SizeF::class.java,
                )
                .orEmpty()
                .filter { it.width > 0 && it.height > 0 }
                .map { Box(it.width.roundToInt(), it.height.roundToInt()) }
                .distinct()
        if (sizes.isNotEmpty()) return sizes.take(4)
    }
    fun dim(key: String) = getInt(key).takeIf { it > 0 } ?: 144
    return listOf(
            Box(
                dim(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH),
                dim(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT),
            ),
            Box(
                dim(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH),
                dim(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT),
            ),
        )
        .distinct()
}

private fun AquaApp.publish(id: Int, c: Config) {
    val tap = action(id, c.tap)
    try {
        val options = manager.getAppWidgetOptions(id)
        val sizes = options.sizes()
        fun render(b: Box) = Renderer(this, c, b, sizes.size).render(tap)
        val rv =
            when {
                sizes.size == 1 -> render(sizes.first())
                Build.VERSION.SDK_INT >= 31 &&
                    options.containsKey(AppWidgetManager.OPTION_APPWIDGET_SIZES) ->
                    RemoteViews(
                        sizes.associate { SizeF(it.w.toFloat(), it.h.toFloat()) to render(it) }
                    )
                else -> RemoteViews(render(sizes.last()), render(sizes.first()))
            }
        manager.updateAppWidget(id, rv)
    } catch (e: RuntimeException) {
        Log.w("Aqua", "Unable to publish artwork", e)
        val simple = RemoteViews(packageName, R.layout.picker)
        simple.setString(R.id.picker, "setTimeZone", resolve(c).zone.ifEmpty { null })
        simple.setOnClickPendingIntent(R.id.picker, tap)
        manager.updateAppWidget(id, simple)
    }
}

/** Reconcile after a missed launcher event or an interrupted package replacement. */
fun AquaApp.reconcileWidgets() {
    scope.launch {
        try {
            updates.withLock {
                val ids = manager.getAppWidgetIds(provider).toSet()
                val before = read()
                val stamp = java.io.File(applicationInfo.sourceDir).lastModified()
                val changed = before.publishedBuild != stamp
                if (!changed && before.installed.keys == ids) return@withLock
                val configs = edit { lib ->
                    ids.fold(lib.delete(lib.installed.keys - ids)) { current, id ->
                        if (id in current.installed) current
                        else current.put(id, Catalog.all.first().defaults(lib.settings))
                    }
                }
                for (id in ids) {
                    if (changed || id !in before.installed)
                        publish(id, configs.installed.getValue(id))
                }
                if (changed) edit { it.copy(publishedBuild = stamp) }
            }
        } catch (e: Exception) {
            Log.w("Aqua", "Could not reconcile launcher state", e)
        }
    }
}

fun AquaApp.refreshAll() {
    val ids = manager.getAppWidgetIds(provider)
    if (ids.isNotEmpty())
        sendBroadcast(
            Intent(this, ClockProvider::class.java)
                .setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
        )
}

suspend fun AquaApp.applyWidget(id: Int, c: Config) =
    withContext(Dispatchers.IO) {
        updates.withLock {
            require(owns(id))
            edit { it.put(id, resolveZone(c)) }
            publish(id, c)
        }
    }

fun AquaApp.resolveZone(c: Config) =
    if (Catalog[c.face].supportsZone(Build.VERSION.SDK_INT)) c else c.copy(zone = "")

suspend fun AquaApp.pin(config: Config): Boolean {
    if (!manager.isRequestPinAppWidgetSupported) return false
    val key = UUID.randomUUID().toString()
    val now = System.currentTimeMillis()
    edit { lib ->
        lib.copy(
            pending =
                lib.pending
                    .filterValues { now - it.created in 0..TTL }
                    .toList()
                    .takeLast(15)
                    .toMap() + (key to Pending(resolveZone(config), now))
        )
    }
    val intent = Intent(this, PinReceiver::class.java).setData("aqua://pin/$key".toUri())
    // Launcher fills EXTRA_APPWIDGET_ID. The explicit, one-shot token is consumed in PinReceiver.
    val mutable = if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0
    val callback =
        PendingIntent.getBroadcast(this, 0, intent, PendingIntent.FLAG_ONE_SHOT or mutable)
    val extra =
        withContext(Dispatchers.Default) {
            Bundle().apply {
                putParcelable(
                    AppWidgetManager.EXTRA_APPWIDGET_PREVIEW,
                    Renderer(this@pin, config, Box(144, 144)).render(),
                )
            }
        }
    return manager.requestPinAppWidget(provider, extra, callback)
}

private fun BroadcastReceiver.dispatch(context: Context, block: suspend AquaApp.() -> Unit) {
    val result = goAsync()
    val app = context.aqua
    app.scope.launch {
        try {
            app.updates.withLock { app.block() }
        } catch (e: Exception) {
            Log.e("Aqua", "Widget event failed", e)
        } finally {
            result.finish()
        }
    }
}

class PinReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val key = intent.data?.lastPathSegment ?: return
        val id = intent.widgetId()
        dispatch(context) {
            if (!owns(id)) return@dispatch
            val pending = read().pending[key] ?: return@dispatch
            if (System.currentTimeMillis() - pending.created !in 0..TTL) return@dispatch
            edit { it.copy(pending = it.pending - key).put(id, pending.config) }
            publish(id, pending.config)
        }
    }
}

class ClockProvider : AppWidgetProvider() {
    // One asynchronous result per broadcast. Restoration must complete before re-publication.
    override fun onReceive(context: Context, intent: Intent) =
        dispatch(context) {
            val ids = intent.getIntArrayExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS)
            val id = intent.widgetId()
            val targets =
                when (intent.action) {
                    AppWidgetManager.ACTION_APPWIDGET_DELETED -> {
                        edit { it.delete(setOf(id)) }
                        return@dispatch
                    }
                    AppWidgetManager.ACTION_APPWIDGET_RESTORED -> {
                        val old =
                            intent.getIntArrayExtra(AppWidgetManager.EXTRA_APPWIDGET_OLD_IDS)
                                ?: return@dispatch
                        if (ids == null || ids.size != old.size) return@dispatch
                        edit { it.remap(old, ids) }
                        ids
                    }
                    REFRESH,
                    AppWidgetManager.ACTION_APPWIDGET_OPTIONS_CHANGED -> intArrayOf(id)
                    AppWidgetManager.ACTION_APPWIDGET_UPDATE ->
                        ids ?: manager.getAppWidgetIds(provider)
                    Intent.ACTION_BOOT_COMPLETED,
                    Intent.ACTION_MY_PACKAGE_REPLACED,
                    Intent.ACTION_TIME_CHANGED,
                    Intent.ACTION_TIMEZONE_CHANGED,
                    Intent.ACTION_LOCALE_CHANGED -> manager.getAppWidgetIds(provider)
                    else -> return@dispatch
                }
            val live = targets.filter(::owns)
            val state = edit { lib ->
                live.fold(lib) { current, target ->
                    if (target in current.installed) current
                    else current.put(target, Catalog.all.first().defaults(lib.settings))
                }
            }
            for (target in live) {
                val c = state.installed.getValue(target)
                publish(target, c)
                if (intent.action == AppWidgetManager.ACTION_APPWIDGET_RESTORED) {
                    manager.updateAppWidgetOptions(
                        target,
                        Bundle().apply {
                            putBoolean(AppWidgetManager.OPTION_APPWIDGET_RESTORE_COMPLETED, true)
                        },
                    )
                }
            }
        }
}
