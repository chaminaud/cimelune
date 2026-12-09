package com.solarsearch.ui.common

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import com.solarsearch.core.weather.FogKind
import com.solarsearch.core.weather.WeatherAnalysis
import com.solarsearch.data.PlaceExport
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.solarsearch.R
import com.solarsearch.data.Place
import com.solarsearch.ui.AppState
import com.solarsearch.ui.AppViewModel
import com.solarsearch.ui.TerrainStatus
import java.time.LocalDate
import java.time.ZoneOffset

/** Nom du lieu, état du relief, recherche et position GPS. */
@Composable
fun PlaceBar(state: AppState, vm: AppViewModel) {
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    val locationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { granted -> if (granted.values.any { it }) vm.useMyLocation() }

    Column {
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    state.place.name.ifEmpty { "%.4f, %.4f".format(state.place.lat, state.place.lon) },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val terrainText = when (val t = state.terrain) {
                    is TerrainStatus.Loading -> "Chargement du relief… ${(t.progress * 100).toInt()} %"
                    TerrainStatus.Ready -> "Altitude ${state.horizon?.observerElevation?.toInt() ?: "?"} m · relief pris en compte"
                    is TerrainStatus.Error -> t.message
                }
                Text(
                    "${state.zone.id} · $terrainText",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (state.terrain is TerrainStatus.Error) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (state.terrain is TerrainStatus.Error) {
                IconButton(onClick = vm::retryTerrain) { Icon(Icons.Filled.Refresh, "Réessayer") }
            }
            val favorite = state.favorites.any { it.sameSpot(state.place) }
            IconButton(onClick = { vm.toggleFavorite(state.place) }) {
                Icon(
                    if (favorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    if (favorite) "Retirer des favoris" else "Ajouter aux favoris",
                )
            }
            IconButton(onClick = { searchOpen = true }) { Icon(Icons.Filled.Search, "Rechercher un lieu") }
            ExportMenu(state)
            IconButton(onClick = {
                locationPermission.launch(
                    arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                )
            }) { Icon(painterResource(R.drawable.ic_my_location), "Ma position") }
        }
        val t = state.terrain
        if (t is TerrainStatus.Loading) {
            LinearProgressIndicator(progress = { t.progress }, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp))
        }
    }

    if (searchOpen) {
        SearchDialog(
            state = state,
            onSearch = vm::search,
            onPick = { vm.selectPlace(it); searchOpen = false },
            onToggleFavorite = vm::toggleFavorite,
            onRemoveHistory = vm::removeFromHistory,
            onClearHistory = vm::clearHistory,
            onDismiss = { searchOpen = false },
        )
    }
}

/** Export du lieu : GPX, applications de cartographie, coordonnées. */
@Composable
private fun ExportMenu(state: AppState) {
    val context = LocalContext.current
    var open by remember { mutableStateOf(false) }
    val saveGpx = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(PlaceExport.GPX_MIME)
    ) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        runCatching { PlaceExport.writeGpx(context, uri, state) }
            .onSuccess { Toast.makeText(context, "GPX enregistré", Toast.LENGTH_SHORT).show() }
            .onFailure { Toast.makeText(context, "Échec de l'enregistrement", Toast.LENGTH_SHORT).show() }
    }
    fun notFound(ok: Boolean) {
        if (!ok) Toast.makeText(context, "Aucune application pour ouvrir ce lien", Toast.LENGTH_SHORT).show()
    }

    IconButton(onClick = { open = true }) { Icon(Icons.Filled.Share, "Exporter le lieu") }
    DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
        DropdownMenuItem(
            text = { Text("Partager un GPX (IGNrando, OsmAnd…)") },
            onClick = { open = false; PlaceExport.shareGpx(context, state) },
        )
        DropdownMenuItem(
            text = { Text("Enregistrer le GPX…") },
            onClick = { open = false; saveGpx.launch(PlaceExport.fileName(state)) },
        )
        HorizontalDivider()
        DropdownMenuItem(
            text = { Text("Ouvrir dans une app de carte") },
            onClick = { open = false; notFound(PlaceExport.openGeo(context, state)) },
        )
        DropdownMenuItem(
            text = { Text("Google Maps") },
            onClick = { open = false; notFound(PlaceExport.openGoogleMaps(context, state)) },
        )
        DropdownMenuItem(
            text = { Text("Géoportail IGN") },
            onClick = { open = false; notFound(PlaceExport.openGeoportail(context, state)) },
        )
        HorizontalDivider()
        DropdownMenuItem(
            text = { Text("Copier les coordonnées") },
            onClick = {
                open = false
                PlaceExport.copyCoordinates(context, state)
                Toast.makeText(context, "Coordonnées copiées", Toast.LENGTH_SHORT).show()
            },
        )
    }
}

