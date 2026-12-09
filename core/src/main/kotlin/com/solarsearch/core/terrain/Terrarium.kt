package com.solarsearch.core.terrain

import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.sinh
import kotlin.math.tan

/** Identifiant d'une tuile Web Mercator (schéma XYZ). */
data class TileKey(val zoom: Int, val x: Int, val y: Int)

/** Décodage des tuiles d'altitude au format Terrarium (Mapzen / AWS Terrain Tiles). */
object Terrarium {
    const val TILE_SIZE = 256

    fun url(key: TileKey) =
        "https://s3.amazonaws.com/elevation-tiles-prod/terrarium/${key.zoom}/${key.x}/${key.y}.png"

    /** Altitude en mètres codée dans un pixel ARGB. */
    fun decode(argb: Int): Float {
        val r = (argb shr 16) and 0xFF
        val g = (argb shr 8) and 0xFF
        val b = argb and 0xFF
        return (r * 256f + g + b / 256f) - 32768f
    }

    fun decodeAll(pixels: IntArray): FloatArray = FloatArray(pixels.size) { decode(pixels[it]) }
}

/** Conversions entre coordonnées géographiques et coordonnées pixel globales Web Mercator. */
object TileMath {
    private const val MAX_LAT = 85.05112878

    fun lonToPixelX(lon: Double, zoom: Int): Double =
        (lon + 180.0) / 360.0 * worldSize(zoom)

    fun latToPixelY(lat: Double, zoom: Int): Double {
        val l = lat.coerceIn(-MAX_LAT, MAX_LAT) * PI / 180.0
        return (1.0 - ln(tan(l) + 1.0 / cos(l)) / PI) / 2.0 * worldSize(zoom)
    }

    fun pixelYToLat(py: Double, zoom: Int): Double {
        val n = PI - 2.0 * PI * py / worldSize(zoom)
        return atan(sinh(n)) * 180.0 / PI
    }

    fun worldSize(zoom: Int): Double = Terrarium.TILE_SIZE.toDouble() * (1 shl zoom)

    /** Taille approximative d'un pixel au sol, en mètres. */
    fun metersPerPixel(lat: Double, zoom: Int): Double =
        2 * PI * EARTH_RADIUS * cos(lat * PI / 180.0) / worldSize(zoom)

    /** Tuiles couvrant un carré de rayon [radiusMeters] centré sur le point. */
    fun tilesAround(lat: Double, lon: Double, radiusMeters: Double, zoom: Int): List<TileKey> {
        val dLat = radiusMeters / EARTH_RADIUS * 180.0 / PI
        val dLon = dLat / cos(lat * PI / 180.0).coerceAtLeast(0.01)
        val n = 1 shl zoom
        val x0 = floor(lonToPixelX(lon - dLon, zoom) / Terrarium.TILE_SIZE).toInt()
        val x1 = floor(lonToPixelX(lon + dLon, zoom) / Terrarium.TILE_SIZE).toInt()
        val y0 = floor(latToPixelY(lat + dLat, zoom) / Terrarium.TILE_SIZE).toInt().coerceIn(0, n - 1)
        val y1 = floor(latToPixelY(lat - dLat, zoom) / Terrarium.TILE_SIZE).toInt().coerceIn(0, n - 1)
        val keys = mutableListOf<TileKey>()
        for (y in y0..y1) for (x in x0..x1) {
            keys += TileKey(zoom, Math.floorMod(x, n), y)
        }
        return keys.distinct()
    }
}

const val EARTH_RADIUS = 6_371_000.0
