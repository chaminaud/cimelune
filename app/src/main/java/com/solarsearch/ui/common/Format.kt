package com.solarsearch.ui.common

import com.solarsearch.core.astro.TimeRange
import com.solarsearch.core.astro.normalizeDegrees
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val HM = DateTimeFormatter.ofPattern("HH:mm")
val DATE_LONG: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE d MMM yyyy", Locale.FRENCH)
val DATE_SHORT: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE d MMM", Locale.FRENCH)

fun Instant?.hm(zone: ZoneId): String = this?.atZone(zone)?.format(HM) ?: "—"

fun TimeRange?.hm(zone: ZoneId): String = this?.let { "${it.start.hm(zone)} – ${it.end.hm(zone)}" } ?: "—"

fun Duration.hoursMinutes(): String = "%d h %02d".format(toHours(), toMinutes() % 60)

fun minuteLabel(minute: Int): String = "%02d:%02d".format(minute / 60, minute % 60)

private val CARDINALS = listOf("N", "NNE", "NE", "ENE", "E", "ESE", "SE", "SSE", "S", "SSO", "SO", "OSO", "O", "ONO", "NO", "NNO")

fun cardinal(azimuth: Double): String = CARDINALS[((normalizeDegrees(azimuth) + 11.25) / 22.5).toInt() % 16]

fun degrees(value: Double, decimals: Int = 1): String = "%.${decimals}f°".format(Locale.FRENCH, value)

/** Écart angulaire signé dans [-180, 180). */
fun wrap180(value: Double): Double = normalizeDegrees(value + 180.0) - 180.0
