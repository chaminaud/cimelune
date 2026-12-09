package com.solarsearch.ui.ar

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.mutableStateOf

/**
 * Orientation de l'appareil à partir du capteur de vecteur de rotation.
 *
 * [rotation] est la matrice 3x3 (ligne par ligne) qui passe du repère de l'appareil
 * (X à droite, Y vers le haut de l'écran, Z hors de l'écran) au repère monde
 * (X à l'est, Y au nord magnétique, Z vers le zénith).
 */
class OrientationSensor(context: Context) : SensorEventListener {
    private val manager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val sensor: Sensor? = manager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)

    val available: Boolean get() = sensor != null
    val rotation = mutableStateOf<FloatArray?>(null)

    /** Précision estimée du cap, en degrés (NaN si inconnue). */
    val headingAccuracy = mutableStateOf(Float.NaN)

    private val raw = FloatArray(9)
    private var smoothed: FloatArray? = null

    fun start() {
        sensor?.let { manager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
    }

    fun stop() = manager.unregisterListener(this)

    override fun onSensorChanged(event: SensorEvent) {
        SensorManager.getRotationMatrixFromVector(raw, event.values)
        val s = smoothed
        smoothed = if (s == null) raw.copyOf() else FloatArray(9) { s[it] + SMOOTHING * (raw[it] - s[it]) }
        rotation.value = smoothed
        if (event.values.size > 4 && event.values[4] >= 0f) {
            headingAccuracy.value = Math.toDegrees(event.values[4].toDouble()).toFloat()
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private companion object {
        const val SMOOTHING = 0.25f
    }
}

/**
 * Cap vrai (degrés) vers lequel l'utilisateur fait face, que le téléphone soit posé à plat
 * (haut de l'écran) ou tenu droit (dos de l'appareil). La somme des deux axes projetés
 * à l'horizontale reste définie dans toutes les positions intermédiaires.
 */
fun headingOf(rotation: FloatArray, declination: Float): Double {
    val east = rotation[1] - rotation[2]
    val north = rotation[4] - rotation[5]
    return com.solarsearch.core.astro.normalizeDegrees(Math.toDegrees(kotlin.math.atan2(east, north).toDouble()) + declination)
}
