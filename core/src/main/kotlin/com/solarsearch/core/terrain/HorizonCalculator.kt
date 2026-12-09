package com.solarsearch.core.terrain

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/**
 * Calcule le profil d'horizon (hauteur angulaire du relief pour chaque azimut)
 * en lançant des rayons depuis l'observateur sur un modèle numérique de terrain.
 */
object HorizonCalculator {

    /** Coefficient de réfraction terrestre standard. */
    const val REFRACTION_K = 0.13

    data class Params(
        val maxDistance: Double = 40_000.0,
        val minDistance: Double = 60.0,
        val minStep: Double = 25.0,
        /** Pas relatif : à grande distance, on avance de `d * relativeStep`. */
        val relativeStep: Double = 0.006,
        val bins: Int = 720,
        val eyeHeight: Double = 1.7,
    )

    /**
     * @param groundElevation altitude du sol à l'observateur. Si null, elle est lue dans [source].
     * @param isCancelled interrogée régulièrement pour pouvoir interrompre le calcul.
     */
    fun compute(
        source: ElevationSource,
        lat: Double,
        lon: Double,
        params: Params = Params(),
        groundElevation: Double? = null,
        isCancelled: () -> Boolean = { false },
    ): HorizonProfile {
        val ground = groundElevation ?: source.elevation(lat, lon).takeUnless { it.isNaN() } ?: 0.0
        val observer = ground + params.eyeHeight

        val distances = buildList {
            var d = params.minDistance
            while (d <= params.maxDistance) {
                add(d)
                d += max(params.minStep, d * params.relativeStep)
            }
        }.toDoubleArray()
        val drops = DoubleArray(distances.size) { i ->
            val d = distances[i]
            d * d * (1 - REFRACTION_K) / (2 * EARTH_RADIUS)
        }

        val latRad = lat * PI / 180.0
        val metersToLat = 180.0 / (PI * EARTH_RADIUS)
        val metersToLon = metersToLat / cos(latRad).coerceAtLeast(1e-6)

        val angles = FloatArray(params.bins)
        for (bin in 0 until params.bins) {
            if (bin % 16 == 0 && isCancelled()) break
            val az = (bin * 360.0 / params.bins) * PI / 180.0
            val north = cos(az)
            val east = sin(az)
            var best = -90.0
            var bestTan = Double.NEGATIVE_INFINITY
            for (i in distances.indices) {
                val d = distances[i]
                val h = source.elevation(lat + north * d * metersToLat, lon + east * d * metersToLon)
                if (h.isNaN()) continue
                val t = (h - observer - drops[i]) / d
                if (t > bestTan) {
                    bestTan = t
                    best = atan2(h - observer - drops[i], d) * 180.0 / PI
                }
            }
            angles[bin] = if (best == -90.0) 0f else best.toFloat()
        }
        return HorizonProfile(angles, ground)
    }
}
