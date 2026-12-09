package com.solarsearch.core.weather

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class WeatherTest {

    /** Altitudes typiques des niveaux 1000…700 hPa ; couverture choisie par niveau. */
    private fun levels(vararg cover: Double): List<CloudLevel> =
        listOf(110.0, 330.0, 550.0, 780.0, 1_010.0, 1_480.0, 1_950.0, 3_000.0).zip(cover.toList()) { h, c -> CloudLevel(h, c) }

    private fun hour(code: Int = 0, visibility: Double? = 20_000.0, levels: List<CloudLevel> = emptyList(), at: String = "2026-12-10T07:00:00Z") =
        WeatherHour(Instant.parse(at), code, 50.0, 50.0, visibility, 2.0, 1.0, levels)

    @Test
    fun `cloud layer bounds are midway to clear levels`() {
        val l = WeatherAnalysis.layers(levels(10.0, 90.0, 95.0, 80.0, 20.0, 10.0, 0.0, 0.0))
        assertEquals(1, l.size)
        assertEquals(220.0, l[0].bottomM, 0.1)
        assertEquals(895.0, l[0].topM, 0.1)
    }

    @Test
    fun `sea of clouds when the layer tops out below the place`() {
        val h = hour(levels = levels(10.0, 90.0, 95.0, 80.0, 20.0, 10.0, 0.0, 0.0))
        val info = WeatherAnalysis.fog(h, elevationM = 1_040.0)
        assertEquals(FogKind.SEA_OF_CLOUDS, info!!.kind)
        // Au fond de la vallée, dans la couche : brouillard.
        assertEquals(FogKind.FOG, WeatherAnalysis.fog(h, elevationM = 400.0)!!.kind)
    }

    @Test
    fun `levels below the valley floor are ignored`() {
        // Couche « nuageuse » sous le fond de vallée (500 m) : sans objet.
        val h = hour(levels = levels(90.0, 90.0, 10.0, 0.0, 0.0, 0.0, 0.0, 0.0))
        assertEquals(FogKind.SEA_OF_CLOUDS, WeatherAnalysis.fog(h, 1_040.0)!!.kind)
        assertNull(WeatherAnalysis.fog(h, 1_040.0, groundM = 500.0))
    }

    @Test
    fun `fog from weather code or visibility, nothing when clear`() {
        assertEquals(FogKind.FOG, WeatherAnalysis.fog(hour(code = 45), 178.0)!!.kind)
        assertEquals(FogKind.FOG, WeatherAnalysis.fog(hour(visibility = 300.0), 178.0)!!.kind)
        assertNull(WeatherAnalysis.fog(hour(), 178.0))
    }

    @Test
    fun `morning events need two foggy hours`() {
        val zone = ZoneId.of("UTC")
        val hours = (6..10).map { hour(code = if (it in 7..8) 45 else 0, at = "2026-12-10T%02d:00:00Z".format(it)) } +
            (6..10).map { hour(code = if (it == 7) 45 else 0, at = "2026-12-11T%02d:00:00Z".format(it)) }
        val events = WeatherAnalysis.mornings(hours, 178.0, zone)
        assertEquals(1, events.size)
        assertEquals("2026-12-10", events[0].date.toString())
        assertEquals(FogKind.FOG, events[0].kind)
    }
}
