package com.solarsearch.core.terrain

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * Grille carrée d'altitudes autour d'un lieu, en mètres locaux :
 * x vers l'est, y vers le nord, origine au lieu. Le sommet (i, j) est à
 * x = −[halfExtent] + i·[cell], y = −[halfExtent] + j·[cell] (j = 0 au sud).
 */
class TerrainMesh(
    val size: Int,
    val halfExtent: Double,
    /** Altitudes (m), ligne par ligne du sud au nord : index = j·size + i. */
    val heights: FloatArray,
    val centerLat: Double,
    val centerLon: Double,
) {
    val cell: Double = 2 * halfExtent / (size - 1)

    /** Altitude du lieu (centre de la grille). */
    val centerHeight: Double get() = heightAt(0.0, 0.0)

    val maxHeight: Float = heights.max()

    fun x(i: Int) = -halfExtent + i * cell
    fun y(j: Int) = -halfExtent + j * cell

    fun latOf(y: Double) = centerLat + y / METERS_PER_DEG_LAT
    fun lonOf(x: Double) = centerLon + x / (METERS_PER_DEG_LAT * cos(centerLat * PI / 180))

    /** Altitude interpolée en (x, y) mètres locaux ; bord de grille si hors zone. */
    fun heightAt(x: Double, y: Double): Double = sampleCells((x + halfExtent) / cell, (y + halfExtent) / cell)

    private fun sampleCells(gx: Double, gy: Double): Double {
        val cx = gx.coerceIn(0.0, size - 1.000001)
        val cy = gy.coerceIn(0.0, size - 1.000001)
        val i = floor(cx).toInt()
        val j = floor(cy).toInt()
        val fx = cx - i
        val fy = cy - j
        val a = heights[j * size + i]
        val b = heights[j * size + i + 1]
        val c = heights[(j + 1) * size + i]
        val d = heights[(j + 1) * size + i + 1]
        return (a * (1 - fx) + b * fx) * (1 - fy) + (c * (1 - fx) + d * fx) * fy
    }

    /** Normales unitaires par sommet (x est, y nord, z haut), 3 valeurs par sommet. */
    fun normals(exaggeration: Float = 1f): FloatArray {
        val out = FloatArray(size * size * 3)
        for (j in 0 until size) for (i in 0 until size) {
            val l = heights[j * size + maxOf(i - 1, 0)]
            val r = heights[j * size + minOf(i + 1, size - 1)]
            val s = heights[maxOf(j - 1, 0) * size + i]
            val n = heights[minOf(j + 1, size - 1) * size + i]
            val dx = (r - l) * exaggeration / (2 * cell).toFloat()
            val dy = (n - s) * exaggeration / (2 * cell).toFloat()
            val len = sqrt(dx * dx + dy * dy + 1f)
            val k = (j * size + i) * 3
            out[k] = -dx / len
            out[k + 1] = -dy / len
            out[k + 2] = 1f / len
        }
        return out
    }

    /**
     * Ensoleillement par sommet : 1 si le soleil est visible, 0 si un relief de la grille le masque
     * (lancer de rayon vers le soleil, pas d'une demi-maille), 0 partout quand le soleil est couché.
     * Le relief situé hors de la grille n'est pas pris en compte.
     */
    fun sunlight(azimuth: Double, elevation: Double, exaggeration: Float = 1f, out: FloatArray = FloatArray(size * size)): FloatArray {
        if (elevation <= 0) {
            out.fill(0f)
            return out
        }
        val az = azimuth * PI / 180
        val stepX = sin(az) * 0.5 // en mailles
        val stepY = cos(az) * 0.5
        val rise = tan(elevation * PI / 180) * cell * 0.5 / exaggeration // m d'altitude réelle par pas
        val top = maxHeight.toDouble()
        for (j in 0 until size) for (i in 0 until size) {
            var h = heights[j * size + i].toDouble() + 0.5
            var gx = i.toDouble()
            var gy = j.toDouble()
            var lit = 1f
            while (true) {
                gx += stepX
                gy += stepY
                h += rise
                if (h > top || gx < 0 || gy < 0 || gx > size - 1 || gy > size - 1) break
                if (sampleCells(gx, gy) > h) {
                    lit = 0f
                    break
                }
            }
            out[j * size + i] = lit
        }
        return out
    }

    companion object {
        const val METERS_PER_DEG_LAT = 111_320.0

        /** Échantillonne [source] autour du lieu ; les trous sont comblés à partir des voisins. */
        fun build(source: ElevationSource, lat: Double, lon: Double, halfExtent: Double = 5_000.0, size: Int = 257): TerrainMesh {
            val cell = 2 * halfExtent / (size - 1)
            val mPerDegLon = METERS_PER_DEG_LAT * cos(lat * PI / 180)
            val h = FloatArray(size * size) { k ->
                val i = k % size
                val j = k / size
                source.elevation(lat + (-halfExtent + j * cell) / METERS_PER_DEG_LAT, lon + (-halfExtent + i * cell) / mPerDegLon).toFloat()
            }
            fillHoles(h, size)
            return TerrainMesh(size, halfExtent, h, lat, lon)
        }

        private fun fillHoles(h: FloatArray, size: Int) {
            if (h.none { it.isNaN() }) return
            if (h.all { it.isNaN() }) {
                h.fill(0f)
                return
            }
            repeat(size) {
                var remaining = false
                val copy = h.copyOf()
                for (j in 0 until size) for (i in 0 until size) {
                    if (!copy[j * size + i].isNaN()) continue
                    var sum = 0f
                    var n = 0
                    for ((di, dj) in NEIGHBOURS) {
                        val ni = i + di
                        val nj = j + dj
                        if (ni !in 0 until size || nj !in 0 until size) continue
                        val v = copy[nj * size + ni]
                        if (!v.isNaN()) { sum += v; n++ }
                    }
                    if (n > 0) h[j * size + i] = sum / n else remaining = true
                }
                if (!remaining) return
            }
        }

        private val NEIGHBOURS = listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1)
    }
}
