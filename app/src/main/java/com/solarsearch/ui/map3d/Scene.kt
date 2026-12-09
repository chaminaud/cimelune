package com.solarsearch.ui.map3d

import android.opengl.Matrix
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import com.solarsearch.core.astro.PathPoint
import com.solarsearch.core.terrain.HorizonProfile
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

/**
 * Caméra de la vue 3D, en orbite autour du lieu ou, en mode [pov], à hauteur d'homme sur le lieu.
 * Les champs sont des états Compose : l'interface se redessine quand ils changent.
 */
class OrbitCamera {
    /** Direction regardée (degrés, 0 = nord). */
    var azimuth by mutableFloatStateOf(0f)

    /** Orbite : inclinaison au-dessus de l'horizontale (degrés, regard vers le bas). */
    var pitch by mutableFloatStateOf(30f)

    /** Orbite : distance au lieu (km). */
    var distance by mutableFloatStateOf(7f)

    /** Point de vue à hauteur d'homme sur le lieu. */
    var pov by mutableStateOf(false)

    /** Vue sur place : hauteur du regard (degrés, positif vers le haut) et champ de vision vertical. */
    var lookUp by mutableFloatStateOf(5f)
    var fov by mutableFloatStateOf(60f)

    /** Position de l'œil au dernier calcul de [viewProjection] (km, repère de la scène). */
    @Volatile var eye = floatArrayOf(0f, 0f, 0f)
        private set

    /** Hauteur du sol (km, repère de la scène) sous un point (x, z) ; null tant que le relief n'est pas chargé. */
    @Volatile var groundAt: ((Float, Float) -> Float)? = null

    /** Rayon du dôme céleste : au-delà de tout relief en vue sur place, pour que les montagnes le masquent. */
    val domeRadius: Float get() = if (pov) POV_DOME_KM else ORBIT_DOME_KM

    fun viewProjection(width: Int, height: Int): FloatArray {
        val view = FloatArray(16)
        val proj = FloatArray(16)
        val aspect = width.toFloat() / height.coerceAtLeast(1)
        if (pov) {
            val eyeY = (groundAt?.invoke(0f, 0f) ?: 0f) + EYE_KM
            val f = SceneSpace.direction(azimuth.toDouble(), lookUp.toDouble())
            Matrix.setLookAtM(view, 0, 0f, eyeY, 0f, f[0], eyeY + f[1], f[2], 0f, 1f, 0f)
            eye = floatArrayOf(0f, eyeY, 0f)
            Matrix.perspectiveM(proj, 0, fov, aspect, 0.002f, POV_DOME_KM * 1.5f)
        } else {
            val f = SceneSpace.direction(azimuth.toDouble(), -pitch.toDouble())
            val d = distance
            val ex = -f[0] * d
            val ez = -f[2] * d
            var ey = -f[1] * d
            groundAt?.let { ground ->
                // En montagne, une caméra rasante frôlerait ou traverserait un versant : on la garde 400 m au-dessus du sol…
                ey = maxOf(ey, ground(ex, ez) + 0.4f)
                // … et on la relève si un versant cache le lieu (ligne de vue de l'œil au lieu dégagée).
                for (k in 0..16) {
                    val t = 0.2f + 0.8f * k / 16f
                    ey = maxOf(ey, (ground(ex * t, ez * t) + 0.1f) / t)
                }
            }
            Matrix.setLookAtM(view, 0, ex, ey, ez, 0f, 0f, 0f, 0f, 1f, 0f)
            eye = floatArrayOf(ex, ey, ez)
            Matrix.perspectiveM(proj, 0, 45f, aspect, d / 50f, d * 4f + 30f)
        }
        val out = FloatArray(16)
        Matrix.multiplyMM(out, 0, proj, 0, view, 0)
        return out
    }

    /** Position à l'écran d'un point de la scène, ou null s'il est derrière la caméra. */
    fun project(p: FloatArray, mvp: FloatArray, width: Float, height: Float): Offset? {
        val v = FloatArray(4)
        Matrix.multiplyMV(v, 0, mvp, 0, floatArrayOf(p[0], p[1], p[2], 1f), 0)
        if (v[3] <= 0.0001f) return null
        return Offset((v[0] / v[3] + 1) / 2 * width, (1 - v[1] / v[3]) / 2 * height)
    }

