package com.solarsearch.core.astro

import com.solarsearch.core.terrain.HorizonProfile
import java.time.Instant
import java.time.ZoneId
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.cos

enum class LunarPhaseKind(val label: String, val phase: MoonPhase, val elongation: Double) {
    NEW_MOON("Nouvelle lune", MoonPhase.NEW, 0.0),
    FIRST_QUARTER("Premier quartier", MoonPhase.FIRST_QUARTER, 90.0),
    FULL_MOON("Pleine lune", MoonPhase.FULL, 180.0),
    LAST_QUARTER("Dernier quartier", MoonPhase.LAST_QUARTER, 270.0),
}

enum class LunarSpecial(val label: String) {
    BLOOD_MOON("Lune de sang"),
    PARTIAL_ECLIPSE("Éclipse partielle"),
    PENUMBRAL_ECLIPSE("Éclipse par la pénombre"),
    SUPERMOON("Super lune"),
    BLUE_MOON("Lune bleue"),
    MICROMOON("Micro lune"),
}

enum class EclipseKind { TOTAL, PARTIAL, PENUMBRAL }

/**
 * Éclipse de Lune.
 *
 * @property magnitude grandeur dans l'ombre : ≥ 1 totale, entre 0 et 1 partielle, < 0 par la pénombre seulement.
 * @property partialStart début et fin de la phase dans l'ombre (absents pour une éclipse par la pénombre).
 * @property totalStart début et fin de la totalité (éclipse totale seulement).
 */
data class LunarEclipse(
    val kind: EclipseKind,
    val maximum: Instant,
    val magnitude: Double,
    val partialStart: Instant?,
    val partialEnd: Instant?,
    val totalStart: Instant?,
    val totalEnd: Instant?,
) {
    /** Intervalle le plus marquant : la totalité, sinon la phase partielle, sinon le maximum. */
    val highlightStart: Instant get() = totalStart ?: partialStart ?: maximum
    val highlightEnd: Instant get() = totalEnd ?: partialEnd ?: maximum
}

data class LunarEvent(
    val kind: LunarPhaseKind,
    val time: Instant,
    val distanceKm: Double,
    val specials: Set<LunarSpecial> = emptySet(),
    val eclipse: LunarEclipse? = null,
    /** Pour une éclipse : la lune est-elle au-dessus du relief pendant la phase marquante ? */
    val visibleFromPlace: Boolean? = null,
) {
    val isSpecial: Boolean get() = specials.isNotEmpty()

    /** Identifiant stable (pour les notifications). */
    val id: String get() = "${kind.name}-${time.epochSecond / 3600}"
}

/** Phases principales et lunes remarquables : super lune, micro lune, lune bleue, éclipses. */
object LunarCalendar {

    /** Pleine lune plus proche que cette distance : super lune (au sens courant du terme). */
    const val SUPERMOON_KM = 362_500.0

    /** Pleine lune plus lointaine que cette distance : micro lune. */
    const val MICROMOON_KM = 405_000.0

    private const val SAMPLE_MS = 6 * 3_600_000L
    private const val MOON_RADIUS_KM = 1_737.4
    private const val EARTH_RADIUS_KM = 6_378.14

    fun events(
        from: Instant,
        to: Instant,
        latitude: Double,
        longitude: Double,
        zone: ZoneId,
        horizon: HorizonProfile? = null,
    ): List<LunarEvent> {
        val raw = mutableListOf<LunarEvent>()
        var t = from.toEpochMilli()
        val end = to.toEpochMilli()
        var prev = elongation(t)
        while (t < end) {
            val next = minOf(t + SAMPLE_MS, end)
            val cur = elongation(next)
            for (kind in LunarPhaseKind.entries) {
                val a = wrap180(prev - kind.elongation)
                val b = wrap180(cur - kind.elongation)
                // L'élongation croît d'environ 3° en 6 h : on ignore le saut de ±180°.
                if (a < 0 && b >= 0 && b - a < 90) {
                    val ms = refine(t, next) { wrap180(elongation(it) - kind.elongation) }
                    raw += LunarEvent(kind, Instant.ofEpochMilli(ms), LunarPosition.ecliptic(ms).distanceKm)
                }
            }
            prev = cur
            t = next
        }
        raw.sortBy { it.time }

        val fullByMonth = raw.filter { it.kind == LunarPhaseKind.FULL_MOON }
            .groupBy { java.time.YearMonth.from(it.time.atZone(zone)) }

        return raw.map { e ->
            if (e.kind != LunarPhaseKind.FULL_MOON) return@map e
            val specials = mutableSetOf<LunarSpecial>()
            if (e.distanceKm < SUPERMOON_KM) specials += LunarSpecial.SUPERMOON
            if (e.distanceKm > MICROMOON_KM) specials += LunarSpecial.MICROMOON
            val sameMonth = fullByMonth[java.time.YearMonth.from(e.time.atZone(zone))].orEmpty()
            if (sameMonth.size >= 2 && sameMonth.indexOf(e) >= 1) specials += LunarSpecial.BLUE_MOON
            val eclipse = eclipseNear(e.time.toEpochMilli())
            var visible: Boolean? = null
            if (eclipse != null) {
                specials += when (eclipse.kind) {
                    EclipseKind.TOTAL -> LunarSpecial.BLOOD_MOON
                    EclipseKind.PARTIAL -> LunarSpecial.PARTIAL_ECLIPSE
                    EclipseKind.PENUMBRAL -> LunarSpecial.PENUMBRAL_ECLIPSE
                }
                visible = moonUpDuring(eclipse.highlightStart, eclipse.highlightEnd, latitude, longitude, horizon)
            }
            e.copy(specials = specials, eclipse = eclipse, visibleFromPlace = visible)
        }
    }

