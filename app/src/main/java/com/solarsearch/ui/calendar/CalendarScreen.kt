package com.solarsearch.ui.calendar

import com.solarsearch.ui.common.monthYear
import com.solarsearch.ui.common.dayOfMonth
import com.solarsearch.ui.common.integer
import com.solarsearch.ui.common.res
import com.solarsearch.R
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.solarsearch.BuildConfig
import com.solarsearch.core.astro.LunarEvent
import com.solarsearch.core.astro.LunarSpecial
import com.solarsearch.core.weather.FogKind
import com.solarsearch.data.LunarAlerts
import com.solarsearch.ui.AppState
import com.solarsearch.ui.common.hm
import java.time.Instant
import java.time.YearMonth
import java.time.format.DateTimeFormatter


/** Calendrier des phases et des lunes remarquables sur 12 mois, avec les notifications. */
@Composable
fun CalendarScreen(
    state: AppState,
    onPick: (Instant) -> Unit,
    onNotifyChange: (Boolean) -> Unit,
    onNotifyFogChange: (Boolean) -> Unit,
    onTestNotification: () -> Unit,
) {
    val context = LocalContext.current
    var specialOnly by rememberSaveable { mutableStateOf(false) }
    // Quel interrupteur attend la permission de notifier.
    var pending by remember { mutableStateOf<((Boolean) -> Unit)?>(null) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) pending?.invoke(true)
        pending = null
    }
    fun enabler(change: (Boolean) -> Unit): (Boolean) -> Unit = { on ->
        if (on && Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            pending = change
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            change(on)
        }
    }

    val events = state.lunarEvents.filter { !specialOnly || it.isSpecial }
    val byMonth = events.groupBy { YearMonth.from(it.time.atZone(state.zone)) }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.notify_lunar_title), style = MaterialTheme.typography.titleSmall)
                            Text(
                                stringResource(R.string.notify_lunar_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(checked = state.notifyLunar, onCheckedChange = enabler(onNotifyChange))
                    }
                    if (BuildConfig.DEBUG) {
                        TextButton(onClick = onTestNotification) { Text(stringResource(R.string.test_notification)) }
                    }
                }
            }
        }
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.fog_title), style = MaterialTheme.typography.titleSmall)
                            Text(
                                stringResource(R.string.fog_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(checked = state.notifyFog, onCheckedChange = enabler(onNotifyFogChange))
                    }
                    when {
                        state.weather.isEmpty() -> Text(
                            stringResource(R.string.forecast_unavailable),
                            Modifier.padding(top = 8.dp),
                            style = MaterialTheme.typography.bodySmall,
                        )
                        state.weatherEvents.isEmpty() -> Text(
                            stringResource(R.string.no_fog),
                            Modifier.padding(top = 8.dp),
                            style = MaterialTheme.typography.bodySmall,
                        )
                        else -> state.weatherEvents.forEach { w ->
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clickable { onPick(w.time) }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(if (w.kind == FogKind.FOG) "🌫" else "☁", fontSize = 24.sp, modifier = Modifier.width(40.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(stringResource(w.kind.res), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                                    w.layer?.let {
                                        Text(
                                            stringResource(R.string.layer_range, it.bottomM.toInt(), it.topM.toInt()),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(w.time.atZone(state.zone).format(dayOfMonth()), style = MaterialTheme.typography.bodyMedium)
                                    Text(stringResource(R.string.from_time, w.time.hm(state.zone)), style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = !specialOnly, onClick = { specialOnly = false }, label = { Text(stringResource(R.string.all_phases)) })
                FilterChip(selected = specialOnly, onClick = { specialOnly = true }, label = { Text(stringResource(R.string.notable_moons)) })
            }
        }
        if (state.lunarEvents.isEmpty()) {
            item {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            }
        }
        byMonth.forEach { (month, list) ->
            item(key = month.toString()) {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(vertical = 8.dp)) {
                        Text(
                            month.format(monthYear()).replaceFirstChar { it.uppercase() },
                            Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        list.forEach { e -> EventRow(e, state, onPick) }
                    }
                }
            }
        }
        item {
            Text(
                stringResource(R.string.moon_glossary),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun EventRow(e: LunarEvent, state: AppState, onPick: (Instant) -> Unit) {
    val zone = state.zone
    val local = e.time.atZone(zone)
    val special = e.isSpecial
    val target = e.eclipse?.maximum ?: e.time
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { onPick(target) }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(e.kind.phase.symbol, fontSize = 26.sp, modifier = Modifier.width(40.dp))
        Column(Modifier.weight(1f)) {
            Text(
                if (special) e.specials.sortedBy { it.ordinal }.map { stringResource(it.res) }.joinToString(" · ") else stringResource(e.kind.res),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (special) FontWeight.Bold else null,
                color = if (LunarSpecial.BLOOD_MOON in e.specials) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            )
            val details = buildList {
                if (special) add(stringResource(e.kind.res))
                e.eclipse?.let { ec ->
                    if (ec.totalStart != null) add(stringResource(R.string.totality_range, ec.totalStart.hm(zone), ec.totalEnd.hm(zone)))
                    else if (ec.partialStart != null) add(stringResource(R.string.partial_range, ec.partialStart.hm(zone), ec.partialEnd.hm(zone)))
                    else add(stringResource(R.string.maximum_at, ec.maximum.hm(zone)))
                    add(stringResource(if (e.visibleFromPlace == true) R.string.visible_here else R.string.invisible_here))
                }
                if (e.kind.name == "FULL_MOON") add("${integer(e.distanceKm.toInt())} km")
            }
            if (details.isNotEmpty()) {
                Text(
                    details.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(local.format(dayOfMonth()), style = MaterialTheme.typography.bodyMedium)
            Text(e.time.hm(zone), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
