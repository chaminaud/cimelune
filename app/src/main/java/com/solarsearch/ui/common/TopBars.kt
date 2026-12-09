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
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.RadioButton
import androidx.compose.ui.res.stringResource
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
                    state.place.name.ifEmpty { "%.4f, %.4f".format(java.util.Locale.US, state.place.lat, state.place.lon) },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val terrainText = when (val t = state.terrain) {
                    is TerrainStatus.Loading -> stringResource(R.string.terrain_loading, (t.progress * 100).toInt())
                    TerrainStatus.Ready -> stringResource(R.string.terrain_ready, state.horizon?.observerElevation?.toInt()?.toString() ?: "?")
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
                IconButton(onClick = vm::retryTerrain) { Icon(Icons.Filled.Refresh, stringResource(R.string.retry)) }
            }
            val favorite = state.favorites.any { it.sameSpot(state.place) }
            IconButton(onClick = { vm.toggleFavorite(state.place) }) {
                Icon(
                    if (favorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    stringResource(if (favorite) R.string.fav_remove else R.string.fav_add),
                )
            }
            IconButton(onClick = { searchOpen = true }) { Icon(Icons.Filled.Search, stringResource(R.string.search_place)) }
            MoreMenu(state)
            IconButton(onClick = {
                locationPermission.launch(
                    arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                )
            }) { Icon(painterResource(R.drawable.ic_my_location), stringResource(R.string.my_location)) }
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

/** Menu ⋮ : export du lieu (GPX, applications de cartographie, coordonnées) et langue. */
@Composable
private fun MoreMenu(state: AppState) {
    val context = LocalContext.current
    var open by remember { mutableStateOf(false) }
    var languageOpen by remember { mutableStateOf(false) }
    val saveGpx = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(PlaceExport.GPX_MIME)
    ) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        runCatching { PlaceExport.writeGpx(context, uri, state) }
            .onSuccess { Toast.makeText(context, R.string.gpx_saved, Toast.LENGTH_SHORT).show() }
            .onFailure { Toast.makeText(context, R.string.save_failed, Toast.LENGTH_SHORT).show() }
    }
    fun notFound(ok: Boolean) {
        if (!ok) Toast.makeText(context, R.string.no_app, Toast.LENGTH_SHORT).show()
    }

    IconButton(onClick = { open = true }) { Icon(Icons.Filled.MoreVert, stringResource(R.string.more_options)) }
    DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
        Text(
            stringResource(R.string.export_place),
            Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        DropdownMenuItem(
            leadingIcon = { Icon(Icons.Filled.Share, null) },
            text = { Text(stringResource(R.string.share_gpx)) },
            onClick = { open = false; PlaceExport.shareGpx(context, state) },
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.save_gpx)) },
            onClick = { open = false; saveGpx.launch(PlaceExport.fileName(state)) },
        )
        HorizontalDivider()
        DropdownMenuItem(
            text = { Text(stringResource(R.string.open_map_app)) },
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
            text = { Text(stringResource(R.string.copy_coords)) },
            onClick = {
                open = false
                PlaceExport.copyCoordinates(context, state)
                Toast.makeText(context, R.string.coords_copied, Toast.LENGTH_SHORT).show()
            },
        )
        HorizontalDivider()
        val current = AppLanguage.current()
        DropdownMenuItem(
            leadingIcon = { Icon(painterResource(R.drawable.ic_language), null) },
            text = {
                Text(
                    stringResource(R.string.language) + " · " +
                        (AppLanguage.choices.firstOrNull { it.first == current }?.second ?: stringResource(R.string.language_system))
                )
            },
            onClick = { open = false; languageOpen = true },
        )
    }
    if (languageOpen) LanguageDialog { languageOpen = false }
}

