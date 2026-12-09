package com.solarsearch.data

import android.content.Context
import com.solarsearch.core.terrain.TileMath
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.osmdroid.tileprovider.modules.SqlTileWriter
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.MapTileIndex
import java.util.concurrent.TimeUnit

/**
 * Prépare les lieux favoris pour un usage sans réseau : relief (horizon, 3D), carte de la 3D (plan et topo),
 * carte 2D autour du lieu et dernière prévision météo. Les calculs du soleil et de la lune sont locaux.
 */
class OfflineStore(private val context: Context) {

    private val terrain = TerrainRepository(context)
    private val maps = MapTileRepository(context)
    private val weather = WeatherRepository(context)
    private val http = OkHttpClient.Builder().callTimeout(20, TimeUnit.SECONDS).build()

    /** Renvoie true si tout est disponible hors ligne. */
    suspend fun prepare(place: Place): Boolean {
        val relief = terrain.pinOffline(place.lat, place.lon)
        val map3d = MapStyle.entries.sumOf { maps.pinOffline(it, place.lat, place.lon, MAP3D_HALF_EXTENT_M) }
        val map2d = prefetch2D(place.lat, place.lon)
        val forecast = runCatching { weather.forecast(place.lat, place.lon, persist = true) }.isSuccess
        android.util.Log.i("SolarSearch", "Hors ligne ${place.key} : relief $relief, carte 3D $map3d, carte 2D $map2d manquantes, météo $forecast")
        return relief + map3d + map2d == 0 && forecast
    }

    /** Libère les données des lieux qui ne sont plus favoris. */
    suspend fun keepOnly(favorites: List<Place>) {
        val spots = favorites.map { it.lat to it.lon }
        terrain.keepOffline(spots)
        maps.keepOffline(spots, MAP3D_HALF_EXTENT_M)
        withContext(Dispatchers.IO) { weather.keepOffline(spots) }
    }

    /**
     * Carte 2D (OpenStreetMap) sur un petit rayon, zooms 12 à 16, rangée dans le cache d'osmdroid.
     * Volume modeste et téléchargement une tuile à la fois, comme le demandent les règles d'usage d'OSM
     * (pas de téléchargement en masse ni de zooms 17 et plus).
     */
    private suspend fun prefetch2D(lat: Double, lon: Double): Int = withContext(Dispatchers.IO) {
        val source = TileSourceFactory.MAPNIK
        val writer = SqlTileWriter()
        var missing = 0
        try {
            for ((zoom, radius) in listOf(12 to 6_000.0, 13 to 4_000.0, 14 to 2_500.0, 15 to 1_500.0, 16 to 1_000.0)) {
                for (key in TileMath.tilesAround(lat, lon, radius, zoom)) {
                    val index = MapTileIndex.getTileIndex(zoom, key.x, key.y)
                    if (writer.exists(source, index)) continue
                    val ok = runCatching {
                        val request = Request.Builder()
                            .url(source.getTileURLString(index))
                            .header("User-Agent", context.packageName)
                            .build()
                        http.newCall(request).execute().use { r ->
                            if (!r.isSuccessful) error("HTTP ${r.code}")
                            val bytes = r.body.bytes()
                            writer.saveFile(source, index, bytes.inputStream(), System.currentTimeMillis() + TILE_LIFETIME_MS)
                        }
                    }.getOrDefault(false)
                    if (!ok) missing++
                }
            }
        } finally {
            writer.onDetach()
        }
        missing
    }

    companion object {
        /** Demi-côté de la zone 3D (doit couvrir celle de la vue 3D). */
        const val MAP3D_HALF_EXTENT_M = 5_000.0
        private const val TILE_LIFETIME_MS = 30L * 24 * 3_600_000
    }
}
