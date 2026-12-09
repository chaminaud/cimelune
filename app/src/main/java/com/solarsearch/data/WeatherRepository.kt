package com.solarsearch.data

import com.solarsearch.core.weather.CloudLevel
import com.solarsearch.core.weather.WeatherHour
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.time.Instant
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Prévisions horaires sur 16 jours (Open-Meteo, gratuit, sans clé), avec la couverture nuageuse
 * par niveau de pression pour situer les couches basses (brouillard, mer de nuages).
 * Gardées une heure en mémoire par lieu.
 */
class WeatherRepository {
    private val client = OkHttpClient.Builder()
        .callTimeout(20, TimeUnit.SECONDS)
        .build()
    private val cache = HashMap<String, Pair<Long, List<WeatherHour>>>()

    suspend fun forecast(lat: Double, lon: Double): List<WeatherHour> {
        val key = "%.3f,%.3f".format(Locale.US, lat, lon)
        synchronized(cache) { cache[key] }?.let { (at, hours) ->
            if (System.currentTimeMillis() - at < 3_600_000L) return hours
        }
        val hours = withContext(Dispatchers.IO) {
            val levelVars = LEVELS.flatMap { listOf("cloud_cover_${it}hPa", "geopotential_height_${it}hPa") }
            val vars = (listOf("weather_code", "cloud_cover", "cloud_cover_low", "visibility", "temperature_2m", "dew_point_2m") + levelVars)
                .joinToString(",")
            val url = "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f&hourly=%s&forecast_days=16&timeformat=unixtime"
                .format(Locale.US, lat, lon, vars)
            client.newCall(Request.Builder().url(url).header("User-Agent", "SolarSearch-Android").build()).execute().use { response ->
                if (!response.isSuccessful) throw IOException("Météo : HTTP ${response.code}")
                parse(JSONObject(response.body.string()).getJSONObject("hourly"))
            }
        }
        synchronized(cache) { cache[key] = System.currentTimeMillis() to hours }
        return hours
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
