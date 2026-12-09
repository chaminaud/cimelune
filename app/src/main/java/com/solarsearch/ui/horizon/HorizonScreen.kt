package com.solarsearch.ui.horizon

import com.solarsearch.ui.common.hourMark
import com.solarsearch.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Surface
import androidx.compose.runtime.mutableStateOf
import com.solarsearch.ui.AppViewModel
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.solarsearch.core.astro.PathPoint
import com.solarsearch.core.astro.normalizeDegrees
import com.solarsearch.ui.AppState
import com.solarsearch.ui.common.cardinal
import com.solarsearch.ui.common.drawMoonDisk
import com.solarsearch.ui.common.wrap180
import com.solarsearch.ui.theme.SunColors
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor

/**
 * Diagramme azimut / hauteur : profil du relief, trajectoire du jour et des solstices.
 * Glisser pour se déplacer en azimut, pincer pour zoomer.
 */
@Composable
fun HorizonScreen(state: AppState, vm: AppViewModel) {
    var alignOpen by rememberSaveable { mutableStateOf(false) }
    /** Mode « toucher le relief » : le prochain appui sur le diagramme choisit la cible. */
    var picking by remember { mutableStateOf(false) }
    var center by rememberSaveable(state.place.lat >= 0) { mutableFloatStateOf(if (state.place.lat >= 0) 180f else 0f) }
    var span by rememberSaveable { mutableFloatStateOf(200f) }
    val textMeasurer = rememberTextMeasurer()

    Box(Modifier.fillMaxSize()) {
        Canvas(
            Modifier
                .fillMaxSize()
                .pointerInput(picking) {
                    if (picking) detectTapGestures { p ->
                        vm.setTargetFromHorizon(center + (p.x / size.width - 0.5) * span)
                        picking = false
                        alignOpen = true
                    }
                }
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        span = (span / zoom).coerceIn(30f, 360f)
                        center = normalizeDegrees((center - pan.x * span / size.width).toDouble()).toFloat()
                    }
                }
        ) {
            val maxPathEl = (state.summerPath + state.winterPath + state.dayPath + state.moonPath)
                .maxOfOrNull { it.position.apparentElevation } ?: 60.0
            val chart = Chart(
                width = size.width,
                height = size.height,
                center = center.toDouble(),
                span = span.toDouble(),
                minEl = -8.0,
                maxEl = (ceil((maxPathEl + 8) / 10) * 10).coerceIn(20.0, 92.0),
            )
            drawSky(chart)
            drawGrid(chart, textMeasurer)
            drawTerrain(chart, state)
            drawPath(chart, state.summerPath, SunColors.Summer, dashed = true, state = state)
            drawPath(chart, state.winterPath, SunColors.Winter, dashed = true, state = state)
            drawMoonPath(chart, state)
            drawPath(chart, state.dayPath, SunColors.Sun, dashed = false, state = state)
            drawHourMarks(chart, state, textMeasurer)
            drawCurrentMoon(chart, state)
            drawCurrentSun(chart, state)
            state.alignTarget?.let { drawTarget(chart, it.azimuth, it.elevation) }
        }

        Column(Modifier.align(Alignment.TopStart).padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(
                colors = FilterChipDefaults.filterChipColors(containerColor = MaterialTheme.colorScheme.surface),
                selected = alignOpen || state.alignTarget != null,
                onClick = { alignOpen = !alignOpen; picking = false },
                label = { Text(if (state.alignTarget != null) "🎯 ${state.alignTarget.name.substringBefore(',')}" else stringResource(R.string.alignment_chip), maxLines = 1) },
            )
            if (picking) {
                Surface(shape = MaterialTheme.shapes.small, tonalElevation = 3.dp) {
                    Text(stringResource(R.string.tap_terrain_hint), Modifier.padding(8.dp), style = MaterialTheme.typography.bodyMedium)
                }
            } else if (alignOpen) {
                AlignPanel(
                    state, vm,
                    onPickOnHorizon = { picking = true; alignOpen = false },
                    onPassage = { vm.goTo(it.time); center = it.azimuth.toFloat(); alignOpen = false },
                )
            }
        }
        Text(
            stringResource(R.string.horizon_help),
            Modifier.align(Alignment.BottomStart).padding(8.dp),
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.85f),
        )
    }
}

/** Mire sur la cible de l'alignement. */
private fun DrawScope.drawTarget(c: Chart, az: Double, el: Double) {
    val p = Offset(c.x(az), c.y(el))
    val red = Color(0xFFE53935)
    drawCircle(Color.White, radius = 15f, center = p, style = Stroke(width = 6f))
    drawCircle(red, radius = 15f, center = p, style = Stroke(width = 3.5f))
    for ((dx, dy) in listOf(1f to 0f, -1f to 0f, 0f to 1f, 0f to -1f)) {
        drawLine(red, Offset(p.x + dx * 9f, p.y + dy * 9f), Offset(p.x + dx * 26f, p.y + dy * 26f), strokeWidth = 3.5f)
    }
}

private class Chart(
    val width: Float,
    val height: Float,
    val center: Double,
    val span: Double,
    val minEl: Double,
    val maxEl: Double,
) {
    fun x(az: Double): Float = (width / 2 + wrap180(az - center) / span * width).toFloat()
    fun y(el: Double): Float = (height - (el - minEl) / (maxEl - minEl) * height).toFloat()
    fun azAt(px: Float): Double = center + (px / width - 0.5) * span
}

private fun DrawScope.drawSky(c: Chart) {
    drawRect(Brush.verticalGradient(listOf(SunColors.SkyTop, SunColors.SkyBottom)))
}

