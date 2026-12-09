package com.solarsearch.core.astro

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.abs

class SolarPositionTest {
    private val paris = 48.8566 to 2.3522
    private val parisZone = ZoneId.of("Europe/Paris")

    @Test
    fun `summer solstice noon elevation in Paris`() {
        val e = SunEvents.compute(LocalDate.of(2026, 6, 21), parisZone, paris.first, paris.second)
        val geometric = e.noonElevation - SolarPosition.refraction(e.noonElevation)
        assertEquals(90 - paris.first + 23.437, geometric, 0.05)
        assertEquals(180.0, e.noonAzimuth, 0.5)
    }

    @Test
    fun `equinox noon elevation in Paris`() {
        val e = SunEvents.compute(LocalDate.of(2026, 3, 20), parisZone, paris.first, paris.second)
        assertEquals(90 - paris.first, e.noonElevation, 0.3)
    }

    @Test
    fun `solar noon time in Paris`() {
        val e = SunEvents.compute(LocalDate.of(2026, 6, 21), parisZone, paris.first, paris.second)
        val expected = ZonedDateTime.of(2026, 6, 21, 13, 52, 20, 0, parisZone).toInstant()
        assertTrue(abs(e.solarNoon.epochSecond - expected.epochSecond) < 60)
    }

    @Test
    fun `sunrise and sunset in Paris on June 21`() {
        val e = SunEvents.compute(LocalDate.of(2026, 6, 21), parisZone, paris.first, paris.second)
        assertNear(LocalTime.of(5, 47), e.sunrise!!.atZone(parisZone).toLocalTime())
        assertNear(LocalTime.of(21, 58), e.sunset!!.atZone(parisZone).toLocalTime())
    }

    @Test
    fun `sunrise and sunset in Sydney on June 21`() {
        val zone = ZoneId.of("Australia/Sydney")
        val e = SunEvents.compute(LocalDate.of(2026, 6, 21), zone, -33.8688, 151.2093)
        assertNear(LocalTime.of(7, 0), e.sunrise!!.atZone(zone).toLocalTime())
        assertNear(LocalTime.of(16, 54), e.sunset!!.atZone(zone).toLocalTime())
        assertEquals(0.0, abs(e.noonAzimuth - 0.0).coerceAtMost(abs(e.noonAzimuth - 360.0)), 0.5)
    }

    @Test
    fun `polar day and night in Tromso`() {
        val zone = ZoneId.of("Europe/Oslo")
        val summer = SunEvents.compute(LocalDate.of(2026, 6, 21), zone, 69.65, 18.96)
        val winter = SunEvents.compute(LocalDate.of(2026, 12, 21), zone, 69.65, 18.96)
        assertEquals(DayKind.POLAR_DAY, summer.kind)
        assertEquals(DayKind.POLAR_NIGHT, winter.kind)
        assertEquals(24 * 60L, summer.daylight.toMinutes())
        assertEquals(0L, winter.sunshine.toMinutes())
    }

    @Test
    fun `morning sun is in the east`() {
        val t = ZonedDateTime.of(2026, 3, 20, 8, 0, 0, 0, parisZone).toInstant().toEpochMilli()
        val p = SolarPosition.compute(t, paris.first, paris.second)
        assertTrue(p.azimuth in 90.0..120.0)
        assertTrue(p.elevation in 0.0..15.0)
    }

    private fun assertNear(expected: LocalTime, actual: LocalTime, toleranceSeconds: Long = 120) {
        val diff = abs(expected.toSecondOfDay() - actual.toSecondOfDay())
        assertTrue("attendu $expected, obtenu $actual", diff <= toleranceSeconds)
    }
}
