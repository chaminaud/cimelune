package com.solarsearch.data

import com.solarsearch.R
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Rect
import android.graphics.RectF
import com.solarsearch.core.terrain.TileMath
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.floor
import kotlin.math.max

enum class MapStyle(val label: Int, val attribution: String) {
    PLAN(R.string.map_plan, "© OpenStreetMap"),
    TOPO(R.string.map_topo, "© OpenStreetMap, SRTM · style © OpenTopoMap (CC-BY-SA)"),
}

/** Image de la carte sur une zone, et son emprise en coordonnées pixel Web Mercator. */
class MapImage(
    val bitmap: Bitmap,
    val zoom: Int,
    val pxMin: Double,
    val pyMin: Double,
    /** Nombre de pixels Web Mercator (au zoom [zoom]) couverts par l'image, en largeur et hauteur. */
    val pxSpan: Double,
    val pySpan: Double,
) {
    fun u(lon: Double) = ((TileMath.lonToPixelX(lon, zoom) - pxMin) / pxSpan).toFloat()
    fun v(lat: Double) = ((TileMath.latToPixelY(lat, zoom) - pyMin) / pySpan).toFloat()
}

/**
 * Télécharge (avec cache disque) les tuiles de carte d'une zone et les assemble en une image,
 * pour habiller le relief 3D. Peu de requêtes en parallèle, conformément aux règles d'usage d'OSM.
 */
class MapTileRepository(context: Context) {

    private val appContext = context.applicationContext
    private val cacheDir = File(context.cacheDir, "maptiles")

    /** Tuiles des lieux favoris, gardées pour l'usage hors ligne. */
    private val offlineDir = File(context.filesDir, "offline/maptiles")
    private val userAgent = "Cimelune-Android/1.0 (${context.packageName})"
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    suspend fun image(
        style: MapStyle,
        south: Double,
        west: Double,
        north: Double,
        east: Double,
        zoom: Int = 14,
        onProgress: (Float) -> Unit = {},
    ): MapImage = withContext(Dispatchers.IO) {
        val pxMin = TileMath.lonToPixelX(west, zoom)
        val pxMax = TileMath.lonToPixelX(east, zoom)
        val pyMin = TileMath.latToPixelY(north, zoom)
        val pyMax = TileMath.latToPixelY(south, zoom)
        val tile = 256
        val tx0 = floor(pxMin / tile).toInt()
        val tx1 = floor(pxMax / tile).toInt()
        val ty0 = floor(pyMin / tile).toInt()
        val ty1 = floor(pyMax / tile).toInt()

        val spanX = pxMax - pxMin
        val spanY = pyMax - pyMin
        val scale = minOf(1.0, MAX_SIZE / max(spanX, spanY))
        val width = (spanX * scale).toInt().coerceAtLeast(1)
        val height = (spanY * scale).toInt().coerceAtLeast(1)
        val out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(Color.rgb(0xE8, 0xE4, 0xD8))

        val keys = (tx0..tx1).flatMap { x -> (ty0..ty1).map { y -> x to y } }
        val done = AtomicInteger()
        val semaphore = Semaphore(2)
        var loaded = 0
        coroutineScope {
            keys.map { (x, y) ->
                async {
                    val bmp = semaphore.withPermit { runCatching { load(style, zoom, x, y) }.getOrNull() }
                    onProgress(done.incrementAndGet().toFloat() / keys.size)
                    Triple(x, y, bmp)
                }
            }.awaitAll()
        }.forEach { (x, y, bmp) ->
            bmp ?: return@forEach
            loaded++
            val left = ((x * tile - pxMin) * scale).toFloat()
            val top = ((y * tile - pyMin) * scale).toFloat()
            canvas.drawBitmap(bmp, Rect(0, 0, bmp.width, bmp.height), RectF(left, top, left + (tile * scale).toFloat(), top + (tile * scale).toFloat()), null)
            bmp.recycle()
        }
        if (loaded == 0) throw IOException(appContext.getString(R.string.map_offline))
        MapImage(out, zoom, pxMin, pyMin, spanX, spanY)
    }

