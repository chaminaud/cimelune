package com.solarsearch.data

import com.solarsearch.core.weather.CloudLevel
import com.solarsearch.core.weather.WeatherHour
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import android.content.Context
import java.io.File
import java.io.IOException
import java.time.Instant
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Prévisions horaires sur 16 jours (Open-Meteo, gratuit, sans clé), avec la couverture nuageuse
 * par niveau de pression pour situer les couches basses (brouillard, mer de nuages).
 * Gardées une heure en mémoire par lieu.
 */
class WeatherRepository(context: Context) {
    /** Dernière prévision des lieux favoris, relue hors ligne. */
    private val offlineDir = File(context.filesDir, "offline/weather")

    private val client = OkHttpClient.Builder()
        .callTimeout(20, TimeUnit.SECONDS)
        .build()
    private val cache = HashMap<String, Pair<Long, List<WeatherHour>>>()

    /**
     * @param persist garder la réponse sur le téléphone (lieu favori). Hors ligne, la dernière réponse gardée
     *   est relue ; ses heures passées sont simplement sans objet.
     */
    suspend fun forecast(lat: Double, lon: Double, persist: Boolean = false): List<WeatherHour> {
        val key = "%.3f,%.3f".format(Locale.US, lat, lon)
        val saved = File(offlineDir, "$key.json")
        synchronized(cache) { cache[key] }?.let { (at, hours) ->
            if (System.currentTimeMillis() - at < 3_600_000L) return hours
        }
        val hours = withContext(Dispatchers.IO) {
            val levelVars = LEVELS.flatMap { listOf("cloud_cover_${it}hPa", "geopotential_height_${it}hPa") }
            val vars = (listOf("weather_code", "cloud_cover", "cloud_cover_low", "visibility", "temperature_2m", "dew_point_2m") + levelVars)
                .joinToString(",")
            val url = "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f&hourly=%s&forecast_days=16&timeformat=unixtime"
                .format(Locale.US, lat, lon, vars)
            try {
                client.newCall(Request.Builder().url(url).header("User-Agent", "Cimelune-Android").build()).execute().use { response ->
                    if (!response.isSuccessful) throw IOException("Open-Meteo: HTTP ${response.code}")
                    val body = response.body.string()
                    val parsed = parse(JSONObject(body).getJSONObject("hourly"))
                    if (persist) runCatching {
                        offlineDir.mkdirs()
                        saved.writeText(body)
                    }
                    parsed
                }
            } catch (e: IOException) {
                if (!saved.exists()) throw e
                return@withContext parse(JSONObject(saved.readText()).getJSONObject("hourly"))
            }
        }
        synchronized(cache) { cache[key] = System.currentTimeMillis() to hours }
        return hours
    }

    /** Supprime les prévisions gardées des lieux qui ne sont plus favoris. */
    fun keepOffline(keep: List<Pair<Double, Double>>) {
        val names = keep.map { (lat, lon) -> "%.3f,%.3f.json".format(Locale.US, lat, lon) }.toSet()
        offlineDir.listFiles()?.forEach { if (it.name !in names) it.delete() }
    }

    private fun parse(h: JSONObject): List<WeatherHour> {
        val time = h.getJSONArray("time")
        fun col(name: String): JSONArray? = h.optJSONArray(name)
        fun JSONArray?.at(i: Int): Double? = this?.takeIf { !it.isNull(i) }?.getDouble(i)
        val code = col("weather_code")
        val cover = col("cloud_cover")
        val low = col("cloud_cover_low")
        val vis = col("visibility")
        val temp = col("temperature_2m")
        val dew = col("dew_point_2m")
        val levelCover = LEVELS.map { col("cloud_cover_${it}hPa") }
        val levelHeight = LEVELS.map { col("geopotential_height_${it}hPa") }
        return (0 until time.length()).mapNotNull { i ->
            val c = code.at(i) ?: return@mapNotNull null
            WeatherHour(
                time = Instant.ofEpochSecond(time.getLong(i)),
                code = c.toInt(),
                cloudCover = cover.at(i) ?: 0.0,
                cloudLow = low.at(i) ?: 0.0,
                visibilityM = vis.at(i),
                temperature = temp.at(i),
                dewPoint = dew.at(i),
                levels = LEVELS.indices.mapNotNull { k ->
                    val height = levelHeight[k].at(i) ?: return@mapNotNull null
                    val cc = levelCover[k].at(i) ?: return@mapNotNull null
                    CloudLevel(height, cc)
                },
            )
        }
    }

    private companion object {
        /** Niveaux de pression couvrant les 3 premiers kilomètres environ. */
        val LEVELS = listOf(1000, 975, 950, 925, 900, 850, 800, 700)
    }
}
