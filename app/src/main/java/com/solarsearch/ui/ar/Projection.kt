package com.solarsearch.ui.ar

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import androidx.compose.ui.geometry.Offset
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.atan
import com.solarsearch.core.astro.normalizeDegrees

/** Optique de la caméra arrière : focale et taille du capteur, en mm. */
data class CameraOptics(val focalMm: Float, val sensorWidthMm: Float, val sensorHeightMm: Float) {
    /**
     * Focale en pixels de l'aperçu (mode portrait, FILL_CENTER) :
     * le grand côté du capteur correspond à la hauteur de l'écran.
     */
    fun focalPixels(viewWidth: Float, viewHeight: Float): Float {
        val scale = max(viewWidth / sensorHeightMm, viewHeight / sensorWidthMm)
        return focalMm * scale
    }

    companion object {
        /** Valeurs typiques d'un smartphone (champ horizontal d'environ 66° sur le grand côté). */
        val DEFAULT = CameraOptics(4.25f, 5.6f, 4.2f)

        fun backCamera(context: Context): CameraOptics = runCatching {
            val manager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            manager.cameraIdList.firstNotNullOfOrNull { id ->
                val c = manager.getCameraCharacteristics(id)
                if (c.get(CameraCharacteristics.LENS_FACING) != CameraCharacteristics.LENS_FACING_BACK) return@firstNotNullOfOrNull null
                val focal = c.get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)?.firstOrNull()
                val size = c.get(CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE)
                if (focal == null || size == null) null else CameraOptics(focal, size.width, size.height)
            }
        }.getOrNull() ?: DEFAULT
    }
}

/**
 * Projette une direction (azimut vrai, hauteur) sur l'écran en mode portrait.
 *
 * @param rotation matrice appareil → monde (voir [OrientationSensor]).
 * @param declination déclinaison magnétique (°, positive vers l'est).
 */
class ScreenProjection(
    private val rotation: FloatArray,
    private val focalPx: Float,
    private val width: Float,
    private val height: Float,
    private val declination: Float,
) {
    fun project(trueAzimuth: Double, elevation: Double): Offset? {
        val az = Math.toRadians(trueAzimuth - declination)
        val el = Math.toRadians(elevation)
        // Direction dans le repère monde (est, nord magnétique, zénith).
        val wx = sin(az) * cos(el)
        val wy = cos(az) * cos(el)
        val wz = sin(el)
        // Repère appareil = transposée(R) · monde.
        val r = rotation
        val dx = r[0] * wx + r[3] * wy + r[6] * wz
        val dy = r[1] * wx + r[4] * wy + r[7] * wz
        val dz = r[2] * wx + r[5] * wy + r[8] * wz
        val depth = -dz // la caméra arrière regarde vers -Z
        if (depth < 0.05) return null
        return Offset(
            (width / 2 + focalPx * dx / depth).toFloat(),
            (height / 2 - focalPx * dy / depth).toFloat(),
        )
    }

    /** Champ de vision horizontal, en degrés. */
    fun horizontalFov(): Double = Math.toDegrees(2 * atan(width / 2.0 / focalPx))
}

/** Azimut vrai et hauteur visés par la caméra arrière (centre de l'écran). */
fun pointingOf(rotation: FloatArray, declination: Float): Pair<Double, Double> {
    val x = -rotation[2].toDouble()
    val y = -rotation[5].toDouble()
    val z = -rotation[8].toDouble()
    val az = Math.toDegrees(atan2(x, y)) + declination
    val el = Math.toDegrees(asin(z.coerceIn(-1.0, 1.0)))
    return normalizeDegrees(az) to el
}