    /**
     * Point du relief visé par le pixel ([x], [y]) : marche le long du rayon de vue jusqu'à passer sous le sol.
     * Renvoie (x, z) en km dans le repère de la scène, ou null si le rayon part dans le ciel.
     */
    fun pickGround(x: Float, y: Float, width: Int, height: Int, maxKm: Float): Pair<Float, Float>? {
        val ground = groundAt ?: return null
        val inv = FloatArray(16)
        if (!Matrix.invertM(inv, 0, viewProjection(width, height), 0)) return null
        fun unproject(depth: Float): FloatArray {
            val ndc = floatArrayOf(x / width * 2 - 1, 1 - y / height * 2, depth, 1f)
            val w = FloatArray(4)
            Matrix.multiplyMV(w, 0, inv, 0, ndc, 0)
            return floatArrayOf(w[0] / w[3], w[1] / w[3], w[2] / w[3])
        }
        val a = unproject(-1f)
        val b = unproject(1f)
        val dir = FloatArray(3) { b[it] - a[it] }
        val len = kotlin.math.sqrt(dir[0] * dir[0] + dir[1] * dir[1] + dir[2] * dir[2])
        for (i in 0..2) dir[i] /= len
        var t = 0f
        val step = 0.01f
        while (t < 60f) {
            val px = a[0] + dir[0] * t
            val py = a[1] + dir[1] * t
            val pz = a[2] + dir[2] * t
            if (kotlin.math.abs(px) > maxKm || kotlin.math.abs(pz) > maxKm) {
                if (t > 1f && (kotlin.math.abs(px) > maxKm * 2 || kotlin.math.abs(pz) > maxKm * 2)) return null
            } else if (py <= ground(px, pz)) {
                return px to pz
            }
            t += step * (1 + t / 2)
        }
        return null
    }

    companion object {
        /** Sauvegarde de la caméra (changement d'onglet, rotation de l'écran). */
        val Saver = listSaver<OrbitCamera, Any>(
            save = { listOf(it.azimuth, it.pitch, it.distance, it.pov, it.lookUp, it.fov) },
            restore = {
                OrbitCamera().apply {
                    azimuth = it[0] as Float
                    pitch = it[1] as Float
                    distance = it[2] as Float
                    pov = it[3] as Boolean
                    lookUp = it[4] as Float
                    fov = it[5] as Float
                }
            },
        )

        const val ORBIT_DOME_KM = 3f
        const val POV_DOME_KM = 40f
        /** Hauteur des yeux au-dessus du sol (km). */
        const val EYE_KM = 0.002f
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
    /** Sommets du relief proprement dit (les suivants forment les parois du socle). */
    val surfaceVertexCount: Int = vertexCount,
) {
    companion object {
        /** Marqueur d'éclairage des parois du socle : le shader les peint d'une couleur unie. */
        const val WALL_LIGHT = -1f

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
            // Socle : parois verticales sur le pourtour, pour ne pas voir le ciel sous le relief depuis l'extérieur.
            val ring = buildList {
                for (i in 0 until n - 1) add(i)                              // bord j = 0
                for (j in 0 until n - 1) add(j * n + n - 1)                  // bord i = n - 1
                for (i in n - 1 downTo 1) add((n - 1) * n + i)               // bord j = n - 1
                for (j in n - 1 downTo 1) add(j * n)                         // bord i = 0
            }
            val minH = mesh.heights.minOrNull()?.toDouble() ?: base
            val bottom = ((minH - base) * exaggeration / 1000 - 0.3).toFloat()
            // Parois : haut et bas dupliqués (sommets propres aux parois, pour leur couleur unie).
            val m = ring.size
            val total = n * n + 2 * m
            val pos2 = pos.copyOf(total * 3)
            val nor2 = nor.copyOf(total * 3)
            val uv2 = uv.copyOf(total * 2)
            ring.forEachIndexed { r, top ->
                val ox = pos[top * 3]
                val oz = pos[top * 3 + 2]
                val len = kotlin.math.sqrt(ox * ox + oz * oz).coerceAtLeast(1e-3f)
                for ((k, y) in listOf(n * n + r to pos[top * 3 + 1], n * n + m + r to bottom)) {
                    pos2[k * 3] = ox
                    pos2[k * 3 + 1] = y
                    pos2[k * 3 + 2] = oz
                    // Normale horizontale vers l'extérieur.
                    nor2[k * 3] = ox / len
                    nor2[k * 3 + 1] = 0f
                    nor2[k * 3 + 2] = oz / len
                    uv2[k * 2] = uv[top * 2]
                    uv2[k * 2 + 1] = uv[top * 2 + 1]
                }
            }
            val idx2 = idx.copyOf(idx.size + m * 6)
            var c2 = idx.size
            for (r in 0 until m) {
                val a = n * n + r
                val b = n * n + (r + 1) % m
                val a2 = a + m
                val b2 = b + m
                idx2[c2++] = a; idx2[c2++] = a2; idx2[c2++] = b
                idx2[c2++] = b; idx2[c2++] = a2; idx2[c2++] = b2
            }
            return TerrainGeometry(floats(pos2), floats(nor2), floats(uv2), ints(idx2), idx2.size, total, n * n)
        }
    }
}

