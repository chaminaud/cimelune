package com.solarsearch.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.time.ZoneId
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Trouve le fuseau horaire d'un lieu via l'API gratuite Open-Meteo (`timezone=auto`).
 * Hors ligne, on garde le fuseau de l'appareil.
 */
class TimeZoneRepository {
    private val client = OkHttpClient.Builder()
        .callTimeout(10, TimeUnit.SECONDS)
        .build()
    private val cache = HashMap<String, ZoneId>()

    suspend fun zoneFor(lat: Double, lon: Double): ZoneId {
        val key = "%.2f,%.2f".format(Locale.US, lat, lon)
        synchronized(cache) { cache[key] }?.let { return it }
        val zone = withContext(Dispatchers.IO) {
            runCatching {
                val url = "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f&timezone=auto&forecast_days=1"
                    .format(Locale.US, lat, lon)
                client.newCall(Request.Builder().url(url).build()).execute().use { response ->
                    if (!response.isSuccessful) return@runCatching null
                    ZoneId.of(JSONObject(response.body.string()).getString("timezone"))
                }
            }.getOrNull()
        }
        if (zone != null) synchronized(cache) { cache[key] = zone }
        return zone ?: ZoneId.systemDefault()
    }
}
