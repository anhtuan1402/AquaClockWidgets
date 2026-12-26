package com.aqua.clockwidgets

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import androidx.work.*
import java.time.*
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

private const val PERIODIC = "aqua.weather"
private const val MIDNIGHT = "aqua.local.day"
private const val MANUAL = "aqua.weather.now"
private val calendarParts = setOf(Module.DATE,Module.LUNAR,Module.MOON,Module.MONTH,Module.WEEK,
    Module.HOLIDAY,Module.EVENTS,Module.BATTERY)
private val network by lazy { Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build() }

fun delayToNextDay(now:Instant):Long {
    val tomorrow=now.atZone(VietCalendar.zone).toLocalDate().plusDays(1)
    return Duration.between(now,tomorrow.atStartOfDay(VietCalendar.zone).toInstant()).toMillis().coerceAtLeast(1000)
}

fun locationsFor(settings:WeatherPrefs, panels:List<Panel>):Set<String> =
    if(!settings.enabled) emptySet()
    else (listOfNotNull(settings.place()) + panels.filter {it.usesWeather}.mapNotNull {settings.place(it.city)})
        .map {it.id}.toSet()

private fun AquaApp.planDay(enabled:Boolean,force:Boolean=false) {
    val wm=WorkManager.getInstance(this)
    if(!enabled) { wm.cancelUniqueWork(MIDNIGHT);return }
    val job=OneTimeWorkRequestBuilder<LocalDayWorker>()
        .setInitialDelay(delayToNextDay(Instant.now()),TimeUnit.MILLISECONDS).build()
    wm.enqueueUniqueWork(MIDNIGHT, if(force) ExistingWorkPolicy.REPLACE else ExistingWorkPolicy.KEEP, job)
}

fun AquaApp.observeSchedules() {
    scope.launch {
        store.data.map {lib -> lib.installed.values.any { c -> c.panel.parts.any { it in calendarParts || it in Panel.weatherParts } }}
            .distinctUntilChanged().collect { planDay(it) }
    }
    scope.launch {
        weather.settings.map { if(it.enabled && it.cities.isNotEmpty())it.refresh else 0 }
            .distinctUntilChanged().collect { minutes ->
                val wm=WorkManager.getInstance(this@observeSchedules)
                if(minutes<=0) {wm.cancelUniqueWork(PERIODIC);if(!weather.settings.value.enabled) wm.cancelAllWorkByTag(MANUAL)}
                else {
                    val job=PeriodicWorkRequestBuilder<WeatherWorker>(minutes.toLong(),TimeUnit.MINUTES)
                        .setConstraints(network).setInitialDelay(minutes.toLong(),TimeUnit.MINUTES)
                        .setBackoffCriteria(BackoffPolicy.EXPONENTIAL,15,TimeUnit.MINUTES).build()
                    wm.enqueueUniquePeriodicWork(PERIODIC,ExistingPeriodicWorkPolicy.UPDATE,job)
                }
            }
    }
}

fun AquaApp.refreshPanels(ids:List<Int>) {
    if(ids.isEmpty()) return
    sendBroadcast(Intent(this,ClockProvider::class.java).setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE)
        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS,ids.toIntArray()))
}

fun AquaApp.requestUpdate(city:String) {
    if(!weather.settings.value.enabled) return
    val job=OneTimeWorkRequestBuilder<WeatherWorker>().setConstraints(network)
        .setInputData(workDataOf("city" to city)).addTag(MANUAL).build()
    WorkManager.getInstance(this).enqueueUniqueWork("$MANUAL.$city",ExistingWorkPolicy.KEEP,job)
}

suspend fun AquaApp.realignDay() {
    planDay(read().installed.values.any { c -> c.panel.parts.any { it in calendarParts || it in Panel.weatherParts } },true)
}

class LocalDayWorker(context:Context,params:WorkerParameters):CoroutineWorker(context,params) {
    override suspend fun doWork():Result {
        val app=applicationContext.aqua
        val ids=app.read().installed.filterValues { c -> c.panel.parts.any { it in calendarParts || it in Panel.weatherParts } }.keys
        app.refreshPanels(ids.toList())
        if(ids.isNotEmpty()) {
            // Append after this successful run, so scheduling never cancels the current worker.
            val next=OneTimeWorkRequestBuilder<LocalDayWorker>()
                .setInitialDelay(delayToNextDay(Instant.now()),TimeUnit.MILLISECONDS).build()
            WorkManager.getInstance(app).enqueueUniqueWork(MIDNIGHT,ExistingWorkPolicy.APPEND_OR_REPLACE,next)
        }
        return Result.success()
    }
}

class WeatherWorker(context:Context,params:WorkerParameters):CoroutineWorker(context,params) {
    override suspend fun doWork():Result {
        val app=applicationContext.aqua
        val prefs=app.weather.settings.value
        val city=inputData.getString("city")
        if(!prefs.enabled || (city==null && prefs.refresh==0)) return Result.success()
        val configs=app.read().installed.filterValues { it.panel.usesWeather }
        val ids=if(city!=null) setOfNotNull(prefs.place(city)?.id)
            else locationsFor(prefs,configs.values.map {it.panel})
        var retry=false
        for(id in ids) {
            if(isStopped) break
            try {app.weather.refresh(id,manual=city!=null)}
            catch(e:CancellationException) {throw e}
            catch(e:WeatherHttp) {if(e.status==429 || e.status>=500) retry=true}
            catch(_:java.io.IOException) {retry=true}
            catch(_:IllegalArgumentException) { /* Invalid data must not replace the last good cache. */ }
            catch(_:NoSuchElementException) { /* Missing provider fields. */ }
        }
        app.refreshPanels(configs.filterValues {prefs.place(it.panel.city)?.id in ids}.keys.toList())
        return if(retry && runAttemptCount<3) Result.retry() else Result.success()
    }
}
