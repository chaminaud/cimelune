package com.solarsearch.core.export

import java.time.Instant
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

data class GpxWaypoint(
    val lat: Double,
    val lon: Double,
    val name: String,
    val elevation: Double? = null,
    val description: String? = null,
)

/** Trace simple (une polyligne), par exemple une direction de lever ou de coucher. */
data class GpxTrack(val name: String, val points: List<Pair<Double, Double>>, val description: String? = null)

/** Écriture d'un fichier GPX 1.1 lisible par IGNrando, OsmAnd, Organic Maps, Google My Maps… */
object Gpx {

    fun write(
        waypoints: List<GpxWaypoint>,
        tracks: List<GpxTrack> = emptyList(),
        name: String? = null,
        time: Instant? = null,
        creator: String = "SolarSearch",
    ): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8"?>""").append('\n')
        append("""<gpx version="1.1" creator="${esc(creator)}" xmlns="http://www.topografix.com/GPX/1/1">""").append('\n')
        if (name != null || time != null) {
            append("  <metadata>\n")
            name?.let { append("    <name>${esc(it)}</name>\n") }
            time?.let { append("    <time>${DateTimeFormatter.ISO_INSTANT.format(it)}</time>\n") }
            append("  </metadata>\n")
        }
        for (w in waypoints) {
            append("""  <wpt lat="${coord(w.lat)}" lon="${coord(w.lon)}">""").append('\n')
            w.elevation?.let { append("    <ele>${"%.1f".format(Locale.ROOT, it)}</ele>\n") }
            append("    <name>${esc(w.name)}</name>\n")
            w.description?.let { append("    <desc>${esc(it)}</desc>\n") }
            append("  </wpt>\n")
        }
        for (t in tracks) {
            append("  <trk>\n")
            append("    <name>${esc(t.name)}</name>\n")
            t.description?.let { append("    <desc>${esc(it)}</desc>\n") }
            append("    <trkseg>\n")
            for ((lat, lon) in t.points) {
                append("""      <trkpt lat="${coord(lat)}" lon="${coord(lon)}"/>""").append('\n')
            }
            append("    </trkseg>\n")
            append("  </trk>\n")
        }
        append("</gpx>\n")
    }

    /** Point atteint en partant de ([lat], [lon]) dans la direction [bearing] (degrés) sur [distanceM] mètres. */
    fun destination(lat: Double, lon: Double, bearing: Double, distanceM: Double): Pair<Double, Double> {
        val d = distanceM / EARTH_RADIUS_M
        val b = bearing * PI / 180
        val p1 = lat * PI / 180
        val l1 = lon * PI / 180
        val p2 = asin(sin(p1) * cos(d) + cos(p1) * sin(d) * cos(b))
        val l2 = l1 + atan2(sin(b) * sin(d) * cos(p1), cos(d) - sin(p1) * sin(p2))
        return p2 * 180 / PI to ((l2 * 180 / PI + 540) % 360 - 180)
    }

    private const val EARTH_RADIUS_M = 6_371_008.8

    private fun coord(v: Double) = "%.7f".format(Locale.ROOT, v)

    private fun esc(s: String) = s
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")
}
