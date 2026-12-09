package com.solarsearch.ui.map

import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Point
import android.hardware.GeomagneticField
import androidx.compose.foundation.Canvas as ComposeCanvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.Icon
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableDoubleStateOf
import org.osmdroid.events.ZoomEvent
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.MapListener
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.solarsearch.core.astro.SolarPosition
import com.solarsearch.ui.AppState
import com.solarsearch.ui.ar.OrientationSensor
import com.solarsearch.ui.ar.headingOf
import com.solarsearch.data.MapStyle
import com.solarsearch.ui.common.moonLitPath
import com.solarsearch.ui.common.wrap180
import com.solarsearch.ui.map3d.Map3DView
import com.solarsearch.ui.map3d.OrbitCamera
import androidx.compose.foundation.layout.Row
import com.solarsearch.ui.theme.SunColors
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Overlay
import org.osmdroid.views.overlay.gestures.RotationGestureOverlay
import java.time.Instant
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.tan

/** Hauteurs proposées pour l'objet dont on projette l'ombre (0 = pas d'ombre). */
private val SHADOW_HEIGHTS = listOf(
    0.0 to "Pas d'ombre",
    1.8 to "Personne (1,8 m)",
    10.0 to "Maison (10 m)",
    30.0 to "Arbre, immeuble (30 m)",
    100.0 to "Tour, falaise (100 m)",
)

