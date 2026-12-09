package com.solarsearch.ui.table

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.solarsearch.core.astro.DayEvents
import com.solarsearch.core.astro.DayKind
import com.solarsearch.core.astro.LunarPosition
import com.solarsearch.core.astro.SolarPosition
import com.solarsearch.core.weather.WeatherAnalysis
import com.solarsearch.ui.AppState
import com.solarsearch.ui.common.DATE_SHORT
import com.solarsearch.ui.common.cardinal
import com.solarsearch.ui.common.degrees
import com.solarsearch.ui.common.hm
import com.solarsearch.ui.common.hoursMinutes
import java.time.Instant

@Composable
fun TableScreen(state: AppState) {
    val e = state.events
    if (e == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    val zone = state.zone
    fun az(t: Instant?): String = t?.let {
        val p = SolarPosition.compute(it.toEpochMilli(), state.place.lat, state.place.lon)
        "${degrees(p.azimuth, 0)} ${cardinal(p.azimuth)}"
    } ?: ""
    fun moonAz(t: Instant?): String = t?.let {
        val p = LunarPosition.compute(it.toEpochMilli(), state.place.lat, state.place.lon)
        "${degrees(p.azimuth, 0)} ${cardinal(p.azimuth)}"
    } ?: ""

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Section("Soleil") {
                Header("", "Théorique", "Avec relief")
                Row3("Lever", e.sunrise.hm(zone), e.terrainSunrise.hm(zone))
                Row3("", az(e.sunrise), az(e.terrainSunrise), small = true)
                Row3("Coucher", e.sunset.hm(zone), e.terrainSunset.hm(zone))
                Row3("", az(e.sunset), az(e.terrainSunset), small = true)
                Row3("Durée", e.daylight.hoursMinutes(), e.sunshine.hoursMinutes())
                when (e.kind) {
                    DayKind.POLAR_DAY -> Note("Jour polaire : le soleil ne se couche pas.")
                    DayKind.POLAR_NIGHT -> Note("Nuit polaire : le soleil ne se lève pas.")
                    DayKind.NORMAL -> Unit
                }
                if (state.horizon == null) Note("Relief pas encore chargé : la colonne « avec relief » suppose un horizon plat.")
            }
        }
        item {
            Section("Midi solaire") {
                Row2("Heure", e.solarNoon.hm(zone))
                Row2("Hauteur maximale", degrees(e.noonElevation))
                Row2("Azimut", "${degrees(e.noonAzimuth)} ${cardinal(e.noonAzimuth)}")
            }
        }
        state.moonDay?.let { m ->
            item {
                Section("Lune") {
                    val now = state.moon
                    Row2("Phase", "${now.phase.symbol} ${now.phase.label}")
                    Row2("Éclairée", "${(now.illumination * 100).toInt()} %")
                    Row2("À ${state.dateTime.toLocalTime()}", "${degrees(now.azimuth, 0)} ${cardinal(now.azimuth)} · ${degrees(now.apparentElevation)}")
                    Header("", "Théorique", "Avec relief")
                    Row3("Lever", m.moonrise.hm(zone), m.terrainMoonrise.hm(zone))
                    Row3("", moonAz(m.moonrise), moonAz(m.terrainMoonrise), small = true)
                    Row3("Coucher", m.moonset.hm(zone), m.terrainMoonset.hm(zone))
                    Row3("", moonAz(m.moonset), moonAz(m.terrainMoonset), small = true)
                    Row2("Culmination", "${m.transit.hm(zone)} · ${degrees(m.transitElevation)}")
                    Row2("Distance", "%,d km".format(now.distanceKm.toInt()).replace(',', ' '))
                    if (m.moonrise == null || m.moonset == null) {
                        Note("La lune ne se lève ou ne se couche pas chaque jour : un événement peut tomber le lendemain.")
                    }
                }
            }
        }
        if (e.terrainCrossings.size > 2 || (e.terrainCrossings.isNotEmpty() && e.visibleAtStart)) {
            item {
                Section("Passages derrière le relief") {
                    e.terrainCrossings.forEach { c ->
                        Row2(if (c.rising) "☀ Réapparaît" else "⛰ Disparaît", "${c.time.hm(zone)}  ${az(c.time)}")
                    }
                }
            }
        }
        val dayWeather = state.weather.filter { it.time.atZone(zone).toLocalDate() == state.date }
        if (dayWeather.isNotEmpty()) {
            item {
                Section("Météo du jour") {
                    Header("", "Ciel", "Nuages", "Visib.")
                    dayWeather.filter { it.time.atZone(zone).hour % 2 == 0 }.forEach { w ->
                        val fog = WeatherAnalysis.fog(w, state.horizon?.observerElevation, state.groundM)
                        Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                            Text(w.time.hm(zone), Modifier.weight(1.3f), style = MaterialTheme.typography.bodyMedium)
                            Text(
                                fog?.kind?.let { "🌫 ${it.label}" } ?: "${WeatherAnalysis.symbol(w.code)} ${WeatherAnalysis.describe(w.code)}",
                                Modifier.weight(1f),
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                            )
                            Text("${w.cloudCover.toInt()} %", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                            Text(
                                w.visibilityM?.let { if (it >= 10_000) "> 10 km" else if (it >= 1_000) "${(it / 1000).toInt()} km" else "${it.toInt()} m" } ?: "—",
                                Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                    Note("Prévisions Open-Meteo, jusqu'à 16 jours.")
                }
            }
        }
        item {
            Section("Lumière") {
                Header("", "Matin", "Soir")
                Row3("Golden hour", e.goldenMorning.hm(zone), e.goldenEvening.hm(zone))
                Row3("Blue hour", e.blueMorning.hm(zone), e.blueEvening.hm(zone))
                Row3("Crépuscule civil", e.civilDawn.hm(zone), e.civilDusk.hm(zone))
                Row3("Crépuscule nautique", e.nauticalDawn.hm(zone), e.nauticalDusk.hm(zone))
                Row3("Crépuscule astro.", e.astronomicalDawn.hm(zone), e.astronomicalDusk.hm(zone))
            }
        }
        item {
            Section("Jours suivants (avec relief)") {
                Header("", "Lever", "Coucher", "Soleil")
                state.week.forEach { d -> WeekRow(d) }
            }
        }
    }
}

@Composable
private fun WeekRow(d: DayEvents) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(d.date.format(DATE_SHORT), Modifier.weight(1.3f), style = MaterialTheme.typography.bodyMedium)
        Text(d.terrainSunrise.hm(d.zone), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Text(d.terrainSunset.hm(d.zone), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Text(d.sunshine.hoursMinutes(), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            content()
        }
    }
}

@Composable
private fun Header(vararg labels: String) {
    Row(Modifier.fillMaxWidth()) {
        labels.forEachIndexed { i, l ->
            Text(
                l,
                Modifier.weight(if (i == 0) 1.3f else 1f),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun Row3(label: String, a: String, b: String, small: Boolean = false) {
    val style = if (small) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyLarge
    val color = if (small) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
    Row(Modifier.fillMaxWidth().padding(vertical = if (small) 0.dp else 3.dp)) {
        Text(label, Modifier.weight(1.3f), style = style)
        Text(a, Modifier.weight(1f), style = style, color = color)
        Text(b, Modifier.weight(1f), style = style, color = color, fontWeight = if (small) null else FontWeight.SemiBold)
    }
}

@Composable
private fun Row2(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Text(value, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun Note(text: String) {
    Text(
        text,
        Modifier.padding(top = 8.dp),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
