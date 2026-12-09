package com.solarsearch.ui.common

import android.text.format.DateFormat
import com.solarsearch.core.astro.TimeRange
import com.solarsearch.core.astro.normalizeDegrees
import java.text.NumberFormat
import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/*
 * Mise en forme selon la langue de l'application (Locale.getDefault(), que le choix de langue met à jour) :
 * heures (12 h en anglais américain), dates, nombres et points cardinaux.
 */

private fun locale(): Locale = Locale.getDefault()

/** Valeur recalculée seulement quand la langue change. */
private class PerLocale<T>(private val make: (Locale) -> T) {
    @Volatile private var cache: Pair<Locale, T>? = null
    fun get(): T {
        val l = locale()
        cache?.let { if (it.first == l) return it.second }
        return make(l).also { cache = l to it }
    }
}

private val TIME = PerLocale { DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(it) }
private val USES_12H = PerLocale { DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(it).format(LocalTime.of(13, 0)).contains("13").not() }
private val DATE_LONG = PerLocale { DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(it, "EEEdMMMyyyy"), it) }
private val DATE_SHORT = PerLocale { DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(it, "EEEdMMM"), it) }
private val DAY_LONG = PerLocale { DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(it, "EEEEdMMMM"), it) }
private val DAY_OF_MONTH = PerLocale { DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(it, "EEEd"), it) }
private val MONTH_YEAR = PerLocale { DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(it, "MMMMyyyy"), it) }

/** « mer. 9 déc. 2026 », « Wed, Dec 9, 2026 »… */
fun dateLong(): DateTimeFormatter = DATE_LONG.get()
fun dateShort(): DateTimeFormatter = DATE_SHORT.get()
/** « mercredi 9 décembre », « Wednesday, December 9 »… */
fun dayLong(): DateTimeFormatter = DAY_LONG.get()
fun dayOfMonth(): DateTimeFormatter = DAY_OF_MONTH.get()
fun monthYear(): DateTimeFormatter = MONTH_YEAR.get()

fun LocalTime.hm(): String = format(TIME.get())

fun Instant?.hm(zone: ZoneId): String = this?.atZone(zone)?.toLocalTime()?.hm() ?: "—"

fun TimeRange?.hm(zone: ZoneId): String = this?.let { "${it.start.hm(zone)} – ${it.end.hm(zone)}" } ?: "—"

fun Duration.hoursMinutes(): String =
    if (locale().language == "en") "%dh %02dm".format(toHours(), toMinutes() % 60)
    else "%d h %02d".format(toHours(), toMinutes() % 60)

fun minuteLabel(minute: Int): String = LocalTime.of(minute / 60, minute % 60).hm()

/** Repère horaire court sur les courses : « 14h », « 14:00 », « 2 PM », « 14 Uhr ». */
fun hourMark(hour: Int): String {
    val l = locale()
    return when {
        USES_12H.get() -> "${(hour + 11) % 12 + 1} ${if (hour < 12) "AM" else "PM"}"
        l.language == "en" -> "%d:00".format(hour)
        l.language == "de" -> "$hour Uhr"
        else -> "${hour}h"
    }
}

private val CARDINALS_EN = listOf("N", "NNE", "NE", "ENE", "E", "ESE", "SE", "SSE", "S", "SSW", "SW", "WSW", "W", "WNW", "NW", "NNW")
private val CARDINALS_FR = listOf("N", "NNE", "NE", "ENE", "E", "ESE", "SE", "SSE", "S", "SSO", "SO", "OSO", "O", "ONO", "NO", "NNO")
private val CARDINALS_DE = listOf("N", "NNO", "NO", "ONO", "O", "OSO", "SO", "SSO", "S", "SSW", "SW", "WSW", "W", "WNW", "NW", "NNW")

fun cardinal(azimuth: Double): String {
    val names = when (locale().language) {
        "fr", "es" -> CARDINALS_FR
        "de" -> CARDINALS_DE
        else -> CARDINALS_EN
    }
    return names[((normalizeDegrees(azimuth) + 11.25) / 22.5).toInt() % 16]
}

fun degrees(value: Double, decimals: Int = 1): String = "%.${decimals}f°".format(locale(), value)

/** Nombre décimal selon la langue : « 1,5 » ou « 1.5 ». */
fun decimal(value: Double, decimals: Int = 1): String = "%.${decimals}f".format(locale(), value)

/** Entier avec séparateur de milliers : « 362 500 », « 362,500 », « 362.500 ». */
fun integer(value: Int): String = NumberFormat.getIntegerInstance(locale()).format(value)

/** Pourcentage : « 34 % » (français, espagnol, allemand) ou « 34% » (anglais). */
fun percent(value: Int): String = if (locale().language == "en") "$value%" else "$value %"

/** Distance : « 850 m », « 10,2 km ». */
fun distance(meters: Double): String =
    if (meters >= 1000) "${decimal(meters / 1000)} km"
    else if (meters < 10 && meters != meters.toInt().toDouble()) "${decimal(meters)} m"
    else "${meters.toInt()} m"

/** Écart angulaire signé dans [-180, 180). */
fun wrap180(value: Double): Double = normalizeDegrees(value + 180.0) - 180.0
