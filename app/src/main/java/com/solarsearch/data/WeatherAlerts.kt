package com.solarsearch.data

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.solarsearch.core.weather.FogKind
import com.solarsearch.core.weather.WeatherAnalysis
import com.solarsearch.core.weather.WeatherEvent
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.TimeUnit

/** Notifications la veille à 20 h des matins de brouillard ou de mer de nuages prévus. */
object WeatherAlerts {

    private const val TAG = "fog-alert"
    private const val CHECK = "fog-check"
    private val DAY = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.FRENCH)

    fun schedule(context: Context, events: List<WeatherEvent>, place: Place, zone: ZoneId, now: Instant = Instant.now()) {
        val wm = WorkManager.getInstance(context)
        wm.cancelAllWorkByTag(TAG)
        val where = place.name.substringBefore(',').ifBlank { "votre lieu" }
        for (e in events) {
            val at = e.date.minusDays(1).atTime(20, 0).atZone(zone).toInstant()
            if (!at.isAfter(now)) continue
            val title = when (e.kind) {
                FogKind.FOG -> "🌫 Demain matin : brouillard"
                FogKind.SEA_OF_CLOUDS -> "☁ Demain matin : mer de nuages"
            }
            val text = buildString {
                append(e.date.format(DAY).replaceFirstChar { it.uppercase() })
                append(" à $where")
                e.layer?.let {
                    append(" · couche de ${it.bottomM.toInt()} à ${it.topM.toInt()} m")
                }
            }
            val request = OneTimeWorkRequestBuilder<LunarAlertWorker>()
                .setInitialDelay(Duration.between(now, at).toMillis(), TimeUnit.MILLISECONDS)
                .setInputData(workDataOf("title" to title, "text" to text, "id" to e.id, "channel" to LunarAlerts.WEATHER_CHANNEL))
                .addTag(TAG)
                .build()
            wm.enqueueUniqueWork(e.id, ExistingWorkPolicy.REPLACE, request)
        }
    }

    /** Vérifie les prévisions deux fois par jour, même quand l'application n'est pas ouverte. */
    fun enablePeriodicCheck(context: Context) {
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            CHECK,
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<WeatherCheckWorker>(12, TimeUnit.HOURS).build(),
        )
    }

    fun cancel(context: Context) {
        val wm = WorkManager.getInstance(context)
        wm.cancelAllWorkByTag(TAG)
        wm.cancelUniqueWork(CHECK)
    }
}

class WeatherCheckWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val store = PlaceStore(applicationContext)
        if (!store.notifyFog()) return Result.success()
        val place = store.load() ?: return Result.success()
        val zone = store.loadZone() ?: ZoneId.systemDefault()
        val hours = runCatching { WeatherRepository(applicationContext).forecast(place.lat, place.lon) }.getOrNull() ?: return Result.retry()
        val terrain = TerrainRepository(applicationContext)
        val elevation = runCatching { terrain.elevationSource(place.lat, place.lon, 1_000.0).elevation(place.lat, place.lon) }
            .getOrNull()?.takeUnless { it.isNaN() }
        val ground = terrain.lowestAround(place.lat, place.lon)
        WeatherAlerts.schedule(applicationContext, WeatherAnalysis.mornings(hours, elevation, zone, ground), place, zone)
        return Result.success()
    }
}
