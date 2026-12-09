package com.solarsearch.core.astro

import com.solarsearch.core.terrain.HorizonProfile
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Lever, coucher et culmination de la lune sur une journée locale. */
data class MoonDay(
    val date: LocalDate,
    val zone: ZoneId,
    /** Lever et coucher sur un horizon plat (bord supérieur). Absents certains jours. */
    val moonrise: Instant?,
    val moonset: Instant?,
    /** Lever et coucher réels, derrière le relief. */
    val terrainMoonrise: Instant?,
    val terrainMoonset: Instant?,
    val transit: Instant,
    val transitElevation: Double,
    /** Phase à midi local. */
    val noon: MoonPosition,
)

object MoonEvents {

    private const val STEP_MS = 5 * 60_000L

    fun compute(
        date: LocalDate,
        zone: ZoneId,
        latitude: Double,
        longitude: Double,
        horizon: HorizonProfile? = null,
    ): MoonDay {
        val start = date.atStartOfDay(zone).toInstant().toEpochMilli()
        val end = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val count = ((end - start) / STEP_MS).toInt() + 1
        val times = LongArray(count) { minOf(start + it * STEP_MS, end) }
        fun position(t: Long) = LunarPosition.compute(t, latitude, longitude)
        val samples = Array(count) { position(times[it]) }

        fun flat(p: MoonPosition) = p.apparentElevation + p.semiDiameter
        val profile = horizon ?: HorizonProfile.flat(angle = 0f)
        fun real(p: MoonPosition) = p.apparentElevation + p.semiDiameter - profile.at(p.azimuth)

        val flatCrossings = SunEvents.findCrossings(times, DoubleArray(count) { flat(samples[it]) }) { flat(position(it)) }
        val realCrossings = SunEvents.findCrossings(times, DoubleArray(count) { real(samples[it]) }) { real(position(it)) }

        val iMax = samples.indices.maxBy { samples[it].elevation }
        val noonMs = date.atTime(12, 0).atZone(zone).toInstant().toEpochMilli()

        return MoonDay(
            date = date,
            zone = zone,
            moonrise = flatCrossings.firstOrNull { it.rising }?.time,
            moonset = flatCrossings.firstOrNull { !it.rising }?.time,
            terrainMoonrise = realCrossings.firstOrNull { it.rising }?.time,
            terrainMoonset = realCrossings.lastOrNull { !it.rising }?.time,
            transit = Instant.ofEpochMilli(times[iMax]),
            transitElevation = samples[iMax].apparentElevation,
            noon = position(noonMs),
        )
    }

    /** Positions de la lune sur la journée locale, toutes les [stepMinutes] minutes. */
    fun path(date: LocalDate, zone: ZoneId, latitude: Double, longitude: Double, stepMinutes: Int = 10): List<PathPoint> {
        val start = date.atStartOfDay(zone).toInstant().toEpochMilli()
        val end = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val step = stepMinutes * 60_000L
        return generateSequence(start) { it + step }
            .takeWhile { it <= end }
            .map { PathPoint(Instant.ofEpochMilli(it), LunarPosition.compute(it, latitude, longitude).horizontal) }
            .toList()
    }
}