/**
 * Carte OpenStreetMap avec, autour du lieu, un diagramme polaire du soleil et de la lune,
 * l'ombre portée d'un objet de hauteur choisie, et une orientation qui peut suivre la boussole.
 * Un appui long choisit un nouveau lieu.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MapScreen(state: AppState, onPointSelected: (Double, Double) -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val onPoint by rememberUpdatedState(onPointSelected)

    var orientation by remember { mutableFloatStateOf(0f) }
    var followCompass by rememberSaveable { mutableStateOf(false) }
    var shadowHeight by rememberSaveable { mutableStateOf(10.0) }
    var menuOpen by rememberSaveable { mutableStateOf(false) }
    var is3D by rememberSaveable { mutableStateOf(false) }
    var showSunPath by rememberSaveable { mutableStateOf(true) }
    var showMoonPath by rememberSaveable { mutableStateOf(true) }
    var mapStyle by rememberSaveable { mutableStateOf(MapStyle.PLAN) }
    var exaggeration by rememberSaveable { mutableStateOf(1.5f) }
    // Par défaut, la caméra regarde vers l'équateur : la course du soleil se déploie devant elle.
    val camera = rememberSaveable(saver = OrbitCamera.Saver) {
        OrbitCamera().apply { azimuth = if (state.place.lat >= 0) 180f else 0f }
    }

    // Cadrage de la carte 2D, gardé quand on change d'onglet.
    var mapZoom by rememberSaveable { mutableDoubleStateOf(15.0) }
    var mapLat by rememberSaveable { mutableDoubleStateOf(state.place.lat) }
    var mapLon by rememberSaveable { mutableDoubleStateOf(state.place.lon) }
    var mapRotation by rememberSaveable { mutableFloatStateOf(0f) }
    /** Lieu sur lequel la carte a été centrée : on ne recentre que si le lieu change. */
    var centeredOn by rememberSaveable { mutableStateOf(state.place.key) }

    val sunOverlay = remember { SunOverlay { orientation = it; mapRotation = it } }
    val rotationGesture = remember { mutableStateOf<RotationGestureOverlay?>(null) }
    val mapView = remember {
        MapView(context).apply {
            // Retirée de l'écran pendant la vue 3D : osmdroid la détruirait (tuiles et calques) ;
            // on la libère nous-mêmes quand l'écran Carte disparaît (onDetach plus bas).
            setDestroyMode(false)
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            controller.setZoom(mapZoom)
            controller.setCenter(GeoPoint(mapLat, mapLon))
            mapOrientation = mapRotation
            addMapListener(object : MapListener {
                override fun onScroll(event: ScrollEvent?): Boolean {
                    mapCenter.let { mapLat = it.latitude; mapLon = it.longitude }
                    return false
                }

                override fun onZoom(event: ZoomEvent?): Boolean {
                    mapZoom = zoomLevelDouble
                    return false
                }
            })
            overlays.add(MapEventsOverlay(object : MapEventsReceiver {
                override fun singleTapConfirmedHelper(p: GeoPoint?) = false
                override fun longPressHelper(p: GeoPoint?): Boolean {
                    p ?: return false
                    onPoint(p.latitude, p.longitude)
                    return true
                }
            }))
            val gesture = RotationGestureOverlay(this).apply { isEnabled = true }
            rotationGesture.value = gesture
            overlays.add(gesture)
            overlays.add(sunOverlay)
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        mapView.onResume()
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onPause()
            mapView.onDetach()
        }
    }

    LaunchedEffect(state.place, is3D) {
        if (!is3D && centeredOn != state.place.key) {
            mapView.controller.setCenter(GeoPoint(state.place.lat, state.place.lon))
            mapLat = state.place.lat
            mapLon = state.place.lon
            centeredOn = state.place.key
            mapView.invalidate()
        }
    }

    // Suivi de la boussole : la carte tourne pour que le haut de l'écran pointe dans la direction regardée.
    if (followCompass) {
        val sensor = remember { OrientationSensor(context) }
        val declination = remember(state.place) {
            GeomagneticField(state.place.lat.toFloat(), state.place.lon.toFloat(), 0f, System.currentTimeMillis()).declination
        }
        DisposableEffect(sensor) {
            sensor.start()
            onDispose { sensor.stop() }
        }
        LaunchedEffect(sensor, declination) {
            if (!sensor.available) {
                followCompass = false
                return@LaunchedEffect
            }
            snapshotFlow { sensor.rotation.value }.collect { r ->
                r ?: return@collect
                val heading = headingOf(r, declination).toFloat()
                if (is3D) camera.azimuth = heading else mapView.mapOrientation = -heading
            }
        }
    }
    LaunchedEffect(followCompass) {
        rotationGesture.value?.isEnabled = !followCompass
    }

    Box(Modifier.fillMaxSize()) {
        if (is3D) {
            Map3DView(
                state, camera, mapStyle, exaggeration, followCompass,
                showSunPath = showSunPath,
                showMoonPath = showMoonPath,
                onPointSelected = { lat, lon -> onPoint(lat, lon) },
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            AndroidView(
                factory = { mapView },
                modifier = Modifier.fillMaxSize(),
                update = {
                    sunOverlay.state = state
                    sunOverlay.shadowHeight = shadowHeight
                    sunOverlay.showSunPath = showSunPath
                    sunOverlay.showMoonPath = showMoonPath
                    it.invalidate()
                },
            )
        }

        // Un clic hors du panneau le referme (la carte reprend la main ensuite).
        if (menuOpen) {
            Box(
                Modifier
                    .fillMaxSize()
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { menuOpen = false },
            )
        }

        Column(
            Modifier.align(Alignment.TopStart).padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            FilterChip(
                colors = mapChipColors(),
                selected = menuOpen,
                onClick = { menuOpen = !menuOpen },
                leadingIcon = { Icon(Icons.Filled.Menu, null, Modifier.size(18.dp)) },
                label = {
                    Text(
                        when {
                            is3D && camera.pov -> "3D · sur place"
                            is3D -> "3D"
                            else -> "2D"
                        }
                    )
                },
            )
            if (menuOpen) {
                Surface(
                    Modifier
                        .widthIn(max = 340.dp)
                        .heightIn(max = 520.dp),
                    shape = MaterialTheme.shapes.medium,
                    tonalElevation = 3.dp,
                    shadowElevation = 6.dp,
                ) {
                    Column(
                        Modifier.verticalScroll(rememberScrollState()).padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        MenuTitle("Vue")
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(selected = !is3D, onClick = { is3D = false }, label = { Text("2D") })
                            FilterChip(selected = is3D && !camera.pov, onClick = { is3D = true; camera.pov = false }, label = { Text("3D") })
                            FilterChip(
                                selected = is3D && camera.pov,
                                onClick = {
                                    is3D = true
                                    camera.pov = true
                                    camera.lookUp = 5f
                                    camera.fov = 60f
                                },
                                label = { Text("👁 Sur place") },
                            )
                        }
                        MenuTitle("Courses")
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(selected = showSunPath, onClick = { showSunPath = !showSunPath }, label = { Text("☀ Soleil") })
                            FilterChip(selected = showMoonPath, onClick = { showMoonPath = !showMoonPath }, label = { Text("☾ Lune") })
                        }
                        if (!is3D) {
                            MenuTitle("Ombre portée")
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                SHADOW_HEIGHTS.forEach { (h, label) ->
                                    FilterChip(selected = shadowHeight == h, onClick = { shadowHeight = h }, label = { Text(label) })
                                }
                            }
                        } else {
                            MenuTitle("Fond de carte")
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                MapStyle.entries.forEach { st ->
                                    FilterChip(selected = mapStyle == st, onClick = { mapStyle = st }, label = { Text(st.label) })
                                }
                            }
                            if (!camera.pov) {
                                MenuTitle("Relief")
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    EXAGGERATIONS.forEach { e ->
                                        FilterChip(
                                            selected = exaggeration == e,
                                            onClick = { exaggeration = e },
                                            label = { Text(if (e % 1f == 0f) "×${e.toInt()}" else "×" + e.toString().replace('.', ',')) },
                                        )
                                    }
                                }
                            }
                        }
                        MenuTitle("Aide")
                        Text(
                        if (is3D && camera.pov) buildString {
                            append("Vue depuis le lieu, à hauteur d'homme\n")
                            append("Glisser : regarder autour · Pincer : zoomer\n")
                            append("Appui long : se placer sur un autre point")
                            if (followCompass) append("\nBoussole : la vue suit votre orientation")
                        } else if (is3D) buildString {
                            append("Glisser : tourner et incliner · Pincer : zoomer\n")
                            append("Appui long : choisir le lieu\n")
                            append("Points jaunes : soleil · points blancs : lune\n")
                            append("Zones sombres : à l'ombre du relief")
                            if (followCompass) append("\nBoussole : la vue suit votre orientation")
                        } else buildString {
                            append("Appui long : choisir le lieu · 2 doigts : tourner\n")
                            append("Jaune : lever · Orange : coucher · Trait épais : soleil\n")
                            append("Tirets blancs : lune · Ombre : objet de ${formatMeters(shadowHeight)}")
                            if (followCompass) append("\nBoussole : la carte suit votre orientation")
                        },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        Column(
            Modifier.align(Alignment.TopEnd).padding(8.dp),
            horizontalAlignment = Alignment.End,
        ) {
            CompassButton(
                orientation = if (is3D) -camera.azimuth else orientation,
                following = followCompass,
                onClick = {
                    val rotated = if (is3D) abs(wrap180(camera.azimuth.toDouble())) > 0.5 else abs(orientation) > 0.5f
                    when {
                        followCompass -> {
                            followCompass = false
                            camera.azimuth = 0f
                            mapView.mapOrientation = 0f
                        }
                        rotated -> {
                            camera.azimuth = 0f
                            mapView.mapOrientation = 0f
                        }
                        else -> followCompass = true
                    }
                    mapView.invalidate()
                },
            )
        }

        if (!is3D) {
            Text(
                "© OpenStreetMap",
                Modifier.align(Alignment.BottomEnd).padding(4.dp),
                style = MaterialTheme.typography.labelSmall,
            )
        }
    }
}

