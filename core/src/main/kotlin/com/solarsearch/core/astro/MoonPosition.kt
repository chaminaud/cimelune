package com.solarsearch.core.astro

import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

/**
 * Position de la lune vue depuis un point de la Terre (coordonnées topocentriques).
 *
 * @property azimuth azimut en degrés, 0 = nord, sens horaire.
 * @property elevation hauteur géométrique topocentrique du centre, en degrés (parallaxe incluse).
 * @property apparentElevation hauteur corrigée de la réfraction.
 * @property distanceKm distance Terre–Lune (centre à centre), en km.
 * @property semiDiameter demi-diamètre apparent, en degrés.
 * @property illumination fraction éclairée du disque, de 0 (nouvelle lune) à 1 (pleine lune).
 * @property age élongation écliptique lune − soleil, de 0 à 360° : 0 = nouvelle lune, 180 = pleine lune.
 */
data class MoonPosition(
    val azimuth: Double,
    val elevation: Double,
    val apparentElevation: Double,
    val distanceKm: Double,
    val semiDiameter: Double,
    val illumination: Double,
    val age: Double,
) {
    /** Croissante (entre nouvelle et pleine lune). */
    val waxing: Boolean get() = age < 180.0

    /** Coordonnées horizontales, sous la forme commune aux tracés. */
    val horizontal: SunPosition get() = SunPosition(azimuth, elevation, apparentElevation)

    val phase: MoonPhase
        get() = MoonPhase.entries[((normalizeDegrees(age + 22.5)) / 45.0).toInt() % 8]
}

enum class MoonPhase(val label: String, val symbol: String) {
    NEW("Nouvelle lune", "🌑"),
    WAXING_CRESCENT("Premier croissant", "🌒"),
    FIRST_QUARTER("Premier quartier", "🌓"),
    WAXING_GIBBOUS("Gibbeuse croissante", "🌔"),
    FULL("Pleine lune", "🌕"),
    WANING_GIBBOUS("Gibbeuse décroissante", "🌖"),
    LAST_QUARTER("Dernier quartier", "🌗"),
    WANING_CRESCENT("Dernier croissant", "🌘"),
}

/**
 * Position de la lune d'après Meeus, "Astronomical Algorithms", chapitre 47
 * (série tronquée aux termes principaux : environ 0,01° en longitude, 0,005° en latitude).
 */
object LunarPosition {

    private const val EARTH_RADIUS_KM = 6378.14

    /** Écart TT − UT approximatif (secondes), suffisant à la précision visée. */
    private const val DELTA_T_SECONDS = 69.0

    /** Coordonnées écliptiques géocentriques apparentes : longitude, latitude (degrés), distance (km). */
    data class Ecliptic(val longitude: Double, val latitude: Double, val distanceKm: Double)

    fun ecliptic(epochMillis: Long): Ecliptic {
        val jde = epochMillis / 86_400_000.0 + 2_440_587.5 + DELTA_T_SECONDS / 86_400.0
        return ecliptic((jde - 2_451_545.0) / 36_525.0)
    }

    fun ecliptic(t: Double): Ecliptic {
        val lp = normalizeDegrees(218.3164477 + 481_267.88123421 * t - 0.0015786 * t * t)
        val d = normalizeDegrees(297.8501921 + 445_267.1114034 * t - 0.0018819 * t * t)
        val m = normalizeDegrees(357.5291092 + 35_999.0502909 * t - 0.0001536 * t * t)
        val mp = normalizeDegrees(134.9633964 + 477_198.8675055 * t + 0.0087414 * t * t)
        val f = normalizeDegrees(93.2720950 + 483_202.0175233 * t - 0.0036539 * t * t)
        val e = 1 - 0.002516 * t - 0.0000074 * t * t
        val a1 = 119.75 + 131.849 * t
        val a2 = 53.09 + 479_264.290 * t
        val a3 = 313.45 + 481_266.484 * t

        fun eFactor(mCoef: Int) = when (kotlin.math.abs(mCoef)) {
            1 -> e
            2 -> e * e
            else -> 1.0
        }

        var sl = 0.0
        var sr = 0.0
        for (row in LR) {
            val arg = (row[0] * d + row[1] * m + row[2] * mp + row[3] * f).toRad()
            val k = eFactor(row[1])
            sl += row[4] * k * sin(arg)
            sr += row[5] * k * cos(arg)
        }
        var sb = 0.0
        for (row in B) {
            val arg = (row[0] * d + row[1] * m + row[2] * mp + row[3] * f).toRad()
            sb += row[4] * eFactor(row[1]) * sin(arg)
        }
        sl += 3958 * sin(a1.toRad()) + 1962 * sin((lp - f).toRad()) + 318 * sin(a2.toRad())
        sb += -2235 * sin(lp.toRad()) + 382 * sin(a3.toRad()) + 175 * sin((a1 - f).toRad()) +
            175 * sin((a1 + f).toRad()) + 127 * sin((lp - mp).toRad()) - 115 * sin((lp + mp).toRad())

        // Nutation en longitude (termes principaux).
        val omega = (125.04452 - 1934.136261 * t).toRad()
        val lSun = (280.4665 + 36_000.7698 * t).toRad()
        val nutation = (-17.20 * sin(omega) - 1.32 * sin(2 * lSun) - 0.23 * sin(2 * lp.toRad()) + 0.21 * sin(2 * omega)) / 3600.0

        return Ecliptic(
            longitude = normalizeDegrees(lp + sl / 1e6 + nutation),
            latitude = sb / 1e6,
            distanceKm = 385_000.56 + sr / 1000.0,
        )
    }

