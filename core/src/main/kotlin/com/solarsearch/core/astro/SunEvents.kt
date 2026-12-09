package com.solarsearch.core.astro

import com.solarsearch.core.terrain.HorizonProfile
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Passage du soleil au-dessus ([rising] = true) ou en dessous d'un seuil. */
data class Crossing(val time: Instant, val rising: Boolean)

data class TimeRange(val start: Instant, val end: Instant)

enum class DayKind { NORMAL, POLAR_DAY, POLAR_NIGHT }

/** Événements solaires d'une journée locale. */
data class DayEvents(
    val date: LocalDate,
    val zone: ZoneId,
    val kind: DayKind,
    /** Lever et coucher astronomiques (bord supérieur sur un horizon plat). */
    val sunrise: Instant?,
    val sunset: Instant?,
    val solarNoon: Instant,
    val noonElevation: Double,
    val noonAzimuth: Double,
    val civilDawn: Instant?,
    val civilDusk: Instant?,
    val nauticalDawn: Instant?,
    val nauticalDusk: Instant?,
    val astronomicalDawn: Instant?,
    val astronomicalDusk: Instant?,
    val goldenMorning: TimeRange?,
    val goldenEvening: TimeRange?,
    val blueMorning: TimeRange?,
    val blueEvening: TimeRange?,
    val daylight: Duration,
    /** Passages du soleil derrière / devant le relief, dans l'ordre chronologique. */
    val terrainCrossings: List<Crossing>,
    /** Premier lever réel derrière le relief. */
    val terrainSunrise: Instant?,
    /** Dernier coucher réel derrière le relief. */
    val terrainSunset: Instant?,
    /** Durée d'ensoleillement réelle (soleil au-dessus du relief). */
    val sunshine: Duration,
    /** Le soleil est-il visible au-dessus du relief à minuit (début de journée) ? */
    val visibleAtStart: Boolean,
)

object SunEvents {

    /** Hauteur géométrique du centre du soleil au lever/coucher standard. */
    const val SUNRISE_ALTITUDE = -0.833
    const val CIVIL = -6.0
    const val NAUTICAL = -12.0
    const val ASTRONOMICAL = -18.0
    const val GOLDEN_HIGH = 6.0
    const val GOLDEN_LOW = -4.0

    private const val STEP_MS = 60_000L

