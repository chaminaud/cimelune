package com.solarsearch.core.astro

import com.solarsearch.core.terrain.EARTH_RADIUS
import com.solarsearch.core.terrain.HorizonCalculator
import java.time.Instant
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

enum class Body(val label: String, val symbol: String) {
    SUN("Soleil", "☀"),
    MOON("Lune", "☾"),
}

/**
 * Point visé depuis l'observateur : direction ([azimuth], degrés depuis le nord) et hauteur angulaire
 * ([elevation], degrés, courbure terrestre et réfraction terrestre comprises, comme le profil d'horizon).
 */
data class AlignTarget(
    val name: String,
    val azimuth: Double,
    val elevation: Double,
    val distanceM: Double? = null,
    val lat: Double? = null,
    val lon: Double? = null,
) {
    companion object {
        /**
         * Cible définie par un sommet : position et altitude [summitM], vues d'un observateur dont les yeux
         * sont à [observerM] d'altitude.
         */
        fun summit(name: String, obsLat: Double, obsLon: Double, observerM: Double, lat: Double, lon: Double, summitM: Double): AlignTarget {
            val p1 = obsLat * PI / 180
            val p2 = lat * PI / 180
            val dl = (lon - obsLon) * PI / 180
            val a = sin((p2 - p1) / 2).let { it * it } + cos(p1) * cos(p2) * sin(dl / 2).let { it * it }
            val d = 2 * EARTH_RADIUS * asin(sqrt(a.coerceIn(0.0, 1.0)))
            val az = normalizeDegrees(atan2(sin(dl) * cos(p2), cos(p1) * sin(p2) - sin(p1) * cos(p2) * cos(dl)) * 180 / PI)
            val drop = d * d * (1 - HorizonCalculator.REFRACTION_K) / (2 * EARTH_RADIUS)
            val el = atan2(summitM - observerM - drop, d.coerceAtLeast(1.0)) * 180 / PI
            return AlignTarget(name, az, el, d, lat, lon)
        }
    }
}

/**
 * Passage du soleil ou de la lune dans la direction de la cible.
 * @property offset hauteur du centre de l'astre moins celle de la cible (degrés) : 0 = centré sur la cible.
 * @property radius rayon apparent de l'astre (degrés).
 * @property rising l'astre monte (matin, lever) ou descend (soir, coucher).
 */
data class Alignment(
    val body: Body,
    val time: Instant,
    val azimuth: Double,
    val elevation: Double,
    val offset: Double,
    val radius: Double,
    val rising: Boolean,
    val illumination: Double? = null,
) {
    /** Le disque touche la cible (le sommet est derrière le disque). */
    val touches: Boolean get() = abs(offset) <= radius
}

object AlignmentFinder {

    private const val SUN_RADIUS = 0.267
    private const val STEP_MS = 10 * 60_000L

    /**
     * Instants entre [from] et [to] où l'astre passe à l'azimut de la cible avec un centre à moins de
     * [tolerance] degrés de sa hauteur. Un passage par jour et par astre au plus (l'azimut évolue de façon monotone).
     */
    fun find(
        target: AlignTarget,
        lat: Double,
        lon: Double,
        from: Instant,
        to: Instant,
        bodies: Set<Body> = Body.entries.toSet(),
        tolerance: Double = 1.5,
        isCancelled: () -> Boolean = { false },
    ): List<Alignment> = bodies.flatMap { body ->
        val out = mutableListOf<Alignment>()
        var t0 = from.toEpochMilli()
        var d0 = diff(body, t0, lat, lon, target.azimuth)
        val end = to.toEpochMilli()
        var n = 0
        while (t0 < end) {
            if (++n % 500 == 0 && isCancelled()) break
            val t1 = t0 + STEP_MS
            val d1 = diff(body, t1, lat, lon, target.azimuth)
            // Passage par l'azimut visé (on ignore le saut ±180° de l'autre côté du ciel).
            if (d0 <= 0 && d1 > 0 && abs(d0) < 90 && abs(d1) < 90) {
                val t = bisect(body, t0, t1, lat, lon, target.azimuth)
                alignmentAt(body, t, lat, lon, target)?.takeIf { abs(it.offset) <= tolerance && it.elevation > -2 }?.let(out::add)
            }
            t0 = t1
            d0 = d1
        }
        out
    }.sortedBy { it.time }

    private fun azimuthOf(body: Body, t: Long, lat: Double, lon: Double): Double = when (body) {
        Body.SUN -> SolarPosition.compute(t, lat, lon).azimuth
        Body.MOON -> LunarPosition.compute(t, lat, lon).azimuth
    }

    /** Azimut de l'astre moins celui de la cible, ramené entre −180 et 180. */
    private fun diff(body: Body, t: Long, lat: Double, lon: Double, az: Double): Double =
        normalizeDegrees(azimuthOf(body, t, lat, lon) - az + 180) - 180

    private fun bisect(body: Body, a0: Long, b0: Long, lat: Double, lon: Double, az: Double): Long {
        var a = a0
        var b = b0
        while (b - a > 1_000) {
            val m = (a + b) / 2
            if (diff(body, m, lat, lon, az) <= 0) a = m else b = m
        }
        return (a + b) / 2
    }

    private fun alignmentAt(body: Body, t: Long, lat: Double, lon: Double, target: AlignTarget): Alignment? = when (body) {
        Body.SUN -> {
            val p = SolarPosition.compute(t, lat, lon)
            val later = SolarPosition.compute(t + 60_000, lat, lon)
            Alignment(body, Instant.ofEpochMilli(t), p.azimuth, p.apparentElevation, p.apparentElevation - target.elevation,
                SUN_RADIUS, later.apparentElevation > p.apparentElevation)
        }
        Body.MOON -> {
            val p = LunarPosition.compute(t, lat, lon)
            val later = LunarPosition.compute(t + 60_000, lat, lon)
            Alignment(body, Instant.ofEpochMilli(t), p.azimuth, p.apparentElevation, p.apparentElevation - target.elevation,
                p.semiDiameter, later.apparentElevation > p.apparentElevation, p.illumination)
        }
    }
}
