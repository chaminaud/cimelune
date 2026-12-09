package com.solarsearch.data

import android.annotation.SuppressLint
import android.content.Context
import android.location.Address
import android.location.Geocoder
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

/** [zone] : fuseau horaire mémorisé (favoris), pour ne pas dépendre du réseau. */
data class Place(val lat: Double, val lon: Double, val name: String, val zone: String? = null) {
    /** Identifiant stable du lieu (à une dizaine de mètres près). */
    val key: String get() = "%.4f,%.4f".format(java.util.Locale.US, lat, lon)

    /** Même endroit, à une dizaine de mètres près (le nom peut différer). */
    fun sameSpot(other: Place): Boolean =
        kotlin.math.abs(lat - other.lat) < 1e-4 && kotlin.math.abs(lon - other.lon) < 1e-4
}

class LocationRepository(private val context: Context) {

    private val http = OkHttpClient.Builder().callTimeout(6, TimeUnit.SECONDS).build()

    /**
     * Suggestions pendant la saisie, de deux services gratuits sans clé interrogés en parallèle :
     * - l'autocomplétion de l'IGN (Géoplateforme) : adresses, communes, sommets en France, lieux proches de [near] d'abord ;
     * - le géocodage d'Open-Meteo : villes du monde entier.
     * Repli sur le géocodeur d'Android si les deux échouent.
     */
    suspend fun suggest(query: String, near: Place?): List<Place> = coroutineScope {
        val ign = async(Dispatchers.IO) { runCatching { ignCompletion(query, near) }.getOrNull() }
        val world = async(Dispatchers.IO) { runCatching { openMeteo(query) }.getOrNull() }
        val a = ign.await()
        val b = world.await()
        if (a == null && b == null) return@coroutineScope search(query)
        val merged = mutableListOf<Place>()
        for (p in a.orEmpty() + b.orEmpty()) {
            if (merged.none { it.name == p.name || haversineKm(it, p) < 0.3 }) merged += p
        }
        merged.take(10).ifEmpty { search(query) }
    }

    private fun get(url: okhttp3.HttpUrl): JSONObject =
        http.newCall(Request.Builder().url(url).header("User-Agent", "SolarSearch-Android").build()).execute().use { r ->
            if (!r.isSuccessful) throw IOException("HTTP ${r.code}")
            JSONObject(r.body.string())
        }

    private fun ignCompletion(query: String, near: Place?): List<Place> {
        val url = "https://data.geopf.fr/geocodage/completion".toHttpUrl().newBuilder()
            .addQueryParameter("text", query)
            .addQueryParameter("type", "PositionOfInterest,StreetAddress")
            .addQueryParameter("maximumResponses", "7")
            .apply { near?.let { addQueryParameter("lonlat", "%.4f,%.4f".format(Locale.US, it.lon, it.lat)) } }
            .build()
        val results = get(url).optJSONArray("results") ?: return emptyList()
        return (0 until results.length()).map { i ->
            val r = results.getJSONObject(i)
            val kind = r.optJSONArray("poiType")?.optString(0)?.takeIf { it.isNotBlank() && it != "administratif" }
            val label = r.getString("fulltext") + (kind?.let { " ($it)" } ?: "")
            Place(r.getDouble("y"), r.getDouble("x"), label)
        }
    }

    private fun openMeteo(query: String): List<Place> {
        val url = "https://geocoding-api.open-meteo.com/v1/search".toHttpUrl().newBuilder()
            .addQueryParameter("name", query)
            .addQueryParameter("count", "5")
            .addQueryParameter("language", Locale.getDefault().language.ifBlank { "fr" })
            .build()
        val results = get(url).optJSONArray("results") ?: return emptyList()
        return (0 until results.length()).map { i ->
            val r = results.getJSONObject(i)
            fun s(k: String) = r.optString(k).takeIf { it.isNotBlank() }
            val label = listOfNotNull(s("name"), s("admin1"), s("country")).distinct().joinToString(", ")
            Place(r.getDouble("latitude"), r.getDouble("longitude"), label)
        }
    }

    private fun haversineKm(a: Place, b: Place): Double {
        val dLat = Math.toRadians(b.lat - a.lat)
        val dLon = Math.toRadians(b.lon - a.lon) * kotlin.math.cos(Math.toRadians(a.lat))
        return 6371 * kotlin.math.sqrt(dLat * dLat + dLon * dLon)
    }

    private val fused = LocationServices.getFusedLocationProviderClient(context)

    /** Position actuelle. L'appelant doit avoir obtenu la permission de localisation. */
    @SuppressLint("MissingPermission")
    suspend fun currentPosition(): Pair<Double, Double>? = suspendCancellableCoroutine { cont ->
        val cancellation = CancellationTokenSource()
        fused.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cancellation.token)
            .addOnSuccessListener { loc -> cont.resume(loc?.let { it.latitude to it.longitude }) }
            .addOnFailureListener { cont.resume(null) }
        cont.invokeOnCancellation { cancellation.cancel() }
    }

    @Suppress("DEPRECATION")
    suspend fun search(query: String): List<Place> = withContext(Dispatchers.IO) {
        if (!Geocoder.isPresent()) return@withContext emptyList()
        runCatching {
            Geocoder(context, Locale.getDefault()).getFromLocationName(query, 6).orEmpty()
                .map { Place(it.latitude, it.longitude, it.label()) }
        }.getOrDefault(emptyList())
    }

    @Suppress("DEPRECATION")
    suspend fun nameOf(lat: Double, lon: Double): String = withContext(Dispatchers.IO) {
        val fallback = "%.4f, %.4f".format(Locale.US, lat, lon)
        if (!Geocoder.isPresent()) return@withContext fallback
        runCatching {
            Geocoder(context, Locale.getDefault()).getFromLocation(lat, lon, 1)?.firstOrNull()?.label()
        }.getOrNull() ?: fallback
    }

    private fun Address.label(): String =
        listOfNotNull(featureName?.takeIf { it != locality && it != thoroughfare }, locality ?: subAdminArea, countryName)
            .distinct()
            .joinToString(", ")
            .ifEmpty { "%.4f, %.4f".format(Locale.US, latitude, longitude) }
}