private fun DrawScope.drawGrid(c: Chart, tm: TextMeasurer) {
    val line = Color.White.copy(alpha = 0.25f)
    val labelStyle = TextStyle(color = Color.White.copy(alpha = 0.9f), fontSize = 11.sp)
    // Hauteurs
    var el = ceil(c.minEl / 10) * 10
    while (el <= c.maxEl) {
        val y = c.y(el)
        drawLine(if (el == 0.0) Color.White.copy(alpha = 0.6f) else line, Offset(0f, y), Offset(c.width, y), strokeWidth = 1f)
        drawText(tm, "${el.toInt()}°", Offset(4f, y - 16f), labelStyle)
        el += 10
    }
    // Azimuts
    val step = when {
        c.span > 240 -> 45.0
        c.span > 90 -> 15.0
        else -> 5.0
    }
    var az = floor(c.azAt(0f) / step) * step
    while (az <= c.azAt(c.width)) {
        val x = c.x(az)
        drawLine(line, Offset(x, 0f), Offset(x, c.height), strokeWidth = 1f)
        val n = normalizeDegrees(az)
        val label = if (abs(n % 45.0) < 1e-6) "${cardinal(n)} ${n.toInt()}°" else "${n.toInt()}°"
        drawText(tm, label, Offset(x + 3f, 4f), labelStyle)
        az += step
    }
}

private fun DrawScope.drawTerrain(c: Chart, state: AppState) {
    val horizon = state.horizon ?: return
    val path = Path().apply {
        moveTo(0f, c.height)
        var px = 0f
        while (px <= c.width) {
            lineTo(px, c.y(horizon.at(c.azAt(px))))
            px += 2f
        }
        lineTo(c.width, c.y(horizon.at(c.azAt(c.width))))
        lineTo(c.width, c.height)
        close()
    }
    drawPath(path, Brush.verticalGradient(listOf(SunColors.Terrain, SunColors.TerrainEdge)))
    drawPath(path, Color.Black.copy(alpha = 0.4f), style = Stroke(width = 1.5f))
}

private fun DrawScope.drawPath(c: Chart, points: List<PathPoint>, color: Color, dashed: Boolean, state: AppState) {
    if (points.size < 2) return
    val effect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(12f, 10f)) else null
    for (i in 0 until points.size - 1) {
        val a = points[i].position
        val b = points[i + 1].position
        if (a.apparentElevation < c.minEl && b.apparentElevation < c.minEl) continue
        val xa = c.x(a.azimuth)
        val xb = c.x(b.azimuth)
        if (abs(xa - xb) > c.width / 2) continue // passage d'un bord à l'autre
        val visible = state.isVisible(a) && state.isVisible(b)
        drawLine(
            color = if (visible || dashed) color else color.copy(alpha = 0.35f),
            start = Offset(xa, c.y(a.apparentElevation)),
            end = Offset(xb, c.y(b.apparentElevation)),
            strokeWidth = if (dashed) 2.5f else 5f,
            cap = StrokeCap.Round,
            pathEffect = effect,
        )
    }
}

private fun DrawScope.drawHourMarks(c: Chart, state: AppState, tm: TextMeasurer) {
    val style = TextStyle(color = Color.White, fontSize = 11.sp)
    for (p in state.dayPath) {
        val local = p.time.atZone(state.zone)
        if (local.minute != 0 || p.position.apparentElevation < c.minEl + 1) continue
        val x = c.x(p.position.azimuth)
        if (x < 0 || x > c.width) continue
        val y = c.y(p.position.apparentElevation)
        drawCircle(Color.White, radius = 5f, center = Offset(x, y))
        drawText(tm, hourMark(local.hour), Offset(x + 6f, y + 4f), style)
    }
}

private fun DrawScope.drawCurrentSun(c: Chart, state: AppState) {
    val sun = state.sun
    if (sun.apparentElevation < c.minEl) return
    val center = Offset(c.x(sun.azimuth), c.y(sun.apparentElevation))
    val visible = state.isVisible(sun)
    val color = if (visible) SunColors.Sun else SunColors.SunHidden
    drawCircle(color.copy(alpha = 0.3f), radius = 34f, center = center)
    drawCircle(color, radius = 18f, center = center)
    drawCircle(Color.White, radius = 18f, center = center, style = Stroke(width = 2f))
}

private fun DrawScope.drawMoonPath(c: Chart, state: AppState) {
    val points = state.moonPath
    val effect = PathEffect.dashPathEffect(floatArrayOf(3f, 9f))
    for (i in 0 until points.size - 1) {
        val a = points[i].position
        val b = points[i + 1].position
        if (a.apparentElevation < c.minEl && b.apparentElevation < c.minEl) continue
        val xa = c.x(a.azimuth)
        val xb = c.x(b.azimuth)
        if (abs(xa - xb) > c.width / 2) continue
        val visible = state.isVisible(a) && state.isVisible(b)
        drawLine(
            color = SunColors.MoonPath.copy(alpha = if (visible) 0.95f else 0.4f),
            start = Offset(xa, c.y(a.apparentElevation)),
            end = Offset(xb, c.y(b.apparentElevation)),
            strokeWidth = 4f,
            cap = StrokeCap.Round,
            pathEffect = effect,
        )
    }
}

private fun DrawScope.drawCurrentMoon(c: Chart, state: AppState) {
    val moon = state.moon
    if (moon.apparentElevation < c.minEl) return
    drawMoonDisk(
        center = Offset(c.x(moon.azimuth), c.y(moon.apparentElevation)),
        radius = 15f,
        moon = moon,
        southern = state.place.lat < 0,
        hidden = !state.isVisible(moon.horizontal),
    )
}
