package com.solarsearch.ui.ar

import com.solarsearch.ui.common.hourMark
import com.solarsearch.R
import androidx.compose.ui.res.stringResource
import android.Manifest
import android.content.pm.PackageManager
import android.hardware.GeomagneticField
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.solarsearch.core.astro.PathPoint
import com.solarsearch.ui.AppState
import com.solarsearch.ui.common.cardinal
import com.solarsearch.ui.common.degrees
import com.solarsearch.ui.common.drawLabel
import com.solarsearch.ui.common.drawMoonDisk
import com.solarsearch.ui.common.wrap180
import com.solarsearch.ui.theme.SunColors
import kotlin.math.abs
import kotlin.math.hypot

/** Vue caméra avec la trajectoire du soleil et la ligne d'horizon superposées. */
@Composable
fun ArScreen(state: AppState) {
    val context = LocalContext.current
    var granted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }

    if (!granted) {
        Column(
            Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                stringResource(R.string.camera_explain),
                style = MaterialTheme.typography.bodyLarge,
            )
            Button(onClick = { launcher.launch(Manifest.permission.CAMERA) }, Modifier.padding(top = 16.dp)) {
                Text(stringResource(R.string.allow_camera))
            }
        }
        return
    }

    val sensor = remember { OrientationSensor(context) }
    DisposableEffect(sensor) {
        sensor.start()
        onDispose { sensor.stop() }
    }
    val optics = remember { CameraOptics.backCamera(context) }
    val declination = remember(state.place) {
        GeomagneticField(
            state.place.lat.toFloat(),
            state.place.lon.toFloat(),
            (state.horizon?.observerElevation ?: 0.0).toFloat(),
            System.currentTimeMillis(),
        ).declination
    }
    val textMeasurer = rememberTextMeasurer()

    Box(Modifier.fillMaxSize()) {
        CameraPreview(Modifier.fillMaxSize())

        val rotation = sensor.rotation.value
        val pointing = rotation?.let { pointingOf(it, declination) }
        Canvas(Modifier.fillMaxSize()) {
            if (rotation == null) return@Canvas
            val projection = ScreenProjection(
                rotation = rotation,
                focalPx = optics.focalPixels(size.width, size.height),
                width = size.width,
                height = size.height,
                declination = declination,
            )
            drawHorizon(projection, state, textMeasurer)
            drawSunPath(projection, state.summerPath, SunColors.Summer, dashed = true, state = state)
            drawSunPath(projection, state.winterPath, SunColors.Winter, dashed = true, state = state)
            drawMoonPath(projection, state)
            drawSunPath(projection, state.dayPath, SunColors.Sun, dashed = false, state = state)
            drawHourLabels(projection, state, textMeasurer)
            drawMoon(projection, state)
            drawSun(projection, state)
        }

        InfoPanel(
            state = state,
            pointing = pointing,
            sensorAvailable = sensor.available,
            headingAccuracy = sensor.headingAccuracy.value,
            modifier = Modifier.align(Alignment.BottomCenter).padding(8.dp),
        )
    }
}

@Composable
private fun CameraPreview(modifier: Modifier) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val providerFuture = remember { ProcessCameraProvider.getInstance(context) }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            PreviewView(ctx).apply {
                scaleType = PreviewView.ScaleType.FILL_CENTER
                providerFuture.addListener({
                    val provider = providerFuture.get()
                    val preview = Preview.Builder().build().also { it.setSurfaceProvider(surfaceProvider) }
                    provider.unbindAll()
                    runCatching {
                        provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview)
                    }
                }, ContextCompat.getMainExecutor(ctx))
            }
        },
    )
    DisposableEffect(Unit) {
        onDispose {
            if (providerFuture.isDone) runCatching { providerFuture.get().unbindAll() }
        }
    }
}

@Composable
private fun InfoPanel(
    state: AppState,
    pointing: Pair<Double, Double>?,
    sensorAvailable: Boolean,
    headingAccuracy: Float,
    modifier: Modifier,
) {
    val sun = state.sun
    Surface(modifier, color = Color.Black.copy(alpha = 0.55f), shape = MaterialTheme.shapes.medium) {
        Column(Modifier.padding(12.dp)) {
            val style = MaterialTheme.typography.bodyMedium.copy(color = Color.White)
            if (!sensorAvailable) {
                Text(stringResource(R.string.no_sensor), style = style)
                return@Column
            }
            pointing?.let { (az, el) ->
                Text(stringResource(R.string.aiming, degrees(az, 0), cardinal(az), degrees(el, 0)), style = style)
                val delta = wrap180(sun.azimuth - az)
                if (sun.apparentElevation > -5 && abs(delta) > 25) {
                    Text(
                        if (delta > 0) stringResource(R.string.sun_right, degrees(delta, 0))
                        else stringResource(R.string.sun_left, degrees(-delta, 0)),
                        style = style.copy(fontWeight = FontWeight.Bold, color = SunColors.Sun),
                    )
                }
                val moon = state.moon
                val moonDelta = wrap180(moon.azimuth - az)
                if (moon.apparentElevation > -2 && abs(moonDelta) > 25) {
                    Text(
                        if (moonDelta > 0) stringResource(R.string.moon_right, degrees(moonDelta, 0))
                        else stringResource(R.string.moon_left, degrees(-moonDelta, 0)),
                        style = style.copy(color = SunColors.Moon),
                    )
                }
            }
            if (!headingAccuracy.isNaN() && headingAccuracy > 15f) {
                Text(
                    stringResource(R.string.compass_inaccurate, headingAccuracy.toInt()),
                    style = style.copy(color = Color(0xFFFFAB91)),
                )
            }
        }
    }
}