@Composable
private fun SearchDialog(
    state: AppState,
    onSearch: (String, Boolean) -> Unit,
    onPick: (Place) -> Unit,
    onToggleFavorite: (Place) -> Unit,
    onRemoveHistory: (Place) -> Unit,
    onClearHistory: () -> Unit,
    onDismiss: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val typing = query.trim().length >= 2
    fun isFav(p: Place) = state.favorites.any { it.sameSpot(p) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Rechercher un lieu") },
        text = {
            Column {
                OutlinedTextField(
                    value = query,
                    onValueChange = {
                        query = it
                        onSearch(it, false)
                    },
                    singleLine = true,
                    placeholder = { Text("Ville, sommet, adresse…") },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearch(query, true) }),
                    trailingIcon = {
                        if (state.searching) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                        else if (query.isNotEmpty()) IconButton(onClick = { query = ""; onSearch("", true) }) {
                            Icon(Icons.Filled.Clear, "Effacer")
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                LazyColumn(Modifier.heightIn(max = 380.dp)) {
                    if (typing) {
                        if (state.searchResults.isEmpty() && !state.searching) {
                            item { state.message?.let { Text(it, Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodySmall) } }
                        }
                        items(state.searchResults) { place ->
                            PlaceRow(place, null, onPick) {
                                FavoriteButton(isFav(place)) { onToggleFavorite(place) }
                            }
                        }
                    } else {
                        if (state.favorites.isNotEmpty()) {
                            item { SectionTitle("Favoris") }
                            items(state.favorites) { place ->
                                val status = when (place.key) {
                                    in state.offlinePreparing -> "Préparation hors ligne…"
                                    in state.offlineReady -> "✓ Disponible hors ligne"
                                    else -> "Hors ligne : en attente du réseau"
                                }
                                PlaceRow(place, Icons.Filled.Favorite, onPick, subtitle = status) {
                                    FavoriteButton(true) { onToggleFavorite(place) }
                                }
                            }
                        }
                        if (state.history.isNotEmpty()) {
                            item {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    SectionTitle("Récents", Modifier.weight(1f))
                                    TextButton(onClick = onClearHistory) { Text("Effacer") }
                                }
                            }
                            items(state.history) { place ->
                                PlaceRow(place, null, onPick, leadingRes = R.drawable.ic_history) {
                                    FavoriteButton(isFav(place)) { onToggleFavorite(place) }
                                    IconButton(onClick = { onRemoveHistory(place) }) { Icon(Icons.Filled.Close, "Retirer de l'historique") }
                                }
                            }
                        }
                        if (state.favorites.isEmpty() && state.history.isEmpty()) {
                            item {
                                Text(
                                    "Tapez quelques lettres : les suggestions s'affichent au fil de la saisie. " +
                                        "Le cœur ajoute un lieu aux favoris.",
                                    Modifier.padding(top = 12.dp),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Fermer") } },
    )
}

@Composable
private fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier.padding(top = 12.dp, bottom = 4.dp),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
private fun FavoriteButton(favorite: Boolean, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(
            if (favorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
            if (favorite) "Retirer des favoris" else "Ajouter aux favoris",
            tint = if (favorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun PlaceRow(
    place: Place,
    leading: androidx.compose.ui.graphics.vector.ImageVector?,
    onPick: (Place) -> Unit,
    leadingRes: Int? = null,
    subtitle: String? = null,
    actions: @Composable () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().clickable { onPick(place) }.padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when {
            leadingRes != null -> Icon(painterResource(leadingRes), null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            leading != null -> Icon(leading, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            else -> Icon(Icons.Filled.Place, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                place.name.ifEmpty { "%.4f, %.4f".format(place.lat, place.lon) },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            subtitle?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        actions()
    }
    HorizontalDivider()
}

/** Sélection de la date et de l'heure, commune à toutes les vues. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateTimeBar(state: AppState, vm: AppViewModel) {
    var pickerOpen by remember { mutableStateOf(false) }
    val sun = state.sun
    val visible = state.isVisible(sun)

    Column(Modifier.padding(horizontal = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { vm.shiftMonths(-1) }) { Text("«") }
            IconButton(onClick = { vm.shiftDays(-1) }) { Icon(Icons.Filled.KeyboardArrowLeft, "Jour précédent") }
            Text(
                state.date.format(DATE_LONG),
                Modifier.weight(1f).clickable { pickerOpen = true },
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
            )
            IconButton(onClick = { vm.shiftDays(1) }) { Icon(Icons.Filled.KeyboardArrowRight, "Jour suivant") }
            TextButton(onClick = { vm.shiftMonths(1) }) { Text("»") }
            TextButton(onClick = vm::now) { Text("Maint.") }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = vm::togglePlay) {
                if (state.playing) Icon(painterResource(R.drawable.ic_pause), "Pause")
                else Icon(Icons.Filled.PlayArrow, "Animer la journée")
            }
            Text(minuteLabel(state.minuteOfDay), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(8.dp))
            Slider(
                value = state.minuteOfDay.toFloat(),
                onValueChange = { vm.setMinute(it.toInt()) },
                valueRange = 0f..1439f,
                modifier = Modifier.weight(1f),
            )
        }
        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
        ) {
            Column(Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("☀ ${degrees(sun.azimuth)} ${cardinal(sun.azimuth)}", style = MaterialTheme.typography.bodyMedium)
                    Text("h ${degrees(sun.apparentElevation)}", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        when {
                            sun.apparentElevation < -0.833 -> "nuit"
                            visible -> "visible"
                            else -> "⛰ masqué"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                val moon = state.moon
                val moonVisible = state.isVisible(moon.horizontal)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${moon.phase.symbol} ${degrees(moon.azimuth)} ${cardinal(moon.azimuth)}", style = MaterialTheme.typography.bodySmall)
                    Text("h ${degrees(moon.apparentElevation)}", style = MaterialTheme.typography.bodySmall)
                    Text(
                        "${(moon.illumination * 100).toInt()} % · " + when {
                            moon.apparentElevation + moon.semiDiameter < 0 -> "couchée"
                            moonVisible -> "visible"
                            else -> "masquée"
                        },
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                state.weatherNow?.let { w ->
                    val fog = state.fogNow
                    // Le soleil géométriquement visible peut être caché par le brouillard ou une couverture épaisse.
                    val veiled = sun.apparentElevation > -0.833 && visible &&
                        (fog?.kind == FogKind.FOG || w.cloudCover >= 85)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            buildString {
                                append("${WeatherAnalysis.symbol(w.code)} ${WeatherAnalysis.describe(w.code)}")
                                append(" · nuages ${w.cloudCover.toInt()} %")
                                fog?.let { f ->
                                    append(" · ${f.kind.label}")
                                    f.layer?.let { l -> append(if (f.kind == FogKind.SEA_OF_CLOUDS) " sous ${l.topM.toInt()} m" else "") }
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (veiled) {
                            Text(
                                "soleil voilé",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }
    }

    if (pickerOpen) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = state.date.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { pickerOpen = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { vm.setDate(LocalDate.ofEpochDay(it / 86_400_000L)) }
                    pickerOpen = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { pickerOpen = false }) { Text("Annuler") } },
        ) {
            DatePicker(state = pickerState)
        }
    }
}