private val EXAGGERATIONS = listOf(1f, 1.5f, 2f)

@Composable
private fun MenuTitle(text: String) {
    Text(
        text,
        Modifier.padding(top = 6.dp),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
    )
}

/** Boutons posés sur la carte : fond opaque pour rester lisibles sur un fond clair. */
@Composable
private fun mapChipColors() = FilterChipDefaults.filterChipColors(
    containerColor = MaterialTheme.colorScheme.surface,
)

/** Rose des vents : l'aiguille rouge pointe vers le nord de la carte. */
@Composable
private fun CompassButton(orientation: Float, following: Boolean, onClick: () -> Unit) {
    Surface(
        shape = CircleShape,
        tonalElevation = 4.dp,
        shadowElevation = 4.dp,
        color = if (following) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        modifier = Modifier.size(52.dp).clickable(onClick = onClick),
    ) {
        val ring = MaterialTheme.colorScheme.onSurfaceVariant
        ComposeCanvas(Modifier.padding(6.dp).fillMaxSize().rotate(orientation)) {
            val c = center
            val r = size.minDimension / 2
            drawCircle(ring.copy(alpha = 0.4f), r, c, style = Stroke(width = 2f))
            val north = androidx.compose.ui.graphics.Path().apply {
                moveTo(c.x, c.y - r * 0.9f)
                lineTo(c.x + r * 0.28f, c.y)
                lineTo(c.x - r * 0.28f, c.y)
                close()
            }
            val south = androidx.compose.ui.graphics.Path().apply {
                moveTo(c.x, c.y + r * 0.9f)
                lineTo(c.x + r * 0.28f, c.y)
                lineTo(c.x - r * 0.28f, c.y)
                close()
            }
            drawPath(north, Color(0xFFD32F2F))
            drawPath(south, ring)
            drawCircle(Color.White, r * 0.1f, c)
            drawLine(ring, Offset(c.x - r, c.y), Offset(c.x - r * 0.75f, c.y), strokeWidth = 2f)
            drawLine(ring, Offset(c.x + r * 0.75f, c.y), Offset(c.x + r, c.y), strokeWidth = 2f)
        }
    }
}

