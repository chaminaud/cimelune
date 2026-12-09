package com.solarsearch.core.weather

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.abs

/** Couverture nuageuse (%) à une altitude (m) donnée par un niveau de pression. */
data class CloudLevel(val heightM: Double, val cover: Double)

/** Prévision horaire au lieu. */
data class WeatherHour(
    val time: Instant,
    /** Code temps présent OMM (0 = ciel clair, 45 = brouillard…). */
    val code: Int,
    val cloudCover: Double,
    val cloudLow: Double,
    val visibilityM: Double?,
    val temperature: Double?,
    val dewPoint: Double?,
    /** Niveaux de pression, du plus bas au plus haut. */
    val levels: List<CloudLevel> = emptyList(),
)

/** Couche nuageuse épaisse, entre deux altitudes (m). */
data class CloudLayer(val bottomM: Double, val topM: Double, val cover: Double)

enum class FogKind(val label: String) {
    /** Le lieu est dans le brouillard (ou dans la couche nuageuse basse). */
    FOG("Brouillard"),
    /** Une couche nuageuse s'étend sous le lieu : mer de nuages vue d'en haut. */
    SEA_OF_CLOUDS("Mer de nuages"),
}

data class FogInfo(val kind: FogKind, val layer: CloudLayer?, val visibilityM: Double?)

/** Matin de brouillard ou de mer de nuages, pour le calendrier. */
data class WeatherEvent(val date: LocalDate, val kind: FogKind, val time: Instant, val layer: CloudLayer?) {
    val id: String get() = "${kind.name}-$date"
}

object WeatherAnalysis {

    /** Couverture à partir de laquelle un niveau est considéré comme nuageux. */
    const val CLOUDY = 60.0

    /**
     * Couches nuageuses basses (base sous 3 000 m), du bas vers le haut.
     * Les niveaux sous [groundM] (point le plus bas du relief alentour) sont sous terre : ignorés.
     */
    fun layers(levels: List<CloudLevel>, groundM: Double? = null): List<CloudLayer> {
        val sorted = levels
            .filter { !it.heightM.isNaN() && !it.cover.isNaN() && (groundM == null || it.heightM >= groundM) }
            .sortedBy { it.heightM }
        val out = mutableListOf<CloudLayer>()
        var i = 0
        while (i < sorted.size) {
            if (sorted[i].cover < CLOUDY) { i++; continue }
            var j = i
            while (j + 1 < sorted.size && sorted[j + 1].cover >= CLOUDY) j++
            // Limites à mi-chemin des niveaux voisins non nuageux.
            val bottom = if (i > 0) (sorted[i - 1].heightM + sorted[i].heightM) / 2 else sorted[i].heightM
            val top = if (j + 1 < sorted.size) (sorted[j].heightM + sorted[j + 1].heightM) / 2 else sorted[j].heightM
            val cover = sorted.subList(i, j + 1).map { it.cover }.average()
            if (bottom < 3_000) out += CloudLayer(bottom, top, cover)
            i = j + 1
        }
        return out
    }

    /**
     * Brouillard au lieu (code OMM, visibilité < 1 km, ou lieu pris dans une couche basse),
     * ou mer de nuages (couche épaisse dont le sommet est sous le lieu). [elevationM] : altitude du lieu ;
     * [groundM] : point le plus bas du relief alentour (fond de vallée).
     */
    fun fog(hour: WeatherHour, elevationM: Double?, groundM: Double? = null): FogInfo? {
        val layers = layers(hour.levels, groundM)
        val inside = elevationM?.let { e -> layers.firstOrNull { e in it.bottomM..it.topM } }
        val coded = hour.code == 45 || hour.code == 48
        val lowVisibility = hour.visibilityM != null && hour.visibilityM < 1_000
        if (coded || lowVisibility || inside != null) {
            return FogInfo(FogKind.FOG, inside ?: layers.firstOrNull(), hour.visibilityM)
        }
        if (elevationM != null) {
            val below = layers.lastOrNull { it.topM < elevationM - 30 && it.cover >= 70 }
            if (below != null) return FogInfo(FogKind.SEA_OF_CLOUDS, below, hour.visibilityM)
        }
        return null
    }

    /** Prévision la plus proche de [time] (à 90 min près). */
    fun at(hours: List<WeatherHour>, time: Instant): WeatherHour? =
        hours.minByOrNull { abs(it.time.epochSecond - time.epochSecond) }
            ?.takeIf { abs(it.time.epochSecond - time.epochSecond) <= 90 * 60 }

    /**
     * Matins remarquables : brouillard ou mer de nuages entre 6 h et 10 h (heure du lieu),
     * au moins deux heures sur les cinq. La mer de nuages l'emporte si les deux se présentent.
     */
    fun mornings(hours: List<WeatherHour>, elevationM: Double?, zone: ZoneId, groundM: Double? = null): List<WeatherEvent> =
        hours.groupBy { it.time.atZone(zone).toLocalDate() }.mapNotNull { (date, list) ->
            val morning = list.filter { it.time.atZone(zone).hour in 6..10 }
            val found = morning.mapNotNull { h -> fog(h, elevationM, groundM)?.let { h to it } }
            if (found.size < 2) return@mapNotNull null
            val sea = found.filter { it.second.kind == FogKind.SEA_OF_CLOUDS }
            val pick = if (sea.size >= 2) sea else found.filter { it.second.kind == FogKind.FOG }.ifEmpty { return@mapNotNull null }
            WeatherEvent(date, pick.first().second.kind, pick.first().first.time, pick.first().second.layer)
        }.sortedBy { it.date }

    /** Libellé français d'un code temps présent OMM. */
    fun describe(code: Int): String = when (code) {
        0 -> "Ciel clair"
        1 -> "Plutôt dégagé"
        2 -> "Partiellement nuageux"
        3 -> "Couvert"
        45 -> "Brouillard"
        48 -> "Brouillard givrant"
        51, 53, 55 -> "Bruine"
        56, 57 -> "Bruine verglaçante"
        61 -> "Pluie faible"
        63 -> "Pluie"
        65 -> "Forte pluie"
        66, 67 -> "Pluie verglaçante"
        71, 73, 75 -> "Neige"
        77 -> "Grains de neige"
        80, 81, 82 -> "Averses"
        85, 86 -> "Averses de neige"
        95 -> "Orage"
        96, 99 -> "Orage avec grêle"
        else -> "—"
    }

    fun symbol(code: Int): String = when (code) {
        0 -> "☀"
        1, 2 -> "⛅"
        3 -> "☁"
        45, 48 -> "🌫"
        in 51..67, in 80..82 -> "🌧"
        in 71..77, 85, 86 -> "❄"
        in 95..99 -> "⛈"
        else -> "·"
    }
}