    /** Chemins des tuiles couvrant la vue 3D d'un lieu (±[halfExtentM] autour). */
    private fun offlinePaths(style: MapStyle, lat: Double, lon: Double, halfExtentM: Double, zoom: Int = 14): List<Triple<Int, Int, String>> {
        val dLat = halfExtentM / 111_320.0
        val dLon = dLat / kotlin.math.cos(Math.toRadians(lat))
        val tile = 256
        val n = 1 shl zoom
        val x0 = floor(TileMath.lonToPixelX(lon - dLon, zoom) / tile).toInt()
        val x1 = floor(TileMath.lonToPixelX(lon + dLon, zoom) / tile).toInt()
        val y0 = floor(TileMath.latToPixelY(lat + dLat, zoom) / tile).toInt()
        val y1 = floor(TileMath.latToPixelY(lat - dLat, zoom) / tile).toInt()
        return (x0..x1).flatMap { x -> (y0..y1).filter { it in 0 until n }.map { y ->
            val wx = Math.floorMod(x, n)
            Triple(wx, y, "${style.name.lowercase()}/$zoom/$wx/$y.png")
        } }
    }

    /** Télécharge si besoin et met de côté la carte 3D du lieu. Renvoie le nombre de tuiles manquantes. */
    suspend fun pinOffline(style: MapStyle, lat: Double, lon: Double, halfExtentM: Double): Int = withContext(Dispatchers.IO) {
        offlinePaths(style, lat, lon, halfExtentM).count { (x, y, path) ->
            val pinned = File(offlineDir, path)
            if (pinned.exists()) return@count false
            val cached = File(cacheDir, path)
            if (!cached.exists()) runCatching { download(url(style, 14, x, y), cached) }
            if (!cached.exists()) return@count true
            pinned.parentFile?.mkdirs()
            runCatching { cached.copyTo(pinned, overwrite = true) }.isFailure
        }
    }

    suspend fun keepOffline(keep: List<Pair<Double, Double>>, halfExtentM: Double) = withContext(Dispatchers.IO) {
        val needed = keep.flatMap { (lat, lon) ->
            MapStyle.entries.flatMap { st -> offlinePaths(st, lat, lon, halfExtentM).map { File(offlineDir, it.third).path } }
        }.toSet()
        offlineDir.walkBottomUp().forEach { f ->
            if (f.isFile && f.path !in needed) f.delete()
            else if (f.isDirectory && f != offlineDir && f.list().isNullOrEmpty()) f.delete()
        }
    }

    private fun load(style: MapStyle, zoom: Int, x: Int, y: Int): Bitmap? {
        val n = 1 shl zoom
        val wx = Math.floorMod(x, n)
        if (y !in 0 until n) return null
        val path = "${style.name.lowercase()}/$zoom/$wx/$y.png"
        val file = File(offlineDir, path).takeIf { it.exists() } ?: File(cacheDir, path)
        if (!file.exists()) download(url(style, zoom, wx, y), file)
        return BitmapFactory.decodeFile(file.path) ?: run {
            file.delete()
            null
        }
    }

    private fun url(style: MapStyle, z: Int, x: Int, y: Int) = when (style) {
        MapStyle.PLAN -> "https://tile.openstreetmap.org/$z/$x/$y.png"
        MapStyle.TOPO -> "https://${"abc"[(x + y) % 3]}.tile.opentopomap.org/$z/$x/$y.png"
    }

    private fun download(url: String, target: File) {
        val request = Request.Builder().url(url).header("User-Agent", userAgent).build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
            target.parentFile?.mkdirs()
            val tmp = File.createTempFile(target.name, ".part", target.parentFile)
            tmp.outputStream().use { out -> response.body.byteStream().copyTo(out) }
            if (!tmp.renameTo(target)) tmp.delete()
        }
    }

    private companion object {
        const val MAX_SIZE = 2048.0
    }
}
