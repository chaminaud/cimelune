package com.solarsearch.data

import com.solarsearch.ui.common.dayLong
import com.solarsearch.ui.common.integer
import com.solarsearch.ui.common.res
import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.solarsearch.MainActivity
import com.solarsearch.R
import com.solarsearch.core.astro.LunarCalendar
import com.solarsearch.core.astro.LunarEvent
import com.solarsearch.core.astro.LunarSpecial
import com.solarsearch.core.astro.MoonEvents
import com.solarsearch.core.terrain.HorizonProfile
import com.solarsearch.ui.common.hm
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.util.concurrent.TimeUnit

/**
 * Notifications des lunes remarquables (super lune, lune de sang, éclipse partielle, lune bleue) :
 * la veille à 20 h, le jour même à 8 h et environ une heure avant.
 */
object LunarAlerts {

    private const val CHANNEL = "lunar_events"
    private const val TAG = "lunar-alert"
    private const val REPLAN = "lunar-replan"
    private const val HORIZON_DAYS = 60L
    const val EXTRA_OPEN_CALENDAR = "open_calendar"

    /** Lunes qui déclenchent une notification. */
    val NOTIFIED = setOf(LunarSpecial.SUPERMOON, LunarSpecial.BLOOD_MOON, LunarSpecial.PARTIAL_ECLIPSE, LunarSpecial.BLUE_MOON)


    /** Un créneau de notification calculé. */
    data class Slot(val id: String, val at: Instant, val title: String, val text: String)

    /** Annule et recrée les notifications des 60 prochains jours pour ce lieu. */
    fun schedule(context: Context, place: Place, zone: ZoneId, horizon: HorizonProfile? = null, now: Instant = Instant.now()) {
        val wm = WorkManager.getInstance(context)
        wm.cancelAllWorkByTag(TAG)
        for (slot in slots(context, place, zone, horizon, now)) {
            val request = OneTimeWorkRequestBuilder<LunarAlertWorker>()
                .setInitialDelay(Duration.between(now, slot.at).toMillis(), TimeUnit.MILLISECONDS)
                .setInputData(workDataOf("title" to slot.title, "text" to slot.text, "id" to slot.id))
                .addTag(TAG)
                .build()
            wm.enqueueUniqueWork(slot.id, androidx.work.ExistingWorkPolicy.REPLACE, request)
        }
        wm.enqueueUniquePeriodicWork(
            REPLAN,
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<LunarReplanWorker>(7, TimeUnit.DAYS).build(),
        )
    }

    fun cancel(context: Context) {
        val wm = WorkManager.getInstance(context)
        wm.cancelAllWorkByTag(TAG)
        wm.cancelUniqueWork(REPLAN)
    }

    fun slots(context: Context, place: Place, zone: ZoneId, horizon: HorizonProfile?, now: Instant): List<Slot> {
        val events = LunarCalendar.events(now, now.plus(Duration.ofDays(HORIZON_DAYS)), place.lat, place.lon, zone, horizon)
        return events.filter { e -> e.specials.any { it in NOTIFIED } && e.visibleFromPlace != false }
            .flatMap { slotsFor(context, it, place, zone, horizon) }
            .filter { it.at.isAfter(now) }
    }

    private fun slotsFor(context: Context, e: LunarEvent, place: Place, zone: ZoneId, horizon: HorizonProfile?): List<Slot> {
        val name = title(context, e)
        val where = place.name.substringBefore(',').ifBlank { context.getString(R.string.your_place) }
        val eclipse = e.eclipse
        // Moment à ne pas manquer : la phase marquante d'une éclipse, sinon le lever de la lune le jour de la pleine lune.
        val highlight: Instant
        val detail: String
        if (eclipse != null && e.specials.any { it == LunarSpecial.BLOOD_MOON || it == LunarSpecial.PARTIAL_ECLIPSE }) {
            highlight = eclipse.highlightStart
            val phase = context.getString(if (eclipse.totalStart != null) R.string.totality else R.string.partial_phase)
            detail = context.getString(R.string.eclipse_detail, phase, eclipse.highlightStart.hm(zone), eclipse.highlightEnd.hm(zone), where)
        } else {
            val day = e.time.atZone(zone).toLocalDate()
            val moonrise = MoonEvents.compute(day, zone, place.lat, place.lon, horizon).terrainMoonrise
            highlight = moonrise ?: e.time
            detail = buildString {
                append(context.getString(R.string.full_detail, e.time.hm(zone), integer(e.distanceKm.toInt())))
                if (moonrise != null) append(" · " + context.getString(R.string.moonrise_detail, moonrise.hm(zone), where))
            }
        }
        val local = highlight.atZone(zone)
        val eve = local.toLocalDate().minusDays(1).atTime(20, 0).atZone(zone).toInstant()
        val morning = local.toLocalDate().atTime(8, 0).atZone(zone).toInstant()
        val hourBefore = highlight.minus(Duration.ofHours(1))
        return buildList {
            add(Slot("${e.id}-eve", eve, context.getString(R.string.alert_tomorrow, name), "${local.format(dayLong()).replaceFirstChar { it.uppercase() }} — $detail"))
            if (morning.isBefore(hourBefore)) add(Slot("${e.id}-morning", morning, context.getString(R.string.alert_today, name), detail.replaceFirstChar { it.uppercase() }))
            add(Slot("${e.id}-soon", hourBefore, context.getString(R.string.alert_in_1h, name), detail.replaceFirstChar { it.uppercase() }))
        }
    }

    fun title(context: Context, e: LunarEvent): String {
        val main = e.specials.sortedBy { it.ordinal }.joinToString(" · ") { context.getString(it.res) }
        return "${e.kind.phase.symbol} ${main.ifEmpty { context.getString(e.kind.res) }}"
    }

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, context.getString(R.string.channel_lunar), NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = context.getString(R.string.channel_lunar_desc)
            }
        )
        manager.createNotificationChannel(
            NotificationChannel(WEATHER_CHANNEL, context.getString(R.string.fog_title), NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = context.getString(R.string.channel_fog_desc)
            }
        )
    }

    const val WEATHER_CHANNEL = "weather_events"

    fun notify(context: Context, id: String, title: String, text: String, channel: String = CHANNEL) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        ensureChannels(context)
        val open = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java)
                .putExtra(EXTRA_OPEN_CALENDAR, true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_tab_calendar)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(id.hashCode(), notification)
    }
}

class LunarAlertWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val title = inputData.getString("title") ?: return Result.success()
        val text = inputData.getString("text") ?: ""
        LunarAlerts.notify(
            applicationContext, inputData.getString("id") ?: title, title, text,
            inputData.getString("channel") ?: "lunar_events",
        )
        return Result.success()
    }
}

/** Replanifie chaque semaine, pour couvrir les événements au-delà de 60 jours. */
class LunarReplanWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val store = PlaceStore(applicationContext)
        if (!store.notifyLunar()) return Result.success()
        val place = store.load() ?: return Result.success()
        val zone = store.loadZone() ?: ZoneId.systemDefault()
        LunarAlerts.schedule(applicationContext, place, zone)
        return Result.success()
    }
}
