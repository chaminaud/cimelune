package com.solarsearch.data

import com.solarsearch.ui.common.percent
import com.solarsearch.ui.common.res
import com.solarsearch.R
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.solarsearch.core.astro.LunarPosition
import com.solarsearch.core.astro.SolarPosition
import com.solarsearch.core.export.Gpx
import com.solarsearch.core.export.GpxTrack
import com.solarsearch.core.export.GpxWaypoint
import com.solarsearch.ui.AppState
import com.solarsearch.ui.common.cardinal
import com.solarsearch.ui.common.degrees
import com.solarsearch.ui.common.hm
import java.io.File
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Export du lieu choisi : fichier GPX, applications de cartographie, presse-papiers. */
object PlaceExport {

    private const val DIRECTION_LENGTH_M = 3_000.0
    const val GPX_MIME = "application/gpx+xml"

    /**
     * GPX avec le point (nom, altitude, éphémérides du jour en description) et des traces de 3 km
     * dans les directions du lever et du coucher réels, du soleil et de la lune à l'heure choisie.
     */
    fun gpx(context: Context, state: AppState): String {
        fun str(id: Int, vararg args: Any) = context.getString(id, *args)
        val p = state.place
        val zone = state.zone
        val e = state.events
        val m = state.moonDay
        val sun = state.sun
        val moon = state.moon

        val desc = buildString {
            append("${state.date.format(DateTimeFormatter.ISO_LOCAL_DATE)} (${zone.id})\n")
            if (e != null) {
                append(str(R.string.gpx_event_line, str(R.string.sunrise), e.sunrise.hm(zone), e.terrainSunrise.hm(zone)) + "\n")
                append(str(R.string.gpx_event_line, str(R.string.sunset), e.sunset.hm(zone), e.terrainSunset.hm(zone)) + "\n")
                append(str(R.string.gpx_noon_line, e.solarNoon.hm(zone), degrees(e.noonElevation)) + "\n")
            }
            if (m != null) {
                append(str(R.string.gpx_event_line, str(R.string.moonrise), m.moonrise.hm(zone), m.terrainMoonrise.hm(zone)) + "\n")
                append(str(R.string.gpx_event_line, str(R.string.moonset), m.moonset.hm(zone), m.terrainMoonset.hm(zone)) + "\n")
            }
            append(
                str(
                    R.string.gpx_now_line,
                    state.dateTime.toLocalTime().hm(),
                    "${degrees(sun.azimuth, 0)} ${cardinal(sun.azimuth)}",
                    degrees(sun.apparentElevation),
                    "${str(moon.phase.res).lowercase()} ${percent((moon.illumination * 100).toInt())}",
                    "${degrees(moon.azimuth, 0)} ${cardinal(moon.azimuth)}",
                    degrees(moon.apparentElevation),
                )
            )
        }

        val tracks = buildList {
            fun direction(name: String, azimuth: Double) {
                add(
                    GpxTrack(
                        name = "$name (${degrees(azimuth, 0)} ${cardinal(azimuth)})",
                        points = listOf(p.lat to p.lon, Gpx.destination(p.lat, p.lon, azimuth, DIRECTION_LENGTH_M)),
                    )
                )
            }
            fun sunAt(t: Instant?) = t?.let { SolarPosition.compute(it.toEpochMilli(), p.lat, p.lon).azimuth }
            fun moonAt(t: Instant?) = t?.let { LunarPosition.compute(it.toEpochMilli(), p.lat, p.lon).azimuth }
            e?.terrainSunrise?.let { direction("${str(R.string.sunrise)} ${it.hm(zone)}", sunAt(it)!!) }
            e?.terrainSunset?.let { direction("${str(R.string.sunset)} ${it.hm(zone)}", sunAt(it)!!) }
            if (sun.apparentElevation > -0.833) direction("${str(R.string.body_sun)} ${state.dateTime.toLocalTime().hm()}", sun.azimuth)
            m?.terrainMoonrise?.let { direction("${str(R.string.moonrise)} ${it.hm(zone)}", moonAt(it)!!) }
            m?.terrainMoonset?.let { direction("${str(R.string.moonset)} ${it.hm(zone)}", moonAt(it)!!) }
        }

        return Gpx.write(
            waypoints = listOf(
                GpxWaypoint(p.lat, p.lon, displayName(state), state.horizon?.observerElevation, desc)
            ),
            tracks = tracks,
            name = "Cimélune – ${displayName(state)}",
            time = Instant.now(),
        )
    }

    fun fileName(state: AppState): String {
        val base = displayName(state).substringBefore(',').trim()
            .replace(Regex("[^\\p{L}\\p{N}]+"), "_").trim('_').ifEmpty { "place" }.take(40)
        return "${base}_${state.date}.gpx"
    }

    /** Partage le GPX : IGNrando, OsmAnd, Organic Maps, Drive, e-mail… */
    fun shareGpx(context: Context, state: AppState) {
        val dir = File(context.cacheDir, "export").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val file = File(dir, fileName(state))
        file.writeText(gpx(context, state))
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = GPX_MIME
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, file.nameWithoutExtension)
            clipData = ClipData.newRawUri(file.name, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, context.getString(R.string.share_gpx_chooser)))
    }

    /** Écrit le GPX dans un document choisi par l'utilisateur. */
    fun writeGpx(context: Context, uri: Uri, state: AppState) {
        context.contentResolver.openOutputStream(uri)?.use { it.write(gpx(context, state).toByteArray()) }
    }

    /** Ouvre le point dans n'importe quelle application qui gère les liens geo: (OsmAnd, Organic Maps, Google Maps…). */
    fun openGeo(context: Context, state: AppState): Boolean {
        val p = state.place
        val ll = "${coord(p.lat)},${coord(p.lon)}"
        val label = Uri.encode(displayName(state))
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:$ll?q=$ll($label)"))
        return start(context, Intent.createChooser(intent, context.getString(R.string.open_with)))
    }

    fun openGoogleMaps(context: Context, state: AppState): Boolean {
        val p = state.place
        val url = "https://www.google.com/maps/search/?api=1&query=${coord(p.lat)},${coord(p.lon)}"
        return start(context, Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }

    /** Géoportail (IGN), carte Plan IGN centrée sur le point. */
    fun openGeoportail(context: Context, state: AppState): Boolean {
        val p = state.place
        val url = "https://www.geoportail.gouv.fr/carte?c=${coord(p.lon)},${coord(p.lat)}&z=16" +
            "&l0=GEOGRAPHICALGRIDSYSTEMS.MAPS::GEOPORTAIL:OGC:WMTS(1)&permalink=yes"
        return start(context, Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }

    fun copyCoordinates(context: Context, state: AppState) {
        val p = state.place
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(context.getString(R.string.coords), "${coord(p.lat)}, ${coord(p.lon)}"))
    }

    private fun displayName(state: AppState) =
        state.place.name.ifEmpty { "${coord(state.place.lat)}, ${coord(state.place.lon)}" }

    private fun coord(v: Double) = "%.6f".format(Locale.ROOT, v)

    private fun start(context: Context, intent: Intent): Boolean = try {
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    }
}
