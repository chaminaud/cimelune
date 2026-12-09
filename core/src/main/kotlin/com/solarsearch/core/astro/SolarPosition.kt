package com.solarsearch.core.astro

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

/**
 * Position du soleil vue depuis un point de la Terre.
 *
 * @property azimuth azimut en degrés, 0 = nord, sens horaire (90 = est).
 * @property elevation hauteur géométrique du centre du disque, en degrés.
 * @property apparentElevation hauteur corrigée de la réfraction atmosphérique.
 */
data class SunPosition(
    val azimuth: Double,
    val elevation: Double,
    val apparentElevation: Double,
)

/**
 * Algorithme NOAA (d'après Meeus, "Astronomical Algorithms").
 * Précision d'environ 0,01° pour les années 1800 à 2100.
 */
object SolarPosition {

    /** Demi-diamètre apparent moyen du disque solaire, en degrés. */
    const val SUN_SEMI_DIAMETER = 0.2667

    /**
     * Longitude écliptique apparente du soleil (degrés) et distance Terre–Soleil (km),
     * pour [t] en siècles juliens depuis J2000.
     */
    fun eclipticLongitude(t: Double): Pair<Double, Double> {
        val l0 = normalizeDegrees(280.46646 + t * (36_000.76983 + t * 0.0003032))
        val m = (357.52911 + t * (35_999.05029 - 0.0001537 * t)).toRad()
        val e = 0.016708634 - t * (0.000042037 + 0.0000001267 * t)
        val center = sin(m) * (1.914602 - t * (0.004817 + 0.000014 * t)) +
            sin(2 * m) * (0.019993 - 0.000101 * t) +
            sin(3 * m) * 0.000289
        val omega = (125.04 - 1934.136 * t).toRad()
        val apparent = normalizeDegrees(l0 + center - 0.00569 - 0.00478 * sin(omega))
        val v = m + center.toRad()
        val radiusAu = 1.000001018 * (1 - e * e) / (1 + e * cos(v))
        return apparent to radiusAu * 149_597_870.7
    }

    fun compute(epochMillis: Long, latitude: Double, longitude: Double): SunPosition {
        val jd = epochMillis / 86_400_000.0 + 2_440_587.5
        val t = (jd - 2_451_545.0) / 36_525.0

        val l0 = normalizeDegrees(280.46646 + t * (36_000.76983 + t * 0.0003032))
        val m = 357.52911 + t * (35_999.05029 - 0.0001537 * t)
        val e = 0.016708634 - t * (0.000042037 + 0.0000001267 * t)
        val mRad = m.toRad()

        val center = sin(mRad) * (1.914602 - t * (0.004817 + 0.000014 * t)) +
            sin(2 * mRad) * (0.019993 - 0.000101 * t) +
            sin(3 * mRad) * 0.000289
        val trueLong = l0 + center
        val omega = (125.04 - 1934.136 * t).toRad()
        val apparentLong = trueLong - 0.00569 - 0.00478 * sin(omega)

        val meanObliquity = 23.0 + (26.0 + (21.448 - t * (46.815 + t * (0.00059 - t * 0.001813))) / 60.0) / 60.0
        val obliquity = (meanObliquity + 0.00256 * cos(omega)).toRad()

        val declination = asin(sin(obliquity) * sin(apparentLong.toRad()))

        val y = tan(obliquity / 2).let { it * it }
        val l0Rad = l0.toRad()
        val equationOfTimeMinutes = 4.0 * (
            y * sin(2 * l0Rad) -
                2 * e * sin(mRad) +
                4 * e * y * sin(mRad) * cos(2 * l0Rad) -
                0.5 * y * y * sin(4 * l0Rad) -
                1.25 * e * e * sin(2 * mRad)
            ).toDeg()

        val minutesUtc = ((epochMillis % 86_400_000L + 86_400_000L) % 86_400_000L) / 60_000.0
        val trueSolarTime = positiveModulo(minutesUtc + equationOfTimeMinutes + 4.0 * longitude, 1440.0)
        val hourAngle = (trueSolarTime / 4.0 - 180.0).toRad()

        val lat = latitude.toRad()
        val cosZenith = (sin(lat) * sin(declination) + cos(lat) * cos(declination) * cos(hourAngle))
            .coerceIn(-1.0, 1.0)
        val zenith = acos(cosZenith)
        val elevation = 90.0 - zenith.toDeg()

        val azimuth = if (abs(cos(lat)) < 1e-9) {
            // Aux pôles, l'azimut se réduit à l'angle horaire.
            normalizeDegrees(hourAngle.toDeg() + if (latitude > 0) 180.0 else 0.0)
        } else {
            normalizeDegrees(
                atan2(sin(hourAngle), cos(hourAngle) * sin(lat) - tan(declination) * cos(lat)).toDeg() + 180.0
            )
        }

        return SunPosition(azimuth, elevation, elevation + refraction(elevation))
    }

    /**
     * Réfraction atmosphérique (formule de Sæmundsson, à partir de la hauteur vraie),
     * en degrés, pour 1010 hPa et 10 °C.
     */
    fun refraction(trueElevation: Double): Double {
        if (trueElevation < -2.0) return 0.0
        val h = trueElevation.coerceAtLeast(-1.0)
        val arcMinutes = 1.02 / tan((h + 10.3 / (h + 5.11)).toRad())
        return (arcMinutes / 60.0).coerceAtLeast(0.0)
    }

    private fun Double.toRad() = this * PI / 180.0
    private fun Double.toDeg() = this * 180.0 / PI
}

fun normalizeDegrees(value: Double): Double = positiveModulo(value, 360.0)

fun positiveModulo(value: Double, modulus: Double): Double = value - modulus * floor(value / modulus)