    /** Élongation écliptique lune − soleil, en degrés [0, 360). */
    fun elongation(epochMillis: Long): Double {
        val moon = LunarPosition.ecliptic(epochMillis)
        val (sunLon, _) = SolarPosition.eclipticLongitude(centuries(epochMillis))
        return normalizeDegrees(moon.longitude - sunLon)
    }

    /**
     * Recherche une éclipse autour d'une pleine lune : séparation minimale entre la lune et le centre
     * de l'ombre de la Terre, comparée aux rayons de l'ombre et de la pénombre (règle de Danjon, +2 %).
     */
    fun eclipseNear(fullMoonMs: Long): LunarEclipse? {
        val window = 4 * 3_600_000L
        val maxMs = ternaryMin(fullMoonMs - window, fullMoonMs + window) { geometry(it).separation }
        val g = geometry(maxMs)
        val penumbralMag = (g.penumbra + g.moonRadius - g.separation) / (2 * g.moonRadius)
        if (penumbralMag <= 0) return null
        val umbralMag = (g.umbra + g.moonRadius - g.separation) / (2 * g.moonRadius)

        fun contact(limit: (Geometry) -> Double): Pair<Instant, Instant>? {
            // Phase active quand separation < limit.
            fun inside(ms: Long) = geometry(ms).let { it.separation - limit(it) }
            if (inside(maxMs) >= 0) return null
            val start = refine(maxMs - window, maxMs) { -inside(it) }
            val end = refine(maxMs, maxMs + window) { inside(it) }
            return Instant.ofEpochMilli(start) to Instant.ofEpochMilli(end)
        }
        val partial = contact { it.umbra + it.moonRadius }
        val total = contact { it.umbra - it.moonRadius }
        return LunarEclipse(
            kind = when {
                umbralMag >= 1 -> EclipseKind.TOTAL
                umbralMag > 0 -> EclipseKind.PARTIAL
                else -> EclipseKind.PENUMBRAL
            },
            maximum = Instant.ofEpochMilli(maxMs),
            magnitude = umbralMag,
            partialStart = partial?.first,
            partialEnd = partial?.second,
            totalStart = total?.first,
            totalEnd = total?.second,
        )
    }

    private class Geometry(val separation: Double, val umbra: Double, val penumbra: Double, val moonRadius: Double)

    private fun geometry(ms: Long): Geometry {
        val moon = LunarPosition.ecliptic(ms)
        val (sunLon, sunKm) = SolarPosition.eclipticLongitude(centuries(ms))
        val beta = moon.latitude.toRad()
        val dLon = (moon.longitude - sunLon - 180.0).toRad()
        val separation = acos((cos(beta) * cos(dLon)).coerceIn(-1.0, 1.0)).toDeg()
        val sunAu = sunKm / 149_597_870.7
        val moonParallax = asin(EARTH_RADIUS_KM / moon.distanceKm).toDeg()
        val sunParallax = 8.794 / 3600.0 / sunAu
        val sunRadius = 959.63 / 3600.0 / sunAu
        return Geometry(
            separation = separation,
            umbra = 1.02 * (moonParallax + sunParallax - sunRadius),
            penumbra = 1.02 * (moonParallax + sunParallax + sunRadius),
            moonRadius = asin(MOON_RADIUS_KM / moon.distanceKm).toDeg(),
        )
    }

    private fun moonUpDuring(
        start: Instant,
        end: Instant,
        latitude: Double,
        longitude: Double,
        horizon: HorizonProfile?,
    ): Boolean {
        var t = start.toEpochMilli()
        val stop = end.toEpochMilli()
        while (true) {
            val p = LunarPosition.compute(t, latitude, longitude)
            if (p.apparentElevation + p.semiDiameter > (horizon?.at(p.azimuth) ?: 0.0)) return true
            if (t >= stop) return false
            t = minOf(t + 5 * 60_000L, stop)
        }
    }

    /** Passage par zéro (de négatif à positif) de [f] entre [lo] et [hi], à la seconde près. */
    private fun refine(lo0: Long, hi0: Long, f: (Long) -> Double): Long {
        var lo = lo0
        var hi = hi0
        while (hi - lo > 1000) {
            val mid = (lo + hi) / 2
            if (f(mid) < 0) lo = mid else hi = mid
        }
        return (lo + hi) / 2
    }

    private fun ternaryMin(from: Long, to: Long, f: (Long) -> Double): Long {
        var lo = from
        var hi = to
        while (hi - lo > 1000) {
            val m1 = lo + (hi - lo) / 3
            val m2 = hi - (hi - lo) / 3
            if (f(m1) > f(m2)) lo = m1 else hi = m2
        }
        return (lo + hi) / 2
    }

    private fun centuries(ms: Long) = (ms / 86_400_000.0 + 2_440_587.5 + 69.0 / 86_400 - 2_451_545.0) / 36_525.0

    private fun wrap180(v: Double) = normalizeDegrees(v + 180.0) - 180.0
    private fun Double.toRad() = this * PI / 180.0
    private fun Double.toDeg() = this * 180.0 / PI
}
