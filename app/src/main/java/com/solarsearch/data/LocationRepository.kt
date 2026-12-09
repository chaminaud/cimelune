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
import java.util.Locale
import kotlin.coroutines.resume

data class Place(val lat: Double, val lon: Double, val name: String)

class LocationRepository(private val context: Context) {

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
