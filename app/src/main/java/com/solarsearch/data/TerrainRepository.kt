package com.solarsearch.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.solarsearch.core.terrain.HorizonCalculator
import com.solarsearch.core.terrain.HorizonProfile
import com.solarsearch.core.terrain.LayeredElevation
import com.solarsearch.core.terrain.Terrarium
import com.solarsearch.core.terrain.TileGrid
import com.solarsearch.core.terrain.TileKey
import com.solarsearch.core.terrain.TileMath
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

/**
 * Télécharge (avec cache disque) les tuiles d'altitude autour d'un lieu
 * et calcule le profil d'horizon.
 *
 * Deux niveaux de détail : zoom 12 (~25 m/pixel) à proximité, zoom 10 (~100 m/pixel) au loin.
 */
class TerrainRepository(context: Context) {

    private val cacheDir = File(context.cacheDir, "terrarium")
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()
    private val memo = object : LinkedHashMap<String, HorizonProfile>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, HorizonProfile>?) = size > 8
    }

    suspend fun horizon(
        lat: Double,
        lon: Double,
        eyeHeight: Double = 1.7,
        onProgress: (Float) -> Unit = {},
    ): HorizonProfile {
        val memoKey = "%.5f,%.5f,%.1f".format(java.util.Locale.US, lat, lon, eyeHeight)
        synchronized(memo) { memo[memoKey] }?.let { return it }

        val fine = TileGrid(FINE_ZOOM)
        val coarse = TileGrid(COARSE_ZOOM)
        val keys = TileMath.tilesAround(lat, lon, FINE_RADIUS, FINE_ZOOM) +
            TileMath.tilesAround(lat, lon, HorizonCalculator.Params().maxDistance + 2_000.0, COARSE_ZOOM)

        val done = AtomicInteger()
        val semaphore = Semaphore(8)
        withContext(Dispatchers.IO) {
            coroutineScope {
                keys.map { key ->
                    async {
                        val data = semaphore.withPermit { runCatching { loadTile(key) }.getOrNull() }
                        if (data != null) {
                            val grid = if (key.zoom == FINE_ZOOM) fine else coarse
                            synchronized(grid) { grid.put(key, data) }
                        }
                        onProgress(done.incrementAndGet().toFloat() / keys.size)
                    }
                }.awaitAll()
            }
        }
        if (fine.size == 0 && coarse.size == 0) {
            throw IOException("Relief indisponible : vérifiez la connexion internet")
        }

        val context = currentCoroutineContext()
        val profile = withContext(Dispatchers.Default) {
            HorizonCalculator.compute(
                source = LayeredElevation(listOf(fine, coarse)),
                lat = lat,
                lon = lon,
                params = HorizonCalculator.Params(eyeHeight = eyeHeight),
                isCancelled = { !context.isActive },
            )
        }
        synchronized(memo) { memo[memoKey] = profile }
        return profile
    }

    /**
     * Altitudes fines (zoom 12) dans un rayon [radius] autour du lieu, pour la vue 3D.
     * Les tuiles sont en général déjà en cache après le calcul de l'horizon.
     */
    suspend fun elevationSource(lat: Double, lon: Double, radius: Double): TileGrid {
        val grid = TileGrid(FINE_ZOOM)
        val keys = TileMath.tilesAround(lat, lon, radius, FINE_ZOOM)
        val semaphore = Semaphore(8)
        withContext(Dispatchers.IO) {
            coroutineScope {
                keys.map { key ->
                    async {
                        val data = semaphore.withPermit { runCatching { loadTile(key) }.getOrNull() }
                        if (data != null) synchronized(grid) { grid.put(key, data) }
                    }
                }.awaitAll()
            }
        }
        if (grid.size == 0) throw IOException("Relief indisponible : vérifiez la connexion internet")
        return grid
    }

    private fun loadTile(key: TileKey): FloatArray? {
        val file = File(cacheDir, "${key.zoom}/${key.x}/${key.y}.png")
        if (!file.exists()) download(key, file)
        val options = BitmapFactory.Options().apply {
            inPreferredConfig = Bitmap.Config.ARGB_8888
            inPremultiplied = false
        }
        val bitmap = BitmapFactory.decodeFile(file.path, options) ?: run {
            file.delete()
            return null
        }
        val size = Terrarium.TILE_SIZE
        if (bitmap.width != size || bitmap.height != size) {
            bitmap.recycle()
            return null
        }
        val pixels = IntArray(size * size)
        bitmap.getPixels(pixels, 0, size, 0, 0, size, size)
        bitmap.recycle()
        return Terrarium.decodeAll(pixels)
    }

    private fun download(key: TileKey, target: File) {
        val request = Request.Builder()
            .url(Terrarium.url(key))
            .header("User-Agent", "SolarSearch-Android")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
            target.parentFile?.mkdirs()
            val tmp = File(target.path + ".part")
            tmp.outputStream().use { out -> response.body.byteStream().copyTo(out) }
            if (!tmp.renameTo(target)) tmp.delete()
        }
    }

    companion object {
        const val FINE_ZOOM = 12
        const val COARSE_ZOOM = 10
        const val FINE_RADIUS = 8_000.0
    }
}