    fun compute(epochMillis: Long, latitude: Double, longitude: Double): MoonPosition {
        val jdUt = epochMillis / 86_400_000.0 + 2_440_587.5
        val t = (jdUt + DELTA_T_SECONDS / 86_400.0 - 2_451_545.0) / 36_525.0
        val ecl = ecliptic(t)

        // Écliptique → équateur.
        val omega = (125.04 - 1934.136 * t).toRad()
        val eps = (23.0 + (26.0 + (21.448 - t * (46.815 + t * (0.00059 - t * 0.001813))) / 60.0) / 60.0 +
            0.00256 * cos(omega)).toRad()
        val lam = ecl.longitude.toRad()
        val bet = ecl.latitude.toRad()
        val ra = atan2(sin(lam) * cos(eps) - tan(bet) * sin(eps), cos(lam))
        val dec = asin(sin(bet) * cos(eps) + cos(bet) * sin(eps) * sin(lam))

        // Temps sidéral local et angle horaire.
        val tu = (jdUt - 2_451_545.0) / 36_525.0
        val gmst = normalizeDegrees(280.46061837 + 360.98564736629 * (jdUt - 2_451_545.0) + 0.000387933 * tu * tu)
        val h = (gmst + longitude).toRad() - ra

        val lat = latitude.toRad()
        val sinAlt = sin(lat) * sin(dec) + cos(lat) * cos(dec) * cos(h)
        val geoAlt = asin(sinAlt.coerceIn(-1.0, 1.0))
        val azimuth = normalizeDegrees(
            atan2(sin(h), cos(h) * sin(lat) - tan(dec) * cos(lat)).toDeg() + 180.0
        )

        // Parallaxe : la lune est vue plus bas depuis la surface que depuis le centre de la Terre.
        val parallax = asin(EARTH_RADIUS_KM / ecl.distanceKm)
        val topoAlt = (geoAlt - asin(sin(parallax) * cos(geoAlt))).toDeg()

        // Phase : angle soleil–lune vu de la Terre.
        val (sunLon, sunDist) = SolarPosition.eclipticLongitude(t)
        val elong = acosClamped(cos(bet) * cos(lam - sunLon.toRad()))
        val phaseAngle = atan2(sunDist * sin(elong), ecl.distanceKm - sunDist * cos(elong))
        val illumination = (1 + cos(phaseAngle)) / 2

        return MoonPosition(
            azimuth = azimuth,
            elevation = topoAlt,
            apparentElevation = topoAlt + SolarPosition.refraction(topoAlt),
            distanceKm = ecl.distanceKm,
            semiDiameter = (0.272_481 * sin(parallax)).let { asin(it).toDeg() },
            illumination = illumination,
            age = normalizeDegrees(ecl.longitude - sunLon),
        )
    }

    private fun acosClamped(x: Double) = kotlin.math.acos(x.coerceIn(-1.0, 1.0))

    private fun Double.toRad() = this * PI / 180.0
    private fun Double.toDeg() = this * 180.0 / PI

