package com.solarsearch.core.astro

import com.solarsearch.core.terrain.HorizonProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.abs

class SunEventsTerrainTest {
    private val zone = ZoneId.of("Europe/Paris")
    private val date = LocalDate.of(2026, 6, 21)
    private val lat = 48.8566
    private val lon = 2.3522

    @Test
    fun `flat horizon matches astronomical sunrise`() {
        val e = SunEvents.compute(date, zone, lat, lon, HorizonProfile.flat())
        assertTrue(abs(e.terrainSunrise!!.epochSecond - e.sunrise!!.epochSecond) < 90)
        assertTrue(abs(e.terrainSunset!!.epochSecond - e.sunset!!.epochSecond) < 90)
        assertTrue(abs(e.sunshine.toMinutes() - e.daylight.toMinutes()) < 4)
    }

    @Test
    fun `eastern ridge delays sunrise`() {
        // Crête de 10° entre les azimuts 0 et 180.
        val angles = FloatArray(720) { if (it < 360) 10f else 0f }
        val e = SunEvents.compute(date, zone, lat, lon, HorizonProfile(angles, 0.0))
        val delay = Duration.between(e.sunrise, e.terrainSunrise).toMinutes()
        assertTrue("retard $delay min", delay > 60)
        assertTrue(abs(e.terrainSunset!!.epochSecond - e.sunset!!.epochSecond) < 90)
    }

    @Test
    fun `isolated peak hides the sun then it reappears`() {
        val noon = SunEvents.compute(date, zone, lat, lon)
        // Un pic de 80° de haut, 4° de large, juste derrière le soleil de midi.
        val angles = FloatArray(720) { i ->
            val az = i / 2.0
            if (abs(az - noon.noonAzimuth) < 2.0) 80f else 0f
        }
        val e = SunEvents.compute(date, zone, lat, lon, HorizonProfile(angles, 0.0))
        assertEquals(4, e.terrainCrossings.size)
        assertTrue(e.sunshine < e.daylight)
    }
}
