package com.solarsearch.core.astro

import com.solarsearch.core.export.Gpx
import com.solarsearch.core.export.GpxTrack
import com.solarsearch.core.export.GpxWaypoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.abs

class MoonTest {

    @Test
    fun `Meeus example 47a ecliptic coordinates`() {
        // 1992 avril 12, 0 h TD : λ = 133,162655°, β = −3,229126°, Δ = 368 409,7 km.
        val t = (2_448_724.5 - 2_451_545.0) / 36_525.0
        val e = LunarPosition.ecliptic(t)
        // λ de Meeus inclut la nutation (+0,004610°).
        assertEquals(133.162655, e.longitude, 0.02)
        assertEquals(-3.229126, e.latitude, 0.01)
        assertEquals(368_409.7, e.distanceKm, 20.0)
    }

    @Test
    fun `full and new moon illumination`() {
        // Pleine lune du 3 mars 2026 ~11:38 UTC, nouvelle lune du 17 février 2026 ~12:01 UTC.
        val full = LunarPosition.compute(ZonedDateTime.of(2026, 3, 3, 11, 38, 0, 0, ZoneId.of("UTC")).toInstant().toEpochMilli(), 48.85, 2.35)
        val new = LunarPosition.compute(ZonedDateTime.of(2026, 2, 17, 12, 1, 0, 0, ZoneId.of("UTC")).toInstant().toEpochMilli(), 48.85, 2.35)
        assertTrue("full ${full.illumination}", full.illumination > 0.99)
        assertTrue("new ${new.illumination}", new.illumination < 0.01)
        assertEquals(MoonPhase.FULL, full.phase)
        assertEquals(MoonPhase.NEW, new.phase)
    }

    @Test
    fun `moonrise and moonset in Paris`() {
        // Référence oorth.com, Paris (heure locale).
        val zone = ZoneId.of("Europe/Paris")
        val d = MoonEvents.compute(LocalDate.of(2026, 3, 3), zone, 48.8566, 2.3522)
        assertNotNull(d.moonrise)
        assertNotNull(d.moonset)
        assertNear(LocalTime.of(18, 52), d.moonrise!!.atZone(zone).toLocalTime(), 3)
        assertNear(LocalTime.of(7, 28), d.moonset!!.atZone(zone).toLocalTime(), 3)
        val d2 = MoonEvents.compute(LocalDate.of(2026, 3, 14), zone, 48.8566, 2.3522)
        assertNear(LocalTime.of(5, 21), d2.moonrise!!.atZone(zone).toLocalTime(), 3)
        assertNear(LocalTime.of(13, 26), d2.moonset!!.atZone(zone).toLocalTime(), 3)
    }

    @Test
    fun `gpx is well formed and escaped`() {
        val gpx = Gpx.write(
            listOf(GpxWaypoint(45.9, 6.87, "Lac <bleu> & co", 1035.0, "lever 07:12")),
            listOf(GpxTrack("Lever", listOf(45.9 to 6.87, 45.91 to 6.88))),
        )
        assertTrue(gpx.contains("Lac &lt;bleu&gt; &amp; co"))
        assertTrue(gpx.contains("""<wpt lat="45.9000000" lon="6.8700000">"""))
        assertTrue(gpx.contains("<ele>1035.0</ele>"))
        assertEquals(2, Regex("<trkpt ").findAll(gpx).count())
    }

    @Test
    fun `destination 1 km north`() {
        val (lat, lon) = Gpx.destination(45.0, 6.0, 0.0, 1000.0)
        assertEquals(45.0 + 1000.0 / 111_195.0, lat, 1e-5)
        assertEquals(6.0, lon, 1e-9)
        val (_, lonE) = Gpx.destination(0.0, 179.999, 90.0, 1000.0)
        assertTrue(lonE < -179.9)
    }

    private fun assertNear(expected: LocalTime, actual: LocalTime, toleranceMinutes: Int) {
        val diff = abs(expected.toSecondOfDay() - actual.toSecondOfDay()) / 60
        assertTrue("attendu $expected, obtenu $actual", diff <= toleranceMinutes)
    }
}