    /** Table 47.A : D, M, M', F, Σl (1e-6°), Σr (m). */
    private val LR = arrayOf(
        intArrayOf(0, 0, 1, 0, 6_288_774, -20_905_355),
        intArrayOf(2, 0, -1, 0, 1_274_027, -3_699_111),
        intArrayOf(2, 0, 0, 0, 658_314, -2_955_968),
        intArrayOf(0, 0, 2, 0, 213_618, -569_925),
        intArrayOf(0, 1, 0, 0, -185_116, 48_888),
        intArrayOf(0, 0, 0, 2, -114_332, -3_149),
        intArrayOf(2, 0, -2, 0, 58_793, 246_158),
        intArrayOf(2, -1, -1, 0, 57_066, -152_138),
        intArrayOf(2, 0, 1, 0, 53_322, -170_733),
        intArrayOf(2, -1, 0, 0, 45_758, -204_586),
        intArrayOf(0, 1, -1, 0, -40_923, -129_620),
        intArrayOf(1, 0, 0, 0, -34_720, 108_743),
        intArrayOf(0, 1, 1, 0, -30_383, 104_755),
        intArrayOf(2, 0, 0, -2, 15_327, 10_321),
        intArrayOf(0, 0, 1, 2, -12_528, 0),
        intArrayOf(0, 0, 1, -2, 10_980, 79_661),
        intArrayOf(4, 0, -1, 0, 10_675, -34_782),
        intArrayOf(0, 0, 3, 0, 10_034, -23_210),
        intArrayOf(4, 0, -2, 0, 8_548, -21_636),
        intArrayOf(2, 1, -1, 0, -7_888, 24_208),
        intArrayOf(2, 1, 0, 0, -6_766, 30_824),
        intArrayOf(1, 0, -1, 0, -5_163, -8_379),
        intArrayOf(1, 1, 0, 0, 4_987, -16_675),
        intArrayOf(2, -1, 1, 0, 4_036, -12_831),
        intArrayOf(2, 0, 2, 0, 3_994, -10_445),
        intArrayOf(4, 0, 0, 0, 3_861, -11_650),
        intArrayOf(2, 0, -3, 0, 3_665, 14_403),
        intArrayOf(0, 1, -2, 0, -2_689, -7_003),
        intArrayOf(2, 0, -1, 2, -2_602, 0),
        intArrayOf(2, -1, -2, 0, 2_390, 10_056),
        intArrayOf(1, 0, 1, 0, -2_348, 6_322),
        intArrayOf(2, -2, 0, 0, 2_236, -9_884),
        intArrayOf(0, 1, 2, 0, -2_120, 5_751),
        intArrayOf(0, 2, 0, 0, -2_069, 0),
    )

    /** Table 47.B : D, M, M', F, Σb (1e-6°). */
    private val B = arrayOf(
        intArrayOf(0, 0, 0, 1, 5_128_122),
        intArrayOf(0, 0, 1, 1, 280_602),
        intArrayOf(0, 0, 1, -1, 277_693),
        intArrayOf(2, 0, 0, -1, 173_237),
        intArrayOf(2, 0, -1, 1, 55_413),
        intArrayOf(2, 0, -1, -1, 46_271),
        intArrayOf(2, 0, 0, 1, 32_573),
        intArrayOf(0, 0, 2, 1, 17_198),
        intArrayOf(2, 0, 1, -1, 9_266),
        intArrayOf(0, 0, 2, -1, 8_822),
        intArrayOf(2, -1, 0, -1, 8_216),
        intArrayOf(2, 0, -2, -1, 4_324),
        intArrayOf(2, 0, 1, 1, 4_200),
        intArrayOf(2, 1, 0, -1, -3_359),
        intArrayOf(2, -1, -1, 1, 2_463),
        intArrayOf(2, -1, 0, 1, 2_211),
        intArrayOf(2, -1, -1, -1, 2_065),
        intArrayOf(0, 1, -1, -1, -1_870),
        intArrayOf(4, 0, -1, -1, 1_828),
        intArrayOf(0, 1, 0, 1, -1_794),
        intArrayOf(0, 0, 0, 3, -1_749),
        intArrayOf(0, 1, -1, 1, -1_565),
        intArrayOf(1, 0, 0, 1, -1_491),
        intArrayOf(0, 1, 1, 1, -1_475),
        intArrayOf(0, 1, 1, -1, -1_410),
        intArrayOf(0, 1, 0, -1, -1_344),
        intArrayOf(1, 0, 0, -1, -1_335),
        intArrayOf(0, 0, 3, 1, 1_107),
        intArrayOf(4, 0, 0, -1, 1_021),
        intArrayOf(4, 0, -1, 1, 833),
    )
}
