package com.solarsearch.ui.table

import com.solarsearch.ui.common.weatherText
import com.solarsearch.ui.common.integer
import com.solarsearch.ui.common.percent
import com.solarsearch.ui.common.res
import com.solarsearch.R
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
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
import com.solarsearch.ui.common.dateShort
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
            Section(stringResource(R.string.body_sun)) {
                Header("", stringResource(R.string.col_theoretical), stringResource(R.string.col_terrain))
                Row3(stringResource(R.string.rise), e.sunrise.hm(zone), e.terrainSunrise.hm(zone))
                Row3("", az(e.sunrise), az(e.terrainSunrise), small = true)
                Row3(stringResource(R.string.set), e.sunset.hm(zone), e.terrainSunset.hm(zone))
                Row3("", az(e.sunset), az(e.terrainSunset), small = true)
                Row3(stringResource(R.string.duration), e.daylight.hoursMinutes(), e.sunshine.hoursMinutes())
                when (e.kind) {
                    DayKind.POLAR_DAY -> Note(stringResource(R.string.polar_day))
                    DayKind.POLAR_NIGHT -> Note(stringResource(R.string.polar_night))
                    DayKind.NORMAL -> Unit
                }
                if (state.horizon == null) Note(stringResource(R.string.terrain_not_loaded))
            }
        }
        item {
            Section(stringResource(R.string.solar_noon)) {
                Row2(stringResource(R.string.time), e.solarNoon.hm(zone))
                Row2(stringResource(R.string.max_elevation), degrees(e.noonElevation))
                Row2(stringResource(R.string.azimuth), "${degrees(e.noonAzimuth)} ${cardinal(e.noonAzimuth)}")
            }
        }
        state.moonDay?.let { m ->
            item {
                Section(stringResource(R.string.body_moon)) {
                    val now = state.moon
                    Row2(stringResource(R.string.phase), "${now.phase.symbol} ${stringResource(now.phase.res)}")
                    Row2(stringResource(R.string.illuminated), percent((now.illumination * 100).toInt()))
                    Row2(stringResource(R.string.at_time, state.dateTime.toLocalTime().hm()), "${degrees(now.azimuth, 0)} ${cardinal(now.azimuth)} · ${degrees(now.apparentElevation)}")
                    Header("", stringResource(R.string.col_theoretical), stringResource(R.string.col_terrain))
                    Row3(stringResource(R.string.rise), m.moonrise.hm(zone), m.terrainMoonrise.hm(zone))
                    Row3("", moonAz(m.moonrise), moonAz(m.terrainMoonrise), small = true)
                    Row3(stringResource(R.string.set), m.moonset.hm(zone), m.terrainMoonset.hm(zone))
                    Row3("", moonAz(m.moonset), moonAz(m.terrainMoonset), small = true)
                    Row2(stringResource(R.string.transit), "${m.transit.hm(zone)} · ${degrees(m.transitElevation)}")
                    Row2(stringResource(R.string.distance), "${integer(now.distanceKm.toInt())} km")
                    if (m.moonrise == null || m.moonset == null) {
                        Note(stringResource(R.string.moon_not_daily))
                    }
                }
            }
        }
        if (e.terrainCrossings.size > 2 || (e.terrainCrossings.isNotEmpty() && e.visibleAtStart)) {
            item {
                Section(stringResource(R.string.terrain_crossings)) {
                    e.terrainCrossings.forEach { c ->
                        Row2(stringResource(if (c.rising) R.string.reappears else R.string.disappears), "${c.time.hm(zone)}  ${az(c.time)}")
                    }
                }
            }
        }
        val dayWeather = state.weather.filter { it.time.atZone(zone).toLocalDate() == state.date }
        if (dayWeather.isNotEmpty()) {
            item {
                Section(stringResource(R.string.weather_today)) {
                    Header("", stringResource(R.string.sky), stringResource(R.string.clouds), stringResource(R.string.visibility_short))
                    dayWeather.filter { it.time.atZone(zone).hour % 2 == 0 }.forEach { w ->
                        val fog = WeatherAnalysis.fog(w, state.horizon?.observerElevation, state.groundM)
                        Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                            Text(w.time.hm(zone), Modifier.weight(1.3f), style = MaterialTheme.typography.bodyMedium)
                            Text(
                                fog?.kind?.let { "🌫 ${stringResource(it.res)}" } ?: "${WeatherAnalysis.symbol(w.code)} ${LocalContext.current.weatherText(w.code)}",
                                Modifier.weight(1f),
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                            )
                            Text(percent(w.cloudCover.toInt()), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                            Text(
                                w.visibilityM?.let { if (it >= 10_000) "> 10 km" else if (it >= 1_000) "${(it / 1000).toInt()} km" else "${it.toInt()} m" } ?: "—",
                                Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                    Note(stringResource(R.string.forecast_note))
                }
            }
        }
        item {
            Section(stringResource(R.string.light)) {
                Header("", stringResource(R.string.morning), stringResource(R.string.evening))
                Row3(stringResource(R.string.golden_hour), e.goldenMorning.hm(zone), e.goldenEvening.hm(zone))
                Row3(stringResource(R.string.blue_hour), e.blueMorning.hm(zone), e.blueEvening.hm(zone))
                Row3(stringResource(R.string.civil_twilight), e.civilDawn.hm(zone), e.civilDusk.hm(zone))
                Row3(stringResource(R.string.nautical_twilight), e.nauticalDawn.hm(zone), e.nauticalDusk.hm(zone))
                Row3(stringResource(R.string.astro_twilight), e.astronomicalDawn.hm(zone), e.astronomicalDusk.hm(zone))
            }
        }
        item {
            Section(stringResource(R.string.next_days)) {
                Header("", stringResource(R.string.rise), stringResource(R.string.set), stringResource(R.string.body_sun))
                state.week.forEach { d -> WeekRow(d) }
            }
        }
    }
}

@Composable
private fun WeekRow(d: DayEvents) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(d.date.format(dateShort()), Modifier.weight(1.3f), style = MaterialTheme.typography.bodyMedium)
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
