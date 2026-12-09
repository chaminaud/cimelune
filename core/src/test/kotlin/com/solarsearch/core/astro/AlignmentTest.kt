package com.solarsearch.core.astro

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.Instant

class AlignmentTest {

    private val lat = 45.924
    private val lon = 6.869

    @Test
    fun `finds the sun when it passes exactly in front of the target`() {
        val at = Instant.parse("2026-06-21T18:00:00Z")
        val sun = SolarPosition.compute(at.toEpochMilli(), lat, lon)
        val target = AlignTarget("test", sun.azimuth, sun.apparentElevation)
        val found = AlignmentFinder.find(
            target, lat, lon, Instant.parse("2026-06-15T00:00:00Z"), Instant.parse("2026-06-28T00:00:00Z"), setOf(Body.SUN), tolerance = 0.3,
        )
        val best = found.minBy { kotlin.math.abs(it.offset) }
        assertTrue(Duration.between(at, best.time).abs().seconds < 60)
        assertEquals(0.0, best.offset, 0.02)
        assertTrue(best.touches)
        assertTrue(!best.rising)
        // Près du solstice, la hauteur à azimut donné varie peu : plusieurs jours voisins s'alignent aussi.
        assertTrue(found.size in 3..13)
    }

    @Test
    fun `finds the moon in front of the target`() {
        val at = Instant.parse("2026-03-03T20:00:00Z")
        val moon = LunarPosition.compute(at.toEpochMilli(), lat, lon)
        val target = AlignTarget("test", moon.azimuth, moon.apparentElevation)
        val found = AlignmentFinder.find(
            target, lat, lon, Instant.parse("2026-03-01T00:00:00Z"), Instant.parse("2026-03-06T00:00:00Z"), setOf(Body.MOON), tolerance = 0.5,
        )
        assertEquals(1, found.size)
        assertTrue(Duration.between(at, found[0].time).abs().seconds < 60)
        assertTrue(found[0].illumination!! > 0.9)
    }

    @Test
    fun `summit direction and elevation`() {
        // Mont Blanc (4 806 m) vu de Chamonix (1 040 m) : plein sud, une vingtaine de degrés de hauteur.
        val t = AlignTarget.summit("Mont Blanc", lat, lon, 1_042.0, 45.8326, 6.8652, 4_806.0)
        assertEquals(10_200.0, t.distanceM!!, 300.0)
        assertEquals(181.9, t.azimuth, 1.0)
        assertEquals(20.2, t.elevation, 0.5)
    }
}