    fun compute(
        date: LocalDate,
        zone: ZoneId,
        latitude: Double,
        longitude: Double,
        horizon: HorizonProfile? = null,
    ): DayEvents {
        val start = date.atStartOfDay(zone).toInstant().toEpochMilli()
        val end = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()

        // Échantillonnage minute par minute, réutilisé pour tous les seuils.
        val count = ((end - start) / STEP_MS).toInt() + 1
        val times = LongArray(count) { minOf(start + it * STEP_MS, end) }
        val samples = Array(count) { SolarPosition.compute(times[it], latitude, longitude) }

        fun position(t: Long) = SolarPosition.compute(t, latitude, longitude)

        fun crossingsOf(threshold: Double): List<Crossing> =
            findCrossings(times, DoubleArray(count) { samples[it].elevation - threshold }) {
                position(it).elevation - threshold
            }

        val sunriseCrossings = crossingsOf(SUNRISE_ALTITUDE)
        val civil = crossingsOf(CIVIL)
        val nautical = crossingsOf(NAUTICAL)
        val astro = crossingsOf(ASTRONOMICAL)
        val goldenHigh = crossingsOf(GOLDEN_HIGH)
        val goldenLow = crossingsOf(GOLDEN_LOW)

        // Midi solaire : maximum de hauteur, affiné par recherche ternaire.
        val iMax = samples.indices.maxBy { samples[it].elevation }
        val noonMs = ternaryMax(
            maxOf(start, times[iMax] - STEP_MS),
            minOf(end, times[iMax] + STEP_MS),
        ) { position(it).elevation }
        val noon = position(noonMs)

        val aboveAtStart = samples[0].elevation > SUNRISE_ALTITUDE
        val kind = when {
            sunriseCrossings.isNotEmpty() -> DayKind.NORMAL
            aboveAtStart -> DayKind.POLAR_DAY
            else -> DayKind.POLAR_NIGHT
        }

        // Visibilité réelle : bord supérieur au-dessus du relief.
        val profile = horizon ?: HorizonProfile.flat(angle = 0f)
        fun visibility(p: SunPosition) =
            p.apparentElevation + SolarPosition.SUN_SEMI_DIAMETER - profile.at(p.azimuth)

        val terrain = findCrossings(times, DoubleArray(count) { visibility(samples[it]) }) {
            visibility(position(it))
        }
        val visibleAtStart = visibility(samples[0]) > 0

        return DayEvents(
            date = date,
            zone = zone,
            kind = kind,
            sunrise = sunriseCrossings.firstOrNull { it.rising }?.time,
            sunset = sunriseCrossings.lastOrNull { !it.rising }?.time,
            solarNoon = Instant.ofEpochMilli(noonMs),
            noonElevation = noon.apparentElevation,
            noonAzimuth = noon.azimuth,
            civilDawn = civil.firstOrNull { it.rising }?.time,
            civilDusk = civil.lastOrNull { !it.rising }?.time,
            nauticalDawn = nautical.firstOrNull { it.rising }?.time,
            nauticalDusk = nautical.lastOrNull { !it.rising }?.time,
            astronomicalDawn = astro.firstOrNull { it.rising }?.time,
            astronomicalDusk = astro.lastOrNull { !it.rising }?.time,
            goldenMorning = range(goldenLow.firstOrNull { it.rising }, goldenHigh.firstOrNull { it.rising }),
            goldenEvening = range(goldenHigh.lastOrNull { !it.rising }, goldenLow.lastOrNull { !it.rising }),
            blueMorning = range(civil.firstOrNull { it.rising }, goldenLow.firstOrNull { it.rising }),
            blueEvening = range(goldenLow.lastOrNull { !it.rising }, civil.lastOrNull { !it.rising }),
            daylight = durationAbove(start, end, aboveAtStart, sunriseCrossings),
            terrainCrossings = terrain,
            terrainSunrise = terrain.firstOrNull { it.rising }?.time,
            terrainSunset = terrain.lastOrNull { !it.rising }?.time,
            sunshine = durationAbove(start, end, visibleAtStart, terrain),
            visibleAtStart = visibleAtStart,
        )
    }

    /**
     * Repère les changements de signe de la fonction échantillonnée [values]
     * et les affine par dichotomie (précision d'une seconde).
     */
    fun findCrossings(times: LongArray, values: DoubleArray, f: (Long) -> Double): List<Crossing> {
        val result = mutableListOf<Crossing>()
        for (i in 0 until times.size - 1) {
            val a = values[i]
            val b = values[i + 1]
            if ((a > 0) == (b > 0)) continue
            var lo = times[i]
            var hi = times[i + 1]
            val rising = b > 0
            while (hi - lo > 1000) {
                val mid = (lo + hi) / 2
                if ((f(mid) > 0) == rising) hi = mid else lo = mid
            }
            result += Crossing(Instant.ofEpochMilli((lo + hi) / 2), rising)
        }
        return result
    }

    private fun ternaryMax(from: Long, to: Long, f: (Long) -> Double): Long {
        var lo = from
        var hi = to
        while (hi - lo > 1000) {
            val m1 = lo + (hi - lo) / 3
            val m2 = hi - (hi - lo) / 3
            if (f(m1) < f(m2)) lo = m1 else hi = m2
        }
        return (lo + hi) / 2
    }

    private fun range(from: Crossing?, to: Crossing?): TimeRange? {
        if (from == null || to == null) return null
        val (a, b) = if (from.time <= to.time) from.time to to.time else to.time to from.time
        return TimeRange(a, b)
    }

    private fun durationAbove(start: Long, end: Long, aboveAtStart: Boolean, crossings: List<Crossing>): Duration {
        var total = 0L
        var above = aboveAtStart
        var last = start
        for (c in crossings) {
            val t = c.time.toEpochMilli()
            if (above) total += t - last
            above = c.rising
            last = t
        }
        if (above) total += end - last
        return Duration.ofMillis(total)
    }
}
