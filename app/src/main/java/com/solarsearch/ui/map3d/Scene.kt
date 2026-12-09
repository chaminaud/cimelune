package com.solarsearch.ui.map3d

import android.opengl.Matrix
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import com.solarsearch.core.astro.PathPoint
import com.solarsearch.core.terrain.TerrainMesh
import com.solarsearch.data.MapImage
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.IntBuffer
import kotlin.math.cos
import kotlin.math.sin

/**
 * Repère de la scène, en kilomètres : x vers l'est, y vers le haut, z vers le sud (le nord est en −z).
 * Le lieu est à l'origine, au niveau du sol.
 */
object SceneSpace {
    fun ground(xEastM: Double, yNorthM: Double, heightM: Double, baseM: Double, exaggeration: Float) = floatArrayOf(
        (xEastM / 1000).toFloat(),
        ((heightM - baseM) * exaggeration / 1000).toFloat(),
        (-yNorthM / 1000).toFloat(),
    )

    /** Direction unitaire (azimut, hauteur) dans le repère de la scène. */
    fun direction(azimuth: Double, elevation: Double): FloatArray {
        val a = Math.toRadians(azimuth)
        val e = Math.toRadians(elevation)
        return floatArrayOf((cos(e) * sin(a)).toFloat(), sin(e).toFloat(), (-cos(e) * cos(a)).toFloat())
    }
}

/** Caméra en orbite autour du lieu. Les champs sont des états Compose : l'interface se redessine quand ils changent. */
class OrbitCamera {
    /** Direction regardée (degrés, 0 = nord). */
    var azimuth by mutableFloatStateOf(0f)

    /** Inclinaison au-dessus de l'horizontale (degrés). */
    var pitch by mutableFloatStateOf(30f)

    /** Distance au lieu (km). */
    var distance by mutableFloatStateOf(7f)

    /** Hauteur du sol (km, repère de la scène) sous un point (x, z) ; null tant que le relief n'est pas chargé. */
    @Volatile var groundAt: ((Float, Float) -> Float)? = null

    fun viewProjection(width: Int, height: Int): FloatArray {
        val f = SceneSpace.direction(azimuth.toDouble(), -pitch.toDouble())
        val d = distance
        val ex = -f[0] * d
        val ez = -f[2] * d
        var ey = -f[1] * d
        // En montagne, une caméra rasante passerait sous le relief : on la garde 100 m au-dessus du sol.
        groundAt?.let { ground -> ey = maxOf(ey, ground(ex, ez) + 0.1f) }
        val view = FloatArray(16)
        Matrix.setLookAtM(view, 0, ex, ey, ez, 0f, 0f, 0f, 0f, 1f, 0f)
        val proj = FloatArray(16)
        Matrix.perspectiveM(proj, 0, 45f, width.toFloat() / height.coerceAtLeast(1), d / 50f, d * 4f + 30f)
        val out = FloatArray(16)
        Matrix.multiplyMM(out, 0, proj, 0, view, 0)
        return out
    }

    /** Position à l'écran d'un point de la scène, ou null s'il est derrière la caméra. */
    fun project(p: FloatArray, mvp: FloatArray, width: Float, height: Float): Offset? {
        val v = FloatArray(4)
        Matrix.multiplyMV(v, 0, mvp, 0, floatArrayOf(p[0], p[1], p[2], 1f), 0)
        if (v[3] <= 0.01f) return null
        return Offset((v[0] / v[3] + 1) / 2 * width, (1 - v[1] / v[3]) / 2 * height)
    }
}

