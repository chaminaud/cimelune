package com.solarsearch.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.solarsearch.R
import com.solarsearch.ui.ar.ArScreen
import com.solarsearch.ui.calendar.CalendarScreen
import com.solarsearch.ui.common.DateTimeBar
import com.solarsearch.ui.common.PlaceBar
import com.solarsearch.ui.horizon.HorizonScreen
import com.solarsearch.ui.map.MapScreen
import com.solarsearch.ui.table.TableScreen

private enum class Tab(val label: String, val icon: Int) {
    MAP("Carte", R.drawable.ic_tab_map),
    HORIZON("Horizon", R.drawable.ic_tab_horizon),
    AR("Caméra", R.drawable.ic_tab_ar),
    TABLE("Heures", R.drawable.ic_tab_table),
    CALENDAR("Lunes", R.drawable.ic_tab_calendar),
}

@Composable
fun AppRoot(vm: AppViewModel, openCalendar: Int = 0) {
    val state by vm.state.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(Tab.HORIZON.ordinal) }
    // Ouverture depuis une notification : [openCalendar] change à chaque demande.
    LaunchedEffect(openCalendar) {
        if (openCalendar > 0) tab = Tab.CALENDAR.ordinal
    }
    val snackbar = remember { SnackbarHostState() }
    // Chaque onglet garde ses réglages et son cadrage quand on en change.
    val tabStates = rememberSaveableStateHolder()

    LaunchedEffect(state.message, state.searchResults) {
        // Les messages liés à la recherche sont affichés dans la boîte de dialogue.
        val msg = state.message ?: return@LaunchedEffect
        if (msg.startsWith("Aucun résultat")) return@LaunchedEffect
        snackbar.showSnackbar(msg)
        vm.clearMessage()
    }

    Scaffold(
        topBar = {
            Surface(tonalElevation = 2.dp) {
                Column(Modifier.statusBarsPadding()) {
                    PlaceBar(state, vm)
                    DateTimeBar(state, vm)
                }
            }
        },
        bottomBar = {
            NavigationBar {
                Tab.entries.forEach { t ->
                    NavigationBarItem(
                        selected = tab == t.ordinal,
                        onClick = { tab = t.ordinal },
                        icon = { Icon(painterResource(t.icon), t.label) },
                        label = { Text(t.label, style = MaterialTheme.typography.labelMedium) },
                    )
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            tabStates.SaveableStateProvider(tab) { when (Tab.entries[tab]) {
                Tab.MAP -> MapScreen(state, onPointSelected = vm::selectPoint)
                Tab.HORIZON -> HorizonScreen(state, vm)
                Tab.AR -> ArScreen(state)
                Tab.TABLE -> TableScreen(state)
                Tab.CALENDAR -> CalendarScreen(
                    state = state,
                    onPick = { vm.goTo(it); tab = Tab.HORIZON.ordinal },
                    onNotifyChange = vm::setNotifyLunar,
                    onNotifyFogChange = vm::setNotifyFog,
                    onTestNotification = vm::testNotification,
                )
            } }
        }
    }
}
