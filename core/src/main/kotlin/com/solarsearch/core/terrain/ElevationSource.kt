package com.solarsearch.core.terrain

import kotlin.math.floor

/** Source d'altitude : renvoie l'altitude (m) en un point, ou NaN si inconnue. */
fun interface ElevationSource {
    fun elevation(lat: Double, lon: Double): Double
}

/**
 * Mosaïque de tuiles Terrarium d'un même niveau de zoom,
 * interrogée par interpolation bilinéaire.
 */
class TileGrid(val zoom: Int) : ElevationSource {
    private val tiles = HashMap<TileKey, FloatArray>()
    private val n = 1 shl zoom

    fun put(key: TileKey, elevations: FloatArray) {
        require(key.zoom == zoom) { "Mauvais niveau de zoom" }
        require(elevations.size == Terrarium.TILE_SIZE * Terrarium.TILE_SIZE)
        tiles[key] = elevations
    }

    val size: Int get() = tiles.size

    override fun elevation(lat: Double, lon: Double): Double {
        // Le pixel (i, j) a son centre en (i + 0.5, j + 0.5).
        val px = TileMath.lonToPixelX(lon, zoom) - 0.5
        val py = TileMath.latToPixelY(lat, zoom) - 0.5
        val x0 = floor(px).toLong()
        val y0 = floor(py).toLong()
        val fx = px - x0
        val fy = py - y0
        val a = sample(x0, y0)
        val b = sample(x0 + 1, y0)
        val c = sample(x0, y0 + 1)
        val d = sample(x0 + 1, y0 + 1)
        if (a.isNaN() || b.isNaN() || c.isNaN() || d.isNaN()) return Double.NaN
        return (a * (1 - fx) + b * fx) * (1 - fy) + (c * (1 - fx) + d * fx) * fy
    }

    private fun sample(gx: Long, gy: Long): Double {
        val size = Terrarium.TILE_SIZE
        val worldPixels = n.toLong() * size
        val x = Math.floorMod(gx, worldPixels)
        val y = gy.coerceIn(0, worldPixels - 1)
        val tile = tiles[TileKey(zoom, (x / size).toInt(), (y / size).toInt())] ?: return Double.NaN
        return tile[(y % size).toInt() * size + (x % size).toInt()].toDouble()
    }
}

/** Interroge les sources dans l'ordre et renvoie la première altitude connue. */
class LayeredElevation(private val layers: List<ElevationSource>) : ElevationSource {
    override fun elevation(lat: Double, lon: Double): Double {
        for (layer in layers) {
            val h = layer.elevation(lat, lon)
            if (!h.isNaN()) return h
        }
        return Double.NaN
    }
}
