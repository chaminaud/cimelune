package com.solarsearch.core.terrain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max

class TerrainTest {

    @Test
    fun `terrarium decoding`() {
        assertEquals(0f, Terrarium.decode(0xFF800000.toInt()), 1e-4f)
        assertEquals(100.5f, Terrarium.decode(0xFF806480.toInt()), 1e-4f)
        assertEquals(-32768f, Terrarium.decode(0xFF000000.toInt()), 1e-4f)
    }

    @Test
    fun `mercator round trip`() {
        val z = 12
        val py = TileMath.latToPixelY(45.9237, z)
        assertEquals(45.9237, TileMath.pixelYToLat(py, z), 1e-9)
    }

    @Test
    fun `tile grid returns constant elevation inside loaded tiles`() {
        val grid = TileGrid(12)
        TileMath.tilesAround(45.0, 6.0, 5_000.0, 12).forEach { grid.put(it, FloatArray(256 * 256) { 1234f }) }
        assertEquals(1234.0, grid.elevation(45.0, 6.0), 1e-6)
        assertEquals(1234.0, grid.elevation(45.03, 6.04), 1e-6)
        assertTrue(grid.elevation(46.0, 6.0).isNaN())
    }

    @Test
    fun `cone mountain to the north`() {
        val lat = 45.0
        val lon = 6.0
        val mPerDegLat = PI * EARTH_RADIUS / 180.0
        // Cône de 1000 m de haut, base de 2 km de rayon, à 10 km au nord.
        val peakLat = lat + 10_000.0 / mPerDegLat
        val source = ElevationSource { la, lo ->
            val dn = (la - peakLat) * mPerDegLat
            val de = (lo - lon) * mPerDegLat * cos(lat * PI / 180.0)
            max(0.0, 1000.0 * (1 - hypot(dn, de) / 2000.0))
        }
        val profile = HorizonCalculator.compute(source, lat, lon)

        val drop = 10_000.0 * 10_000.0 * (1 - HorizonCalculator.REFRACTION_K) / (2 * EARTH_RADIUS)
        val expected = atan2(1000.0 - 1.7 - drop, 10_000.0) * 180 / PI
        assertEquals(expected, profile.at(0.0), 0.15)
        assertEquals(0.0, profile.at(180.0), 0.1)
        assertTrue(profile.at(90.0) < 0.1)
    }
}