/** Tampons du relief prêts à envoyer au GPU. */
class TerrainGeometry(
    val positions: FloatBuffer,
    val normals: FloatBuffer,
    val uvs: FloatBuffer,
    val indices: IntBuffer,
    val indexCount: Int,
    val vertexCount: Int,
) {
    companion object {
        fun build(mesh: TerrainMesh, image: MapImage, exaggeration: Float): TerrainGeometry {
            val n = mesh.size
            val base = mesh.centerHeight
            val pos = FloatArray(n * n * 3)
            val uv = FloatArray(n * n * 2)
            for (j in 0 until n) for (i in 0 until n) {
                val k = j * n + i
                val x = mesh.x(i)
                val y = mesh.y(j)
                val p = SceneSpace.ground(x, y, mesh.heights[k].toDouble(), base, exaggeration)
                p.copyInto(pos, k * 3)
                uv[k * 2] = image.u(mesh.lonOf(x))
                uv[k * 2 + 1] = image.v(mesh.latOf(y))
            }
            // Normales : (est, nord, haut) → (x, y, z) de la scène.
            val raw = mesh.normals(exaggeration)
            val nor = FloatArray(raw.size)
            for (k in 0 until n * n) {
                nor[k * 3] = raw[k * 3]
                nor[k * 3 + 1] = raw[k * 3 + 2]
                nor[k * 3 + 2] = -raw[k * 3 + 1]
            }
            val idx = IntArray((n - 1) * (n - 1) * 6)
            var c = 0
            for (j in 0 until n - 1) for (i in 0 until n - 1) {
                val a = j * n + i
                val b = a + 1
                val d = a + n
                val e = d + 1
                idx[c++] = a; idx[c++] = b; idx[c++] = d
                idx[c++] = b; idx[c++] = e; idx[c++] = d
            }
            return TerrainGeometry(floats(pos), floats(nor), floats(uv), ints(idx), idx.size, n * n)
        }
    }
}

/** Points et segments superposés au relief (courses du soleil et de la lune, repères). */
class OverlayGeometry(val dots: List<Dots>, val lines: List<Lines>) {
    class Dots(val points: FloatBuffer, val count: Int, val color: FloatArray, val size: Float)
    class Lines(val points: FloatBuffer, val count: Int, val color: FloatArray)

    companion object {
        /** Rayon du dôme céleste dessiné autour du lieu (km). */
        const val DOME_KM = 3f

        fun build(
            sunPath: List<PathPoint>,
            moonPath: List<PathPoint>,
            density: Float,
        ): OverlayGeometry {
            fun domePoints(path: List<PathPoint>, stepDeg: Double): FloatArray {
                val out = ArrayList<Float>()
                for (k in 0 until path.size - 1) {
                    val a = path[k].position
                    val b = path[k + 1].position
                    if (a.apparentElevation < 0 && b.apparentElevation < 0) continue
                    // Points intermédiaires pour un tracé continu.
                    val dAz = ((b.azimuth - a.azimuth + 540) % 360) - 180
                    val span = maxOf(kotlin.math.abs(dAz), kotlin.math.abs(b.apparentElevation - a.apparentElevation))
                    val steps = maxOf(1, (span / stepDeg).toInt())
                    for (s in 0 until steps) {
                        val t = s.toDouble() / steps
                        val el = a.apparentElevation + (b.apparentElevation - a.apparentElevation) * t
                        if (el < 0) continue
                        val d = SceneSpace.direction(a.azimuth + dAz * t, el)
                        out += d[0] * DOME_KM; out += d[1] * DOME_KM; out += d[2] * DOME_KM
                    }
                }
                return out.toFloatArray()
            }
            val sun = domePoints(sunPath, 1.5)
            val moon = domePoints(moonPath, 2.5)
            val ring = FloatArray(361 * 3).also { r ->
                for (i in 0..360) SceneSpace.direction(i.toDouble(), 0.0).forEachIndexed { c, v -> r[i * 3 + c] = v * DOME_KM }
            }
            val pin = floatArrayOf(0f, 0f, 0f, 0f, 0.25f, 0f)
            return OverlayGeometry(
                dots = listOf(
                    Dots(floats(moon), moon.size / 3, floatArrayOf(0.89f, 0.93f, 0.96f, 0.9f), 6f * density),
                    Dots(floats(sun), sun.size / 3, floatArrayOf(1f, 0.70f, 0f, 1f), 7f * density),
                ),
                lines = listOf(
                    Lines(floats(ring), 361, floatArrayOf(1f, 1f, 1f, 0.55f)),
                    Lines(floats(pin), 2, floatArrayOf(0.85f, 0.26f, 0.08f, 1f)),
                ),
            )
        }
    }
}

internal fun floats(a: FloatArray): FloatBuffer =
    ByteBuffer.allocateDirect(a.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply { put(a); position(0) }

internal fun ints(a: IntArray): IntBuffer =
    ByteBuffer.allocateDirect(a.size * 4).order(ByteOrder.nativeOrder()).asIntBuffer().apply { put(a); position(0) }
