package com.solarsearch.core.terrain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TerrainMeshTest {

    /** Plaine à 0 m avec un mur nord-sud de 100 m de haut, sur la colonne centrale. */
    private fun wall(): TerrainMesh {
        val size = 101
        val h = FloatArray(size * size) { k -> if (k % size == 50) 100f else 0f }
        return TerrainMesh(size, 500.0, h, 45.0, 6.0) // maille de 10 m
    }

    @Test
    fun `wall shades the side opposite the sun`() {
        val m = wall()
        // Soleil à l'est, 45° : l'ombre s'étend sur ~100 m à l'ouest du mur.
        val light = m.sunlight(azimuth = 90.0, elevation = 45.0)
        val row = 50 * m.size
        assertEquals(0f, light[row + 45], 0f) // 50 m à l'ouest : à l'ombre
        assertEquals(0f, light[row + 42], 0f) // 80 m à l'ouest : à l'ombre
        assertEquals(1f, light[row + 35], 0f) // 150 m à l'ouest : au soleil
        assertEquals(1f, light[row + 55], 0f) // côté est : au soleil
    }

    @Test
    fun `all lit with sun at zenith, all dark at night`() {
        val m = wall()
        assertTrue(m.sunlight(0.0, 89.9).all { it == 1f })
        assertTrue(m.sunlight(0.0, -3.0).all { it == 0f })
    }

    @Test
    fun `holes are filled and center height is interpolated`() {
        val source = ElevationSource { lat, _ -> if (lat > 45.0) Double.NaN else 200.0 }
        val m = TerrainMesh.build(source, 45.0, 6.0, halfExtent = 1_000.0, size = 21)
        assertTrue(m.heights.none { it.isNaN() })
        assertEquals(200.0, m.centerHeight, 1e-3)
    }

    @Test
    fun `normal of an east-facing slope points east`() {
        val size = 11
        // L'altitude baisse vers l'est : versant exposé à l'est.
        val h = FloatArray(size * size) { k -> (100 - (k % size) * 10).toFloat() }
        val n = TerrainMesh(size, 50.0, h, 45.0, 6.0).normals()
        val k = (5 * size + 5) * 3
        assertTrue(n[k] > 0.5f)
        assertEquals(0f, n[k + 1], 1e-6f)
    }
}
