package com.solarsearch.ui.map3d

import android.graphics.Bitmap
import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.GLUtils
import java.util.concurrent.atomic.AtomicReference
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

/**
 * Rendu OpenGL ES 3 du relief texturé, éclairé par le soleil (ombre propre et ombres portées
 * précalculées par sommet), avec les courses du soleil et de la lune en pointillés sur un dôme.
 * Les données arrivent de n'importe quel fil et sont envoyées au GPU au prochain dessin.
 */
class TerrainRenderer(private val camera: OrbitCamera) : GLSurfaceView.Renderer {

    private val pendingGeometry = AtomicReference<TerrainGeometry?>()
    private val pendingTexture = AtomicReference<Bitmap?>()
    private val pendingLight = AtomicReference<FloatArray?>()
    private val pendingOverlay = AtomicReference<OverlayGeometry?>()

    @Volatile var sunDirection = floatArrayOf(0f, 1f, 0f)
    /** 1 en plein jour, 0 la nuit (transition pendant le crépuscule). */
    @Volatile var daylight = 1f

    /** Nappe de brouillard ou de mer de nuages : altitude de son sommet (km, repère de la scène), ou null. */
    @Volatile var fogLayerY: Float? = null

    /** Demi-largeur de la nappe (km). */
    @Volatile var fogExtent = 5f

    /** Brouillard autour de l'observateur : visibilité (km), ou 0 s'il n'y en a pas. */
    @Volatile var fogVisibilityKm = 0f

    private var width = 1
    private var height = 1
    private var terrainProgram = 0
    private var overlayProgram = 0
    private val buffers = IntArray(5) // positions, normales, uv, lumière, indices
    private var texture = 0
    private var indexCount = 0
    private var vertexCount = 0
    private var surfaceVertexCount = 0
    private var hasTexture = false
    private var overlay: OverlayGeometry? = null

    // Dernières données reçues : à renvoyer si le contexte OpenGL est recréé
    // (écran verrouillé, appli en arrière-plan), car le GPU les a alors perdues.
    @Volatile private var lastGeometry: TerrainGeometry? = null
    @Volatile private var lastTexture: Bitmap? = null
    @Volatile private var lastLight: FloatArray? = null

    fun setGeometry(g: TerrainGeometry) { lastGeometry = g; pendingGeometry.set(g) }
    fun setTexture(b: Bitmap) { lastTexture = b; pendingTexture.set(b) }
    fun setLight(l: FloatArray) { lastLight = l; pendingLight.set(l) }
    fun setOverlay(o: OverlayGeometry) = pendingOverlay.set(o)

    @Volatile private var clearRequested = false

    /** Ne plus dessiner le relief (changement de lieu) jusqu'à la prochaine géométrie. */
    fun clearTerrain() {
        lastGeometry = null
        lastTexture = null
        lastLight = null
        pendingGeometry.set(null)
        pendingTexture.set(null)
        pendingLight.set(null)
        clearRequested = true
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        terrainProgram = program(TERRAIN_VS, TERRAIN_FS)
        overlayProgram = program(OVERLAY_VS, OVERLAY_FS)
        GLES30.glGenBuffers(5, buffers, 0)
        val t = IntArray(1)
        GLES30.glGenTextures(1, t, 0)
        texture = t[0]
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
        // Nouveau contexte : les tampons et la texture précédents n'existent plus, on renvoie tout.
        indexCount = 0
        vertexCount = 0
        hasTexture = false
        lastGeometry?.let { pendingGeometry.compareAndSet(null, it) }
        lastTexture?.let { pendingTexture.compareAndSet(null, it) }
        lastLight?.let { pendingLight.compareAndSet(null, it) }
    }

    override fun onSurfaceChanged(gl: GL10?, w: Int, h: Int) {
        width = w
        height = h
        GLES30.glViewport(0, 0, w, h)
    }