private fun DrawScope.drawHorizon(p: ScreenProjection, state: AppState, tm: TextMeasurer) {
    // Ligne du relief (ou horizon plat), degré par degré.
    var prev: Offset? = null
    for (i in 0..360) {
        val az = i.toDouble()
        val cur = p.project(az, state.horizonAt(az))
        if (prev != null && cur != null && hypot(cur.x - prev.x, cur.y - prev.y) < size.width) {
            drawLine(Color.White, prev, cur, strokeWidth = 4f, cap = StrokeCap.Round)
            drawLine(Color(0xFF2E7D32), prev, cur, strokeWidth = 2f, cap = StrokeCap.Round)
        }
        prev = cur
    }
    // Points cardinaux sur l'horizon.
    val style = TextStyle(color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
    for (az in 0 until 360 step 45) {
        val pos = p.project(az.toDouble(), state.horizonAt(az.toDouble()) - 2) ?: continue
        drawLabel(tm, cardinal(az.toDouble()), pos + Offset(-10f, 0f), style)
    }
}

private fun DrawScope.drawSunPath(
    p: ScreenProjection,
    points: List<PathPoint>,
    color: Color,
    dashed: Boolean,
    state: AppState,
) {
    val effect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(14f, 12f)) else null
    var prev: Offset? = null
    for (pt in points) {
        val pos = pt.position
        val cur = if (pos.apparentElevation > -6) p.project(pos.azimuth, pos.apparentElevation) else null
        if (prev != null && cur != null && hypot(cur.x - prev.x, cur.y - prev.y) < size.width) {
            val visible = state.isVisible(pos)
            drawLine(
                color = if (visible || dashed) color else color.copy(alpha = 0.35f),
                start = prev,
                end = cur,
                strokeWidth = if (dashed) 3f else 7f,
                cap = StrokeCap.Round,
                pathEffect = effect,
            )
        }
        prev = cur
    }
}

private fun DrawScope.drawHourLabels(p: ScreenProjection, state: AppState, tm: TextMeasurer) {
    val style = TextStyle(color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    for (pt in state.dayPath) {
        val local = pt.time.atZone(state.zone)
        if (local.minute != 0 || pt.position.apparentElevation < -3) continue
        val pos = p.project(pt.position.azimuth, pt.position.apparentElevation) ?: continue
        drawCircle(Color.White, 7f, pos)
        drawLabel(tm, hourMark(local.hour), pos + Offset(10f, -24f), style)
    }
}

private fun DrawScope.drawSun(p: ScreenProjection, state: AppState) {
    val sun = state.sun
    val pos = p.project(sun.azimuth, sun.apparentElevation) ?: return
    val color = if (state.isVisible(sun)) SunColors.Sun else SunColors.SunHidden
    drawCircle(color.copy(alpha = 0.35f), 60f, pos)
    drawCircle(color, 34f, pos)
    drawCircle(Color.White, 34f, pos, style = Stroke(width = 3f))
}

private fun DrawScope.drawMoonPath(p: ScreenProjection, state: AppState) {
    val effect = PathEffect.dashPathEffect(floatArrayOf(4f, 12f))
    var prev: Offset? = null
    for (pt in state.moonPath) {
        val pos = pt.position
        val cur = if (pos.apparentElevation > -6) p.project(pos.azimuth, pos.apparentElevation) else null
        if (prev != null && cur != null && hypot(cur.x - prev.x, cur.y - prev.y) < size.width) {
            drawLine(
                color = SunColors.MoonPath.copy(alpha = if (state.isVisible(pos)) 0.95f else 0.4f),
                start = prev,
                end = cur,
                strokeWidth = 5f,
                cap = StrokeCap.Round,
                pathEffect = effect,
            )
        }
        prev = cur
    }
}

private fun DrawScope.drawMoon(p: ScreenProjection, state: AppState) {
    val moon = state.moon
    val pos = p.project(moon.azimuth, moon.apparentElevation) ?: return
    // Taille réelle du disque à l'écran, agrandie pour rester visible.
    val real = p.project(moon.azimuth, moon.apparentElevation + moon.semiDiameter)
        ?.let { hypot(it.x - pos.x, it.y - pos.y) } ?: 0f
    drawMoonDisk(pos, maxOf(real, 26f), moon, state.place.lat < 0, hidden = !state.isVisible(moon.horizontal))
}
