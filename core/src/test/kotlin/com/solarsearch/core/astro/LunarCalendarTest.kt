package com.solarsearch.core.astro

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneId
import kotlin.math.abs

/**
 * Références : EarthSky / EclipseWise (éclipses de 2026), timeanddate / Live Science (pleines lunes 2026, UTC).
 */
class LunarCalendarTest {
    private val utc = ZoneId.of("UTC")
    private val paris = ZoneId.of("Europe/Paris")

    private val year2026 = LunarCalendar.events(
        Instant.parse("2026-01-01T00:00:00Z"), Instant.parse("2027-01-01T00:00:00Z"),
        48.8566, 2.3522, paris,
    )

    private fun full(at: String) = year2026
        .filter { it.kind == LunarPhaseKind.FULL_MOON }
        .minBy { abs(it.time.epochSecond - Instant.parse(at).epochSecond) }

    private fun assertNearTime(expected: String, actual: Instant?, minutes: Long) {
        assertNotNull(actual)
        val diff = abs(actual!!.epochSecond - Instant.parse(expected).epochSecond) / 60
        assertTrue("attendu $expected, obtenu $actual", diff <= minutes)
    }

    @Test
    fun `full moon times of 2026`() {
        assertEquals(13, year2026.count { it.kind == LunarPhaseKind.FULL_MOON })
        for (t in listOf(
            "2026-01-03T10:02:00Z", "2026-03-03T11:37:00Z", "2026-05-01T17:23:00Z",
            "2026-05-31T08:45:00Z", "2026-11-24T14:53:00Z", "2026-12-24T01:28:00Z",
        )) assertNearTime(t, full(t).time, 5)
    }

    @Test
    fun `phases alternate in order`() {
        val kinds = year2026.map { it.kind }
        for (i in 1 until kinds.size) {
            assertEquals((kinds[i - 1].ordinal + 1) % 4, kinds[i].ordinal)
        }
    }

    @Test
    fun `blue moon and micromoon on May 31 2026`() {
        val may31 = full("2026-05-31T08:45:00Z")
        assertTrue(LunarSpecial.BLUE_MOON in may31.specials)
        assertTrue(LunarSpecial.MICROMOON in may31.specials)
        assertFalse(LunarSpecial.BLUE_MOON in full("2026-05-01T17:23:00Z").specials)
    }

    @Test
    fun `December 2026 supermoon`() {
        val dec = full("2026-12-24T01:28:00Z")
        assertTrue("distance ${dec.distanceKm}", LunarSpecial.SUPERMOON in dec.specials)
        assertTrue(dec.distanceKm < 358_000)
    }

    @Test
    fun `total lunar eclipse of March 3 2026`() {
        val e = full("2026-03-03T11:37:00Z").eclipse
        assertNotNull(e)
        assertEquals(EclipseKind.TOTAL, e!!.kind)
        assertNearTime("2026-03-03T11:33:40Z", e.maximum, 3)
        assertNearTime("2026-03-03T11:03:54Z", e.totalStart, 4)
        assertNearTime("2026-03-03T12:02:53Z", e.totalEnd, 4)
        assertNearTime("2026-03-03T09:49:37Z", e.partialStart, 4)
        assertTrue(LunarSpecial.BLOOD_MOON in full("2026-03-03T11:37:00Z").specials)
        // Paris, 11 h 30 UTC : la lune est couchée.
        assertEquals(false, full("2026-03-03T11:37:00Z").visibleFromPlace)
    }

    @Test
    fun `partial lunar eclipse of August 28 2026`() {
        val e = full("2026-08-28T04:18:00Z").eclipse
        assertNotNull(e)
        assertEquals(EclipseKind.PARTIAL, e!!.kind)
        assertNearTime("2026-08-28T04:12:52Z", e.maximum, 3)
        assertEquals(0.93, e.magnitude, 0.02)
        assertNearTime("2026-08-28T02:33:30Z", e.partialStart, 4)
        assertNearTime("2026-08-28T05:52:00Z", e.partialEnd, 4)
    }

    @Test
    fun `ordinary full moon has no eclipse`() {
        val may1 = full("2026-05-01T17:23:00Z")
        assertEquals(null, may1.eclipse)
        assertFalse(LunarSpecial.BLOOD_MOON in may1.specials)
    }

    @Test
    fun `supermoons of 2026 are January, November and December`() {
        val months = year2026.filter { LunarSpecial.SUPERMOON in it.specials }.map { it.time.atZone(utc).monthValue }
        assertEquals(listOf(1, 11, 12), months)
    }
}