    override fun onDrawFrame(gl: GL10?) {
        upload()
        val day = daylight
        val fog = fogColor()
        if (fogVisibilityKm > 0f) {
            GLES30.glClearColor(fog[0], fog[1], fog[2], 1f)
        } else {
            GLES30.glClearColor(0.05f + 0.50f * day, 0.07f + 0.65f * day, 0.15f + 0.75f * day, 1f)
        }
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)
        val mvp = camera.viewProjection(width, height)
        if (indexCount > 0 && hasTexture) drawTerrain(mvp)
        overlay?.let { drawOverlay(it, mvp) }
        fogLayerY?.let { drawFogLayer(it, mvp) }
    }

    private fun upload() {
        if (clearRequested) {
            clearRequested = false
            indexCount = 0
            hasTexture = false
        }
        pendingGeometry.getAndSet(null)?.let { g ->
            bind(buffers[0], g.positions, g.vertexCount * 3)
            bind(buffers[1], g.normals, g.vertexCount * 3)
            bind(buffers[2], g.uvs, g.vertexCount * 2)
            GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, buffers[4])
            GLES30.glBufferData(GLES30.GL_ELEMENT_ARRAY_BUFFER, g.indexCount * 4, g.indices, GLES30.GL_STATIC_DRAW)
            indexCount = g.indexCount
            vertexCount = g.vertexCount
            surfaceVertexCount = g.surfaceVertexCount
            if (pendingLight.get() == null) pendingLight.set(FloatArray(g.surfaceVertexCount) { 1f })
        }
        pendingLight.getAndSet(null)?.let { l ->
            if (l.size == surfaceVertexCount) {
                // Les parois du socle restent dans la pénombre.
                val all = l.copyOf(vertexCount)
                all.fill(TerrainGeometry.WALL_LIGHT, l.size, vertexCount)
                GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, buffers[3])
                GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, all.size * 4, floats(all), GLES30.GL_DYNAMIC_DRAW)
            }
        }
        pendingTexture.getAndSet(null)?.let { b ->
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texture)
            GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR_MIPMAP_LINEAR)
            GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
            GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE)
            GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE)
            GLUtils.texImage2D(GLES30.GL_TEXTURE_2D, 0, b, 0)
            GLES30.glGenerateMipmap(GLES30.GL_TEXTURE_2D)
            hasTexture = true
        }
        pendingOverlay.getAndSet(null)?.let { overlay = it }
    }

    private fun bind(buffer: Int, data: java.nio.FloatBuffer, count: Int) {
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, buffer)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, count * 4, data, GLES30.GL_STATIC_DRAW)
    }

    private fun drawTerrain(mvp: FloatArray) {
        val p = terrainProgram
        GLES30.glUseProgram(p)
        GLES30.glUniformMatrix4fv(GLES30.glGetUniformLocation(p, "uMVP"), 1, false, mvp, 0)
        val s = sunDirection
        GLES30.glUniform3f(GLES30.glGetUniformLocation(p, "uSun"), s[0], s[1], s[2])
        GLES30.glUniform1f(GLES30.glGetUniformLocation(p, "uDay"), daylight)
        val e = camera.eye
        val fog = fogColor()
        GLES30.glUniform3f(GLES30.glGetUniformLocation(p, "uEye"), e[0], e[1], e[2])
        GLES30.glUniform1f(GLES30.glGetUniformLocation(p, "uFogKm"), fogVisibilityKm)
        GLES30.glUniform3f(GLES30.glGetUniformLocation(p, "uFogColor"), fog[0], fog[1], fog[2])
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texture)
        GLES30.glUniform1i(GLES30.glGetUniformLocation(p, "uTex"), 0)
        attribute(p, "aPos", buffers[0], 3)
        attribute(p, "aNormal", buffers[1], 3)
        attribute(p, "aUV", buffers[2], 2)
        attribute(p, "aLight", buffers[3], 1)
        GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, buffers[4])
        GLES30.glDrawElements(GLES30.GL_TRIANGLES, indexCount, GLES30.GL_UNSIGNED_INT, 0)
        for (name in listOf("aPos", "aNormal", "aUV", "aLight")) {
            GLES30.glDisableVertexAttribArray(GLES30.glGetAttribLocation(p, name))
        }
    }

    private fun fogColor(): FloatArray {
        val k = 0.25f + 0.7f * daylight
        return floatArrayOf(0.88f * k, 0.90f * k, 0.93f * k)
    }

    /** Nappe horizontale translucide : le relief qui la dépasse reste visible (test de profondeur). */
    private fun drawFogLayer(y: Float, mvp: FloatArray) {
        val r = fogExtent
        val quad = floats(floatArrayOf(-r, y, -r, r, y, -r, -r, y, r, r, y, r))
        val p = overlayProgram
        GLES30.glUseProgram(p)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, 0)
        GLES30.glUniformMatrix4fv(GLES30.glGetUniformLocation(p, "uMVP"), 1, false, mvp, 0)
        val loc = GLES30.glGetAttribLocation(p, "aPos")
        GLES30.glEnableVertexAttribArray(loc)
        GLES30.glVertexAttribPointer(loc, 3, GLES30.GL_FLOAT, false, 0, quad)
        val c = fogColor()
        GLES30.glUniform4f(GLES30.glGetUniformLocation(p, "uColor"), c[0], c[1], c[2], 0.88f)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(p, "uRound"), 0f)
        GLES30.glDepthMask(false)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, 4)
        GLES30.glDepthMask(true)
        GLES30.glDisableVertexAttribArray(loc)
    }

    private fun attribute(program: Int, name: String, buffer: Int, size: Int) {
        val loc = GLES30.glGetAttribLocation(program, name)
        if (loc < 0) return
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, buffer)
        GLES30.glEnableVertexAttribArray(loc)
        GLES30.glVertexAttribPointer(loc, size, GLES30.GL_FLOAT, false, 0, 0)
    }

    private fun drawOverlay(o: OverlayGeometry, mvp: FloatArray) {
        val p = overlayProgram
        GLES30.glUseProgram(p)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, 0)
        GLES30.glUniformMatrix4fv(GLES30.glGetUniformLocation(p, "uMVP"), 1, false, mvp, 0)
        val loc = GLES30.glGetAttribLocation(p, "aPos")
        GLES30.glEnableVertexAttribArray(loc)
        val colorLoc = GLES30.glGetUniformLocation(p, "uColor")
        val sizeLoc = GLES30.glGetUniformLocation(p, "uSize")
        val roundLoc = GLES30.glGetUniformLocation(p, "uRound")
        o.skirt?.let { k ->
            // Silhouette du relief lointain, teintée selon la lumière du jour.
            val day = daylight
            GLES30.glVertexAttribPointer(loc, 3, GLES30.GL_FLOAT, false, 0, k.points)
            GLES30.glUniform4f(colorLoc, k.color[0] * (0.35f + 0.65f * day), k.color[1] * (0.35f + 0.65f * day), k.color[2] * (0.4f + 0.6f * day), 1f)
            GLES30.glUniform1f(roundLoc, 0f)
            GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, k.count)
        }
        GLES30.glLineWidth(3f)
        for (l in o.lines) {
            GLES30.glVertexAttribPointer(loc, 3, GLES30.GL_FLOAT, false, 0, l.points)
            GLES30.glUniform4fv(colorLoc, 1, l.color, 0)
            GLES30.glUniform1f(roundLoc, 0f)
            GLES30.glDrawArrays(GLES30.GL_LINE_STRIP, 0, l.count)
        }
        for (d in o.dots) {
            if (d.count == 0) continue
            GLES30.glVertexAttribPointer(loc, 3, GLES30.GL_FLOAT, false, 0, d.points)
            GLES30.glUniform4fv(colorLoc, 1, d.color, 0)
            GLES30.glUniform1f(sizeLoc, d.size)
            GLES30.glUniform1f(roundLoc, 1f)
            GLES30.glDrawArrays(GLES30.GL_POINTS, 0, d.count)
        }
        GLES30.glDisableVertexAttribArray(loc)
    }

    private fun program(vs: String, fs: String): Int {
        fun shader(type: Int, src: String): Int {
            val s = GLES30.glCreateShader(type)
            GLES30.glShaderSource(s, src)
            GLES30.glCompileShader(s)
            val ok = IntArray(1)
            GLES30.glGetShaderiv(s, GLES30.GL_COMPILE_STATUS, ok, 0)
            check(ok[0] != 0) { "Shader : " + GLES30.glGetShaderInfoLog(s) }
            return s
        }
        val p = GLES30.glCreateProgram()
        GLES30.glAttachShader(p, shader(GLES30.GL_VERTEX_SHADER, vs))
        GLES30.glAttachShader(p, shader(GLES30.GL_FRAGMENT_SHADER, fs))
        GLES30.glLinkProgram(p)
        return p
    }

    private companion object {
        const val TERRAIN_VS = """
            uniform mat4 uMVP;
            attribute vec3 aPos;
            attribute vec3 aNormal;
            attribute vec2 aUV;
            attribute float aLight;
            uniform vec3 uEye;
            varying vec2 vUV;
            varying vec3 vNormal;
            varying float vLight;
            varying float vDist;
            void main() {
                gl_Position = uMVP * vec4(aPos, 1.0);
                vDist = distance(aPos, uEye);
                vUV = aUV;
                vNormal = aNormal;
                vLight = aLight;
            }
        """
        const val TERRAIN_FS = """
            precision mediump float;
            uniform sampler2D uTex;
            uniform vec3 uSun;
            uniform float uDay;
            uniform float uFogKm;
            uniform vec3 uFogColor;
            varying vec2 vUV;
            varying vec3 vNormal;
            varying float vLight;
            varying float vDist;
            void main() {
                // Parois du socle (éclairage négatif) : couleur de terre unie plutôt que la carte étirée.
                vec3 base = vLight < -0.5 ? vec3(0.42, 0.36, 0.30) : texture2D(uTex, vUV).rgb;
                float diffuse = max(dot(normalize(vNormal), uSun), 0.0) * (vLight < -0.5 ? 0.6 : vLight);
                float ambient = mix(0.22, 0.42, uDay);
                vec3 c = base * (ambient + 0.85 * diffuse * uDay);
                c = mix(c * vec3(0.55, 0.62, 0.9), c, uDay);
                if (uFogKm > 0.0) {
                    // Brouillard : contraste divisé par ~20 à la distance de visibilité (loi de Koschmieder).
                    float f = 1.0 - exp(-3.0 * vDist / uFogKm);
                    c = mix(c, uFogColor, f);
                }
                gl_FragColor = vec4(c, 1.0);
            }
        """
        const val OVERLAY_VS = """
            uniform mat4 uMVP;
            uniform float uSize;
            attribute vec3 aPos;
            void main() {
                gl_Position = uMVP * vec4(aPos, 1.0);
                gl_PointSize = uSize;
            }
        """
        const val OVERLAY_FS = """
            precision mediump float;
            uniform vec4 uColor;
            uniform float uRound;
            void main() {
                if (uRound > 0.5) {
                    vec2 p = gl_PointCoord - vec2(0.5);
                    if (dot(p, p) > 0.25) discard;
                }
                gl_FragColor = uColor;
            }
        """
    }
}
