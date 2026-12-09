package com.solarsearch.ui.calendar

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
import androidx.compose.ui.platform.LocalContext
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
import java.util.Locale

private val MONTH = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.FRENCH)
private val DAY = DateTimeFormatter.ofPattern("EEE d", Locale.FRENCH)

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
                            Text("Me prévenir des lunes remarquables", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Super lune, lune de sang, éclipse partielle, lune bleue : la veille à 20 h, " +
                                    "le jour même à 8 h et environ 1 h avant. Les éclipses invisibles depuis le lieu sont ignorées.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(checked = state.notifyLunar, onCheckedChange = enabler(onNotifyChange))
                    }
                    if (BuildConfig.DEBUG) {
                        TextButton(onClick = onTestNotification) { Text("Notification de test") }
                    }
                }
            }
        }
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Brouillard et mers de nuages", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Matins prévus (6 h – 10 h) sur 16 jours. Notification la veille à 20 h.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(checked = state.notifyFog, onCheckedChange = enabler(onNotifyFogChange))
                    }
                    when {
                        state.weather.isEmpty() -> Text(
                            "Prévisions indisponibles (hors ligne ?)",
                            Modifier.padding(top = 8.dp),
                            style = MaterialTheme.typography.bodySmall,
                        )
                        state.weatherEvents.isEmpty() -> Text(
                            "Aucun matin de brouillard ni de mer de nuages prévu.",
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
                                    Text(w.kind.label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                                    w.layer?.let {
                                        Text(
                                            "couche de ${it.bottomM.toInt()} à ${it.topM.toInt()} m",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(w.time.atZone(state.zone).format(DAY), style = MaterialTheme.typography.bodyMedium)
                                    Text("dès ${w.time.hm(state.zone)}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = !specialOnly, onClick = { specialOnly = false }, label = { Text("Toutes les phases") })
                FilterChip(selected = specialOnly, onClick = { specialOnly = true }, label = { Text("Lunes remarquables") })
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
                            month.format(MONTH).replaceFirstChar { it.uppercase() },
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
                "Super lune : pleine lune à moins de 362 500 km · micro lune : au-delà de 405 000 km · " +
                    "lune bleue : 2ᵉ pleine lune d'un même mois · lune de sang : éclipse totale de Lune.",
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
                if (special) e.specials.sortedBy { it.ordinal }.joinToString(" · ") { it.label } else e.kind.label,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (special) FontWeight.Bold else null,
                color = if (LunarSpecial.BLOOD_MOON in e.specials) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            )
            val details = buildList {
                if (special) add(e.kind.label)
                e.eclipse?.let { ec ->
                    if (ec.totalStart != null) add("totalité ${ec.totalStart.hm(zone)}–${ec.totalEnd.hm(zone)}")
                    else if (ec.partialStart != null) add("partielle ${ec.partialStart.hm(zone)}–${ec.partialEnd.hm(zone)}")
                    else add("maximum ${ec.maximum.hm(zone)}")
                    add(if (e.visibleFromPlace == true) "visible ici" else "invisible ici")
                }
                if (e.kind.name == "FULL_MOON") add("%,d km".format(Locale.FRENCH, e.distanceKm.toInt()))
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
            Text(local.format(DAY), style = MaterialTheme.typography.bodyMedium)
            Text(e.time.hm(zone), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
