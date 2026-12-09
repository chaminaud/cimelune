package com.solarsearch.ui.map3d

import com.solarsearch.ui.common.hourMark
import com.solarsearch.R
import androidx.compose.ui.res.stringResource
import android.opengl.GLSurfaceView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.solarsearch.core.terrain.TerrainMesh
import com.solarsearch.core.weather.FogKind
import com.solarsearch.data.MapImage
import com.solarsearch.data.MapStyle
import com.solarsearch.data.MapTileRepository
import com.solarsearch.data.TerrainRepository
import com.solarsearch.ui.AppState
import com.solarsearch.ui.common.cardinal
import com.solarsearch.ui.common.drawLabel
import com.solarsearch.ui.common.drawMoonDisk
import com.solarsearch.ui.theme.SunColors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.withContext

private const val HALF_EXTENT_M = 5_000.0

/**
 * Relief 3D autour du lieu, éclairé par le soleil à l'heure choisie.
 * Glisser : tourner et incliner · Pincer : zoomer.
 */
@Composable
fun Map3DView(
    state: AppState,
    camera: OrbitCamera,
    style: MapStyle,
    exaggeration: Float,
    followCompass: Boolean,
    showSunPath: Boolean = true,
    showMoonPath: Boolean = true,
    onPointSelected: (Double, Double) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
) {
    // En vue sur place, le relief est à l'échelle réelle : sinon les angles vus depuis le sol seraient faux.
    val relief = if (camera.pov) 1f else exaggeration
    val context = LocalContext.current
    val loadingFailed = stringResource(R.string.loading_failed)
    val lifecycleOwner = LocalLifecycleOwner.current
    val density = LocalDensity.current.density
    val terrainRepo = remember { TerrainRepository(context) }
    val tileRepo = remember { MapTileRepository(context) }
    val renderer = remember { TerrainRenderer(camera) }
    val glView = remember {
        GLSurfaceView(context).apply {
            setEGLContextClientVersion(3)
            setEGLConfigChooser(8, 8, 8, 8, 24, 0)
            preserveEGLContextOnPause = true
            setRenderer(renderer)
            renderMode = GLSurfaceView.RENDERMODE_WHEN_DIRTY
        }
    }

    var mesh by remember { mutableStateOf<TerrainMesh?>(null) }
    var image by remember { mutableStateOf<MapImage?>(null) }
    var progress by remember { mutableStateOf<Float?>(0f) }
    var error by remember { mutableStateOf<String?>(null) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> glView.onResume()
                Lifecycle.Event.ON_PAUSE -> glView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        glView.onResume()
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            glView.onPause()
        }
    }

    // Chargement du relief puis de la carte.
    LaunchedEffect(state.place, style) {
        error = null
        progress = 0f
        // Nouveau lieu : l'ancienne carte ne doit pas être plaquée sur le nouveau relief en attendant.
        if (mesh?.let { it.centerLat != state.place.lat || it.centerLon != state.place.lon } == true) {
            mesh = null
            image = null
            renderer.clearTerrain()
        }
        try {
            val m = mesh?.takeIf { it.centerLat == state.place.lat && it.centerLon == state.place.lon }
                ?: withContext(Dispatchers.Default) {
                    val source = terrainRepo.elevationSource(state.place.lat, state.place.lon, HALF_EXTENT_M * 1.5)
                    TerrainMesh.build(source, state.place.lat, state.place.lon, HALF_EXTENT_M)
                }
            mesh = m
            val img = tileRepo.image(
                style,
                south = m.latOf(-HALF_EXTENT_M), west = m.lonOf(-HALF_EXTENT_M),
                north = m.latOf(HALF_EXTENT_M), east = m.lonOf(HALF_EXTENT_M),
            ) { progress = it }
            image = img
            renderer.setTexture(img.bitmap)
            progress = null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = e.message ?: loadingFailed
            progress = null
        }
    }

    // Géométrie (dépend de l'exagération du relief).
    LaunchedEffect(mesh, image, relief) {
        val m = mesh ?: return@LaunchedEffect
        val base = m.centerHeight
        camera.groundAt = { x, z -> ((m.heightAt(x * 1000.0, -z * 1000.0) - base) * relief / 1000).toFloat() }
        val img = image ?: return@LaunchedEffect
        renderer.setGeometry(withContext(Dispatchers.Default) { TerrainGeometry.build(m, img, relief) })
        glView.requestRender()
    }

    // Éclairage : recalculé à chaque changement d'heure, en sautant les étapes intermédiaires pendant l'animation.
    val sunState = rememberUpdatedState(state.sun)
    LaunchedEffect(mesh, relief) {
        val m = mesh ?: return@LaunchedEffect
        snapshotFlow { sunState.value }.conflate().collect { sun ->
            val light = withContext(Dispatchers.Default) { m.sunlight(sun.azimuth, sun.apparentElevation, relief) }
            renderer.sunDirection = SceneSpace.direction(sun.azimuth, sun.apparentElevation)
            renderer.daylight = ((sun.apparentElevation + 6) / 9).toFloat().coerceIn(0f, 1f)
            renderer.setLight(light)
            glView.requestRender()
        }
    }

    LaunchedEffect(state.dayPath, state.moonPath, showSunPath, showMoonPath, camera.pov, state.horizon) {
        val sunPath = if (showSunPath) state.dayPath else emptyList()
        val moonPath = if (showMoonPath) state.moonPath else emptyList()
        val pov = camera.pov
        renderer.setOverlay(withContext(Dispatchers.Default) {
            OverlayGeometry.build(
                sunPath, moonPath, density,
                domeKm = camera.domeRadius,
                horizon = if (pov) state.horizon else null,
                eyeKm = OrbitCamera.EYE_KM,
            )
        })
        glView.requestRender()
    }

    // Brouillard et mer de nuages à l'heure choisie.
    val fog = state.fogNow
    LaunchedEffect(fog, mesh, relief, camera.pov) {
        val m = mesh
        if (fog == null || m == null) {
            renderer.fogLayerY = null
            renderer.fogVisibilityKm = 0f
        } else {
            val base = m.centerHeight
            val top = fog.layer?.topM ?: (base + 150.0)
            renderer.fogLayerY = ((top - base) * relief / 1000).toFloat()
            renderer.fogExtent = (HALF_EXTENT_M / 1000).toFloat()
            // Dans le brouillard, vue sur place : voile selon la visibilité ; la nappe est alors au-dessus de nous.
            renderer.fogVisibilityKm = if (fog.kind == FogKind.FOG && camera.pov) {
                ((fog.visibilityM ?: 300.0).coerceIn(50.0, 2_000.0) / 1000).toFloat()
            } else 0f
        }
        glView.requestRender()
    }

    LaunchedEffect(Unit) {
        snapshotFlow { listOf(camera.azimuth, camera.pitch, camera.distance, camera.lookUp, camera.fov, if (camera.pov) 1f else 0f) }
            .collect { glView.requestRender() }
    }

    val follow by rememberUpdatedState(followCompass)
    val onPoint by rememberUpdatedState(onPointSelected)
    val meshState = rememberUpdatedState(mesh)
    val textMeasurer = rememberTextMeasurer()

    Box(modifier) {
        AndroidView(factory = { glView }, modifier = Modifier.fillMaxSize())
        Canvas(
            Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, rotation ->
                        if (camera.pov) {
                            // Regarder autour de soi : le paysage suit le doigt.
                            val degPerPx = camera.fov / size.height
                            if (!follow) camera.azimuth = ((camera.azimuth - pan.x * degPerPx - rotation) % 360 + 360) % 360
                            camera.lookUp = (camera.lookUp + pan.y * degPerPx).coerceIn(-60f, 75f)
                            camera.fov = (camera.fov / zoom).coerceIn(15f, 100f)
                        } else {
                            if (!follow) camera.azimuth = ((camera.azimuth - pan.x * 0.25f - rotation) % 360 + 360) % 360
                            camera.pitch = (camera.pitch + pan.y * 0.15f).coerceIn(5f, 89f)
                            camera.distance = (camera.distance / zoom).coerceIn(1.5f, 20f)
                        }
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures(onLongPress = { at ->
                        val m = meshState.value ?: return@detectTapGestures
                        camera.pickGround(at.x, at.y, size.width, size.height, (HALF_EXTENT_M / 1000).toFloat())?.let { (x, z) ->
                            onPoint(m.latOf(-z * 1000.0), m.lonOf(x * 1000.0))
                        }
                    })
                }
        ) {
            if (mesh == null) return@Canvas
            val mvp = camera.viewProjection(size.width.toInt(), size.height.toInt())
            val dome = camera.domeRadius
            fun at(az: Double, el: Double): Offset? =
                camera.project(SceneSpace.direction(az, el).map { it * dome }.toFloatArray(), mvp, size.width, size.height)

            // Points cardinaux sur le cercle de l'horizon.
            for (az in 0 until 360 step 45) {
                val pos = at(az.toDouble(), 0.0) ?: continue
                val label = cardinal(az.toDouble())
                val style = TextStyle(
                    color = if (az == 0) Color(0xFFFF5252) else Color.White,
                    fontSize = if (az % 90 == 0) 18.sp else 13.sp,
                    fontWeight = FontWeight.Bold,
                    shadow = androidx.compose.ui.graphics.Shadow(Color.Black, blurRadius = 4f),
                )
                drawLabel(textMeasurer, label, pos + Offset(-8f, -12f), style)
            }
            // Heures sur la course du soleil.
            val hourStyle = TextStyle(
                color = Color.White, fontSize = 12.sp,
                shadow = androidx.compose.ui.graphics.Shadow(Color.Black, blurRadius = 4f),
            )
            for (p in if (showSunPath) state.dayPath else emptyList()) {
                val local = p.time.atZone(state.zone)
                if (local.minute != 0 || p.position.apparentElevation < 1) continue
                val pos = at(p.position.azimuth, p.position.apparentElevation) ?: continue
                drawLabel(textMeasurer, hourMark(local.hour), pos + Offset(8f, -8f), hourStyle)
            }
            // Lune et soleil à l'heure choisie.
            val moon = state.moon
            if (moon.apparentElevation > -1) {
                at(moon.azimuth, moon.apparentElevation)?.let {
                    drawMoonDisk(it, 14f * density, moon, state.place.lat < 0, hidden = !state.isVisible(moon.horizontal))
                }
            }
            val sun = state.sun
            if (sun.apparentElevation > -1) {
                at(sun.azimuth, sun.apparentElevation)?.let {
                    val color = if (state.isVisible(sun)) SunColors.Sun else SunColors.SunHidden
                    drawCircle(color.copy(alpha = 0.35f), 26f * density, it)
                    drawCircle(color, 15f * density, it)
                    drawCircle(Color.White, 15f * density, it, style = Stroke(2f))
                }
            }
        }

        if (progress != null || error != null) {
            Surface(
                Modifier.align(Alignment.Center).padding(24.dp),
                shape = MaterialTheme.shapes.medium,
                tonalElevation = 4.dp,
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(error ?: stringResource(if (mesh == null) R.string.loading_terrain else R.string.loading_map))
                    progress?.let {
                        LinearProgressIndicator(progress = { it }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
                    }
                }
            }
        }
        Text(
            style.attribution,
            Modifier.align(Alignment.BottomEnd).padding(4.dp),
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
        )
    }
}