/** Points et segments superposés au relief (courses du soleil et de la lune, repères). */
class OverlayGeometry(val dots: List<Dots>, val lines: List<Lines>, val skirt: Strip? = null) {
    class Dots(val points: FloatBuffer, val count: Int, val color: FloatArray, val size: Float)
    class Lines(val points: FloatBuffer, val count: Int, val color: FloatArray)
    class Strip(val points: FloatBuffer, val count: Int, val color: FloatArray)

    companion object {
        /** Distance (km) à laquelle on dresse la silhouette du relief lointain, au-delà de la grille 3D. */
        const val SKIRT_KM = 7.5f

        /**
         * @param domeKm rayon du dôme céleste.
         * @param horizon si non nul (vue sur place), silhouette du relief lointain d'après le profil d'horizon,
         *   dressée à [SKIRT_KM] et vue depuis [eyeKm] au-dessus du lieu.
         */
        fun build(
            sunPath: List<PathPoint>,
            moonPath: List<PathPoint>,
            density: Float,
            domeKm: Float = OrbitCamera.ORBIT_DOME_KM,
            horizon: HorizonProfile? = null,
            eyeKm: Float = 0f,
        ): OverlayGeometry {
            val DOME_KM = domeKm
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
            val skirt = horizon?.let { h ->
                val pts = FloatArray(361 * 6)
                for (i in 0..360) {
                    val d = SceneSpace.direction(i.toDouble(), 0.0)
                    val top = eyeKm + SKIRT_KM * kotlin.math.tan(Math.toRadians(h.at(i.toDouble()))).toFloat()
                    floatArrayOf(d[0] * SKIRT_KM, top, d[2] * SKIRT_KM, d[0] * SKIRT_KM, -3f, d[2] * SKIRT_KM)
                        .copyInto(pts, i * 6)
                }
                Strip(floats(pts), 722, floatArrayOf(0.42f, 0.48f, 0.58f, 1f))
            }
            return OverlayGeometry(
                skirt = skirt,
                dots = listOf(
                    Dots(floats(moon), moon.size / 3, floatArrayOf(0.89f, 0.93f, 0.96f, 0.9f), 6f * density),
                    Dots(floats(sun), sun.size / 3, floatArrayOf(1f, 0.70f, 0f, 1f), 7f * density),
                ),
                lines = buildList {
                    // Cercle de l'horizon astronomique ; repère du lieu sauf en vue sur place (on est dessus).
                    add(Lines(floats(ring), 361, floatArrayOf(1f, 1f, 1f, 0.55f)))
                    if (horizon == null) add(Lines(floats(pin), 2, floatArrayOf(0.85f, 0.26f, 0.08f, 1f)))
                },
            )
        }
    }
}

internal fun floats(a: FloatArray): FloatBuffer =
    ByteBuffer.allocateDirect(a.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply { put(a); position(0) }

internal fun ints(a: IntArray): IntBuffer =
    ByteBuffer.allocateDirect(a.size * 4).order(ByteOrder.nativeOrder()).asIntBuffer().apply { put(a); position(0) }
