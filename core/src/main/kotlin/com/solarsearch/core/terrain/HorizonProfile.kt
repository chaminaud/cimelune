package com.solarsearch.core.terrain

import com.solarsearch.core.astro.normalizeDegrees
import kotlin.math.floor

/**
 * Hauteur angulaire du relief (en degrés) pour chaque azimut autour de l'observateur.
 * `angles[i]` correspond à l'azimut `i / binsPerDegree`.
 */
class HorizonProfile(
    val angles: FloatArray,
    val observerElevation: Double,
) {
    val binsPerDegree: Double = angles.size / 360.0

    /** Hauteur de l'horizon à l'azimut donné (interpolation linéaire). */
    fun at(azimuth: Double): Double {
        val pos = normalizeDegrees(azimuth) * binsPerDegree
        val i0 = floor(pos).toInt() % angles.size
        val i1 = (i0 + 1) % angles.size
        val frac = pos - floor(pos)
        return angles[i0] * (1 - frac) + angles[i1] * frac
    }

    companion object {
        /** Horizon plat à 0° (sans relief). */
        fun flat(bins: Int = 720, angle: Float = 0f) = HorizonProfile(FloatArray(bins) { angle }, 0.0)
    }
}