private fun formatMeters(m: Double): String =
    if (m >= 1000) "%.1f km".format(m / 1000).replace('.', ',')
    else if (m < 10 && m != m.toInt().toDouble()) "%.1f m".format(m).replace('.', ',')
    else "${m.toInt()} m"

private class SunOverlay(private val onOrientation: (Float) -> Unit) : Overlay() {
    var state: AppState? = null
    var shadowHeight: Double = 0.0
    var showSunPath = true
    var showMoonPath = true

    private var lastOrientation = Float.NaN
    private val point = Point()
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
        color = 0x99FFFFFF.toInt()
        pathEffect = DashPathEffect(floatArrayOf(10f, 8f), 0f)
    }
    private val ringShadow = Paint(ring).apply { color = 0x55000000; strokeWidth = 5f }
    private val pathPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 7f
        strokeCap = Paint.Cap.ROUND
        color = SunColors.Sun.toArgb()
    }
    private val moonPathPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 9f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = SunColors.Moon.toArgb()
        pathEffect = DashPathEffect(floatArrayOf(18f, 10f), 0f)
    }
    private val moonHaloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 13f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = 0x66000000
    }
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 6f
        strokeCap = Paint.Cap.ROUND
    }
    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = SunColors.Shadow.toArgb()
        alpha = 140
    }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f
        color = 0xCCFFFFFF.toInt()
    }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF202020.toInt()
        textSize = 30f
        isFakeBoldText = true
        setShadowLayer(4f, 0f, 0f, 0xFFFFFFFF.toInt())
    }

    override fun draw(canvas: Canvas, mapView: MapView, shadow: Boolean) {
        if (shadow) return
        val orientation = mapView.mapOrientation
        if (orientation != lastOrientation) {
            lastOrientation = orientation
            onOrientation(orientation)
        }
        val s = state ?: return
        val projection = mapView.projection
        projection.toPixels(GeoPoint(s.place.lat, s.place.lon), point)
        val cx = point.x.toFloat()
        val cy = point.y.toFloat()
        val radius = min(mapView.width, mapView.height) * 0.38f

        fun at(azimuth: Double, r: Float): Pair<Float, Float> {
            val a = Math.toRadians(azimuth)
            return (cx + sin(a).toFloat() * r) to (cy - cos(a).toFloat() * r)
        }

        // Le canevas tourne avec la carte : on redresse les textes pour qu'ils restent lisibles.
        fun label(str: String, x: Float, y: Float) {
            canvas.save()
            canvas.rotate(-orientation, x, y)
            canvas.drawText(str, x + 8f, y - 8f, text)
            canvas.restore()
        }

        // Cercle de l'horizon (hauteur 0°) et cercle à 45°.
        canvas.drawCircle(cx, cy, radius, ringShadow)
        canvas.drawCircle(cx, cy, radius, ring)
        canvas.drawCircle(cx, cy, radius / 2, ring)

        drawShadow(canvas, s, projection, cx, cy, ::label)

        // Trajectoire de la lune : un chemin continu par tronçon de même visibilité,
        // pour que les tirets ne recommencent pas à chaque segment.
        val moonRuns = mutableListOf<Pair<Path, Boolean>>()
        val moonDots = mutableListOf<Pair<Float, Float>>()
        var run: Path? = null
        var runVisible = false
        var last: Pair<Float, Float>? = null
        for (p in if (showMoonPath) s.moonPath else emptyList()) {
            val el = p.position.apparentElevation
            if (el < 0) {
                run = null
                last = null
                continue
            }
            val cur = at(p.position.azimuth, radius * (1 - el / 90.0).toFloat())
            val visible = s.isVisible(p.position)
            if (run == null || visible != runVisible) {
                val from = last ?: cur
                run = Path().apply { moveTo(from.first, from.second) }
                runVisible = visible
                moonRuns += run to visible
            }
            run.lineTo(cur.first, cur.second)
            last = cur
            if (p.time.atZone(s.zone).minute == 0) moonDots += cur
        }
        for ((path, _) in moonRuns) canvas.drawPath(path, moonHaloPaint)
        for ((path, visible) in moonRuns) {
            moonPathPaint.alpha = if (visible) 255 else 120
            canvas.drawPath(path, moonPathPaint)
        }
        fill.color = SunColors.Moon.toArgb()
        for (d in moonDots) {
            canvas.drawCircle(d.first, d.second, 7f, moonHaloPaint)
            canvas.drawCircle(d.first, d.second, 5f, fill)
        }

        // Trajectoire du soleil, en projection polaire : centre = zénith, bord = horizon.
        var prev: Pair<Float, Float>? = null
        for (p in if (showSunPath) s.dayPath else emptyList()) {
            val el = p.position.apparentElevation
            if (el < 0) {
                prev = null
                continue
            }
            val cur = at(p.position.azimuth, radius * (1 - el / 90.0).toFloat())
            pathPaint.alpha = if (s.isVisible(p.position)) 255 else 90
            prev?.let { canvas.drawLine(it.first, it.second, cur.first, cur.second, pathPaint) }
            prev = cur
            val local = p.time.atZone(s.zone)
            if (local.minute == 0) {
                fill.color = 0xFFFFFFFF.toInt()
                canvas.drawCircle(cur.first, cur.second, 6f, fill)
                label("${local.hour}h", cur.first, cur.second)
            }
        }

        fun ray(azimuth: Double, color: Int, width: Float, length: Float = 1.15f) {
            val end = at(azimuth, radius * length)
            linePaint.color = color
            linePaint.strokeWidth = width
            canvas.drawLine(cx, cy, end.first, end.second, linePaint)
        }
        fun sunRay(time: Instant?, color: Int) {
            time ?: return
            ray(SolarPosition.compute(time.toEpochMilli(), s.place.lat, s.place.lon).azimuth, color, 6f)
        }
        val e = s.events
        sunRay(e?.terrainSunrise, SunColors.Sunrise.toArgb())
        sunRay(e?.terrainSunset, SunColors.Sunset.toArgb())

        // Lune à l'heure choisie.
        val moon = s.moon
        if (moon.apparentElevation + moon.semiDiameter > 0) {
            val visible = s.isVisible(moon.horizontal)
            ray(moon.azimuth, SunColors.MoonPath.copy(alpha = if (visible) 0.9f else 0.4f).toArgb(), 4f, 1.05f)
            val pos = at(moon.azimuth, radius * (1 - moon.apparentElevation.coerceAtLeast(0.0) / 90.0).toFloat())
            val r = 16f
            fill.color = SunColors.MoonDark.copy(alpha = if (visible) 0.95f else 0.5f).toArgb()
            canvas.drawCircle(pos.first, pos.second, r, fill)
            // Le croissant est dessiné dans le repère de l'écran, pas de la carte.
            canvas.save()
            canvas.rotate(-orientation, pos.first, pos.second)
            fill.color = SunColors.Moon.copy(alpha = if (visible) 1f else 0.5f).toArgb()
            canvas.drawPath(moonLitPath(pos.first, pos.second, r, moon, s.place.lat < 0), fill)
            canvas.restore()
            canvas.drawCircle(pos.first, pos.second, r, stroke)
        }

        // Soleil à l'heure choisie.
        val sun = s.sun
        if (sun.apparentElevation > -0.833) {
            val visible = s.isVisible(sun)
            val color = (if (visible) SunColors.Sun else SunColors.SunHidden).toArgb()
            ray(sun.azimuth, color, 10f)
            val pos = at(sun.azimuth, radius * (1 - sun.apparentElevation.coerceAtLeast(0.0) / 90.0).toFloat())
            fill.color = color
            canvas.drawCircle(pos.first, pos.second, 18f, fill)
        }

        // Point du lieu.
        fill.color = 0xFFD84315.toInt()
        canvas.drawCircle(cx, cy, 10f, fill)
        fill.color = 0xFFFFFFFF.toInt()
        canvas.drawCircle(cx, cy, 4f, fill)
    }

    /**
     * Ombre portée, à l'échelle de la carte, d'un objet vertical de hauteur [shadowHeight] placé au lieu choisi :
     * longueur = hauteur / tan(hauteur du soleil), direction opposée au soleil.
     */
    private fun drawShadow(
        canvas: Canvas,
        s: AppState,
        projection: org.osmdroid.views.Projection,
        cx: Float,
        cy: Float,
        label: (String, Float, Float) -> Unit,
    ) {
        if (shadowHeight <= 0) return
        val sun = s.sun
        if (sun.apparentElevation <= 0) return
        if (!s.isVisible(sun)) {
            label("À l'ombre du relief", cx + 6f, cy + 40f)
            return
        }
        val length = (shadowHeight / tan(Math.toRadians(sun.apparentElevation))).coerceAtMost(shadowHeight * 60)
        val tip = GeoPoint(s.place.lat, s.place.lon).destinationPoint(length, (sun.azimuth + 180) % 360)
        val tipPx = Point()
        projection.toPixels(tip, tipPx)
        val dx = tipPx.x - cx
        val dy = tipPx.y - cy
        val len = hypot(dx, dy)
        if (len < 1f) return
        // Bande légèrement effilée, perpendiculaire au rayon.
        val nx = -dy / len
        val ny = dx / len
        val base = 9f
        val end = 5f
        val path = Path().apply {
            moveTo(cx + nx * base, cy + ny * base)
            lineTo(tipPx.x + nx * end, tipPx.y + ny * end)
            lineTo(tipPx.x - nx * end, tipPx.y - ny * end)
            lineTo(cx - nx * base, cy - ny * base)
            close()
        }
        canvas.drawPath(path, shadowPaint)
        if (len > 40f) label(formatMeters(length), tipPx.x.toFloat(), tipPx.y.toFloat())
    }
}
