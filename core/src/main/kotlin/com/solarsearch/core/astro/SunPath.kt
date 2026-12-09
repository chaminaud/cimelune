package com.solarsearch.core.astro

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class PathPoint(val time: Instant, val position: SunPosition)

object SunPath {
    /** Positions du soleil sur toute la journée locale, toutes les [stepMinutes] minutes. */
    fun forDay(
        date: LocalDate,
        zone: ZoneId,
        latitude: Double,
        longitude: Double,
        stepMinutes: Int = 5,
    ): List<PathPoint> {
        val start = date.atStartOfDay(zone).toInstant().toEpochMilli()
        val end = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val step = stepMinutes * 60_000L
        return generateSequence(start) { it + step }
            .takeWhile { it <= end }
            .map { PathPoint(Instant.ofEpochMilli(it), SolarPosition.compute(it, latitude, longitude)) }
            .toList()
    }
}