/** Choix de la langue : celle du système ou l'une des langues de l'application. */
@Composable
private fun LanguageDialog(onDismiss: () -> Unit) {
    val current = AppLanguage.current()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.language)) },
        text = {
            Column {
                (listOf("" to stringResource(R.string.language_system)) + AppLanguage.choices).forEach { (tag, name) ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onDismiss(); if (tag != current) AppLanguage.set(tag) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = tag == current, onClick = null)
                        Text(name, Modifier.padding(start = 12.dp), style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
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
        title = { Text(stringResource(R.string.search_place)) },
        text = {
            Column {
                OutlinedTextField(
                    value = query,
                    onValueChange = {
                        query = it
                        onSearch(it, false)
                    },
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.search_hint)) },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearch(query, true) }),
                    trailingIcon = {
                        if (state.searching) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                        else if (query.isNotEmpty()) IconButton(onClick = { query = ""; onSearch("", true) }) {
                            Icon(Icons.Filled.Clear, stringResource(R.string.clear))
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                LazyColumn(Modifier.heightIn(max = 380.dp)) {
                    if (typing) {
                        if (state.searchResults.isEmpty() && !state.searching) {
                            item { state.searchMessage?.let { Text(it, Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodySmall) } }
                        }
                        items(state.searchResults) { place ->
                            PlaceRow(place, null, onPick) {
                                FavoriteButton(isFav(place)) { onToggleFavorite(place) }
                            }
                        }
                    } else {
                        if (state.favorites.isNotEmpty()) {
                            item { SectionTitle(stringResource(R.string.favorites)) }
                            items(state.favorites) { place ->
                                val status = when (place.key) {
                                    in state.offlinePreparing -> stringResource(R.string.offline_preparing)
                                    in state.offlineReady -> stringResource(R.string.offline_ready)
                                    else -> stringResource(R.string.offline_waiting)
                                }
                                PlaceRow(place, Icons.Filled.Favorite, onPick, subtitle = status) {
                                    FavoriteButton(true) { onToggleFavorite(place) }
                                }
                            }
                        }
                        if (state.history.isNotEmpty()) {
                            item {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    SectionTitle(stringResource(R.string.recent), Modifier.weight(1f))
                                    TextButton(onClick = onClearHistory) { Text(stringResource(R.string.clear)) }
                                }
                            }
                            items(state.history) { place ->
                                PlaceRow(place, null, onPick, leadingRes = R.drawable.ic_history) {
                                    FavoriteButton(isFav(place)) { onToggleFavorite(place) }
                                    IconButton(onClick = { onRemoveHistory(place) }) { Icon(Icons.Filled.Close, stringResource(R.string.remove_history)) }
                                }
                            }
                        }
                        if (state.favorites.isEmpty() && state.history.isEmpty()) {
                            item {
                                Text(
                                    stringResource(R.string.search_help),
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
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) } },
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
            stringResource(if (favorite) R.string.fav_remove else R.string.fav_add),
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
                place.name.ifEmpty { "%.4f, %.4f".format(java.util.Locale.US, place.lat, place.lon) },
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
    val context = LocalContext.current
    val sun = state.sun
    val visible = state.isVisible(sun)

    Column(Modifier.padding(horizontal = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { vm.shiftMonths(-1) }) { Text("«") }
            IconButton(onClick = { vm.shiftDays(-1) }) { Icon(Icons.Filled.KeyboardArrowLeft, stringResource(R.string.prev_day)) }
            Text(
                state.date.format(dateLong()),
                Modifier.weight(1f).clickable { pickerOpen = true },
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
            )
            IconButton(onClick = { vm.shiftDays(1) }) { Icon(Icons.Filled.KeyboardArrowRight, stringResource(R.string.next_day)) }
            TextButton(onClick = { vm.shiftMonths(1) }) { Text("»") }
            TextButton(onClick = vm::now) { Text(stringResource(R.string.now_short)) }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = vm::togglePlay) {
                if (state.playing) Icon(painterResource(R.drawable.ic_pause), stringResource(R.string.pause))
                else Icon(Icons.Filled.PlayArrow, stringResource(R.string.animate_day))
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
                            sun.apparentElevation < -0.833 -> stringResource(R.string.night)
                            visible -> stringResource(R.string.visible)
                            else -> stringResource(R.string.sun_hidden)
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
                        "${percent((moon.illumination * 100).toInt())} · " + when {
                            moon.apparentElevation + moon.semiDiameter < 0 -> stringResource(R.string.moon_set_state)
                            moonVisible -> stringResource(R.string.visible)
                            else -> stringResource(R.string.moon_hidden)
                        },
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                state.weatherNow?.let { w ->
                    val fog = state.fogNow
                    // Le soleil géométriquement visible peut être caché par le brouillard ou une couverture épaisse.
                    val veiled = sun.apparentElevation > -0.833 && visible &&
                        (fog?.kind == FogKind.FOG || w.cloudCover >= 85)
                    val wxText = context.weatherText(w.code)
                    val cloudText = stringResource(R.string.clouds_pct, w.cloudCover.toInt())
                    val fogText = fog?.let { f ->
                        stringResource(f.kind.res) + (f.layer?.takeIf { f.kind == FogKind.SEA_OF_CLOUDS }
                            ?.let { l -> " " + stringResource(R.string.below_m, l.topM.toInt()) } ?: "")
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            buildString {
                                append("${WeatherAnalysis.symbol(w.code)} $wxText")
                                append(" · $cloudText")
                                fogText?.let { append(" · $it") }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (veiled) {
                            Text(
                                stringResource(R.string.sun_veiled),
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
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = { TextButton(onClick = { pickerOpen = false }) { Text(stringResource(R.string.cancel)) } },
        ) {
            DatePicker(state = pickerState)
        }
    }
}
