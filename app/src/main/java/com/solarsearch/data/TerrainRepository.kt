package com.solarsearch.data

import com.solarsearch.R
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.solarsearch.core.terrain.HorizonCalculator
import com.solarsearch.core.terrain.HorizonProfile
import com.solarsearch.core.terrain.LayeredElevation
import com.solarsearch.core.terrain.ElevationSource
import com.solarsearch.core.terrain.Terrarium
import com.solarsearch.core.terrain.TileGrid
import com.solarsearch.core.terrain.TileKey
import com.solarsearch.core.terrain.TileMath
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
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

    private val appContext = context.applicationContext
    private val cacheDir = File(context.cacheDir, "terrarium")

    /** Tuiles des lieux favoris, gardées pour l'usage hors ligne (Android ne vide pas ce dossier). */
    private val offlineDir = File(context.filesDir, "offline/terrarium")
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
        fetchAll(keys, onDone = { onProgress(done.incrementAndGet().toFloat() / keys.size) }) { key, data ->
            val grid = if (key.zoom == FINE_ZOOM) fine else coarse
            synchronized(grid) { grid.put(key, data) }
        }
        if (fine.size == 0 && coarse.size == 0) {
            throw IOException(appContext.getString(R.string.terrain_offline))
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
    suspend fun elevationSource(lat: Double, lon: Double, radius: Double): ElevationSource {
        val fine = TileGrid(FINE_ZOOM)
        val keys = TileMath.tilesAround(lat, lon, radius, FINE_ZOOM)
        fetchAll(keys) { key, data -> synchronized(fine) { fine.put(key, data) } }
        if (fine.size == keys.size) return fine
        // Tuiles fines manquantes : on comble avec le relief moins précis (zoom 10) plutôt que d'inventer un plateau.
        val coarse = TileGrid(COARSE_ZOOM)
        fetchAll(TileMath.tilesAround(lat, lon, radius, COARSE_ZOOM)) { key, data -> synchronized(coarse) { coarse.put(key, data) } }
        if (fine.size == 0 && coarse.size == 0) throw IOException(appContext.getString(R.string.terrain_offline))
        return LayeredElevation(listOf(fine, coarse))
    }

    /**
     * Charge les tuiles [keys] (8 à la fois). Celles qui échouent (réseau saturé, coupure) sont retentées
     * deux fois, après une courte pause. [onTile] reçoit chaque tuile chargée, [onDone] est appelé une fois par tuile.
     */
    private suspend fun fetchAll(
        keys: List<TileKey>,
        onDone: () -> Unit = {},
        onTile: (TileKey, FloatArray) -> Unit,
    ) {
        val semaphore = Semaphore(8)
        var pending = keys
        for (attempt in 0..2) {
            if (pending.isEmpty()) break
            if (attempt > 0) delay(1_000L * attempt)
            val last = attempt == 2
            pending = withContext(Dispatchers.IO) {
                coroutineScope {
                    pending.map { key ->
                        async {
                            val data = semaphore.withPermit { runCatching { loadTile(key) }.getOrNull() }
                            if (data != null) onTile(key, data)
                            if (data != null || last) onDone()
                            key.takeIf { data == null }
                        }
                    }.awaitAll().filterNotNull()
                }
            }
        }
    }

    /**
     * Altitude d'un sommet : point le plus haut dans un rayon de 150 m autour des coordonnées
     * (le modèle de terrain lisse les pointes, et les coordonnées publiées sont parfois un peu décalées).
     */
    suspend fun summitElevation(lat: Double, lon: Double): Double? {
        val grid = runCatching { elevationSource(lat, lon, 600.0) }.getOrNull() ?: return null
        return withContext(Dispatchers.Default) {
            val dLat = 150.0 / 111_320.0
            val dLon = dLat / kotlin.math.cos(Math.toRadians(lat))
            var best = Double.NaN
            for (j in -10..10) for (i in -10..10) {
                if (i * i + j * j > 100) continue
                val h = grid.elevation(lat + dLat * j / 10, lon + dLon * i / 10)
                if (!h.isNaN() && (best.isNaN() || h > best)) best = h
            }
            best.takeUnless { it.isNaN() }
        }
    }

    /** Altitude la plus basse dans un rayon [radius] autour du lieu (fond de vallée), ou null. */
    suspend fun lowestAround(lat: Double, lon: Double, radius: Double = 5_000.0): Double? {
        val grid = runCatching { elevationSource(lat, lon, radius) }.getOrNull() ?: return null
        return withContext(Dispatchers.Default) {
            val dLat = radius / 111_320.0
            val dLon = dLat / kotlin.math.cos(Math.toRadians(lat))
            var min = Double.NaN
            for (j in -40..40) for (i in -40..40) {
                val h = grid.elevation(lat + dLat * j / 40, lon + dLon * i / 40)
                if (!h.isNaN() && (min.isNaN() || h < min)) min = h
            }
            min.takeUnless { it.isNaN() }
        }
    }

    /** Tuiles nécessaires à l'horizon et à la 3D d'un lieu. */
    fun offlineKeys(lat: Double, lon: Double): List<TileKey> =
        TileMath.tilesAround(lat, lon, FINE_RADIUS, FINE_ZOOM) +
            TileMath.tilesAround(lat, lon, HorizonCalculator.Params().maxDistance + 2_000.0, COARSE_ZOOM)

    /** Télécharge si besoin et met de côté les tuiles du lieu. Renvoie le nombre de tuiles manquantes. */
    suspend fun pinOffline(lat: Double, lon: Double): Int {
        val keys = offlineKeys(lat, lon)
        fetchAll(keys) { _, _ -> }
        return withContext(Dispatchers.IO) {
            keys.count { key ->
                val path = "${key.zoom}/${key.x}/${key.y}.png"
                val pinned = File(offlineDir, path)
                if (pinned.exists()) return@count false
                val cached = File(cacheDir, path)
                if (!cached.exists()) return@count true
                pinned.parentFile?.mkdirs()
                runCatching { cached.copyTo(pinned, overwrite = true) }.isFailure
            }
        }
    }

    /** Supprime les tuiles mises de côté qui ne servent plus à aucun des lieux [keep]. */
    suspend fun keepOffline(keep: List<Pair<Double, Double>>) = withContext(Dispatchers.IO) {
        val needed = keep.flatMap { (lat, lon) -> offlineKeys(lat, lon) }
            .map { File(offlineDir, "${it.zoom}/${it.x}/${it.y}.png").path }.toSet()
        offlineDir.walkBottomUp().forEach { f ->
            if (f.isFile && f.path !in needed) f.delete()
            else if (f.isDirectory && f != offlineDir && f.list().isNullOrEmpty()) f.delete()
        }
    }

    private fun loadTile(key: TileKey): FloatArray? {
        val path = "${key.zoom}/${key.x}/${key.y}.png"
        val file = File(offlineDir, path).takeIf { it.exists() } ?: File(cacheDir, path)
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
            .header("User-Agent", "Cimelune-Android")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
            target.parentFile?.mkdirs()
            // Fichier temporaire propre à ce téléchargement : deux chargements simultanés de la même tuile ne se mélangent pas.
            val tmp = File.createTempFile(target.name, ".part", target.parentFile)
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
