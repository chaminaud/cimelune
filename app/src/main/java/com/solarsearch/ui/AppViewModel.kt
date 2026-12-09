package com.solarsearch.ui

import com.solarsearch.ui.common.degrees
import com.solarsearch.R
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.solarsearch.core.astro.AlignTarget
import com.solarsearch.core.astro.Alignment
import com.solarsearch.core.astro.AlignmentFinder
import com.solarsearch.core.astro.Body
import com.solarsearch.core.astro.normalizeDegrees
import com.solarsearch.ui.common.cardinal
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.isActive
import com.solarsearch.core.astro.DayEvents
import com.solarsearch.core.astro.LunarCalendar
import com.solarsearch.core.astro.LunarEvent
import com.solarsearch.core.astro.LunarPosition
import com.solarsearch.core.astro.MoonDay
import com.solarsearch.core.astro.MoonEvents
import com.solarsearch.core.astro.MoonPosition
import com.solarsearch.core.astro.PathPoint
import com.solarsearch.core.astro.SolarPosition
import com.solarsearch.core.astro.SunEvents
import com.solarsearch.core.astro.SunPath
import com.solarsearch.core.astro.SunPosition
import com.solarsearch.core.terrain.HorizonProfile
import com.solarsearch.data.LocationRepository
import com.solarsearch.core.weather.FogInfo
import com.solarsearch.core.weather.WeatherAnalysis
import com.solarsearch.core.weather.WeatherEvent
import com.solarsearch.core.weather.WeatherHour
import com.solarsearch.data.LunarAlerts
import com.solarsearch.data.WeatherAlerts
import com.solarsearch.data.WeatherRepository
import com.solarsearch.data.OfflineStore
import com.solarsearch.data.Place
import com.solarsearch.data.PlaceStore
import com.solarsearch.data.TerrainRepository
import com.solarsearch.data.TimeZoneRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

sealed interface TerrainStatus {
    data class Loading(val progress: Float) : TerrainStatus
    data object Ready : TerrainStatus
    data class Error(val message: String) : TerrainStatus
}

data class AppState(
    val place: Place = DEFAULT_PLACE,
    val zone: ZoneId = ZoneId.systemDefault(),
    val date: LocalDate = LocalDate.now(),
    /** Heure locale (du lieu) en minutes depuis minuit. */
    val minuteOfDay: Int = 12 * 60,
    val playing: Boolean = false,
    val terrain: TerrainStatus = TerrainStatus.Loading(0f),
    val horizon: HorizonProfile? = null,
    val events: DayEvents? = null,
    val week: List<DayEvents> = emptyList(),
    val dayPath: List<PathPoint> = emptyList(),
    val summerPath: List<PathPoint> = emptyList(),
    val winterPath: List<PathPoint> = emptyList(),
    val moonDay: MoonDay? = null,
    val moonPath: List<PathPoint> = emptyList(),
    /** Phases et lunes remarquables sur 12 mois à partir du mois choisi. */
    val lunarEvents: List<LunarEvent> = emptyList(),
    val notifyLunar: Boolean = false,
    /** Prévisions horaires (16 jours) au lieu ; vide hors ligne. */
    val weather: List<WeatherHour> = emptyList(),
    /** Point le plus bas du relief alentour (fond de vallée), pour situer les couches nuageuses. */
    val groundM: Double? = null,
    /** Matins de brouillard ou de mer de nuages prévus. */
    val weatherEvents: List<WeatherEvent> = emptyList(),
    val notifyFog: Boolean = false,
    val searchResults: List<Place> = emptyList(),
    val favorites: List<Place> = emptyList(),
    /** Derniers lieux choisis par la recherche, le plus récent en premier. */
    val history: List<Place> = emptyList(),
    /** Favoris disponibles hors ligne, et ceux en cours de préparation ([Place.key]). */
    val offlineReady: Set<String> = emptySet(),
    val offlinePreparing: Set<String> = emptySet(),
    /** Alignements : point visé, astres cherchés, passages trouvés sur 12 mois. */
    val alignTarget: AlignTarget? = null,
    val alignBodies: Set<Body> = setOf(Body.SUN, Body.MOON),
    val alignments: List<Alignment> = emptyList(),
    val aligning: Boolean = false,
    val targetResults: List<Place> = emptyList(),
    val targetSearching: Boolean = false,
    val searching: Boolean = false,
    val message: String? = null,
    /** Message affiché dans la fenêtre de recherche (aucun résultat). */
    val searchMessage: String? = null,
) {
    val dateTime: ZonedDateTime
        get() = date.atTime(LocalTime.of(minuteOfDay / 60, minuteOfDay % 60)).atZone(zone)

    val instant: Instant get() = dateTime.toInstant()

    val sun: SunPosition
        get() = SolarPosition.compute(instant.toEpochMilli(), place.lat, place.lon)

    val moon: MoonPosition
        get() = LunarPosition.compute(instant.toEpochMilli(), place.lat, place.lon)

    /** Prévision à l'heure choisie, si elle est dans la période couverte. */
    val weatherNow: WeatherHour? get() = WeatherAnalysis.at(weather, instant)

    /** Brouillard ou mer de nuages à l'heure choisie. */
    val fogNow: FogInfo? get() = weatherNow?.let { WeatherAnalysis.fog(it, horizon?.observerElevation, groundM) }

    /** Hauteur du relief dans la direction donnée (0 si le relief n'est pas encore chargé). */
    fun horizonAt(azimuth: Double): Double = horizon?.at(azimuth) ?: 0.0

    fun isVisible(p: SunPosition): Boolean =
        p.apparentElevation + SolarPosition.SUN_SEMI_DIAMETER > horizonAt(p.azimuth)

    companion object {
        val DEFAULT_PLACE = Place(45.9237, 6.8694, "Chamonix-Mont-Blanc, France")
    }
}

private const val HISTORY_SIZE = 15

class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val terrainRepo = TerrainRepository(application)
    private val zoneRepo = TimeZoneRepository()
    private val locationRepo = LocationRepository(application)
    private val placeStore = PlaceStore(application)
    private val weatherRepo = WeatherRepository(application)
    private val offlineStore = OfflineStore(application)

    private val _state = MutableStateFlow(AppState())
    val state: StateFlow<AppState> = _state.asStateFlow()

    private var terrainJob: Job? = null
    private var computeJob: Job? = null
    private var playJob: Job? = null

    init {
        viewModelScope.launch {
            _state.update {
                it.copy(
                    notifyLunar = placeStore.notifyLunar(),
                    notifyFog = placeStore.notifyFog(),
                    favorites = placeStore.favorites(),
                    history = placeStore.history(),
                    offlineReady = placeStore.offlineReady(),
                )
            }
            val place = placeStore.load() ?: AppState.DEFAULT_PLACE
            applyPlace(place, resetToNow = true)
            // Mise à jour des favoris (tuiles manquantes, météo du jour) une fois le lieu courant chargé.
            delay(5_000)
            _state.value.favorites.forEach { prepareOffline(it, announce = false) }
        }
    }

    // ---- Lieu ----

    fun selectPlace(place: Place) {
        searchJob?.cancel()
        _state.update { s ->
            s.copy(
                searchResults = emptyList(),
                searching = false,
                message = null,
                history = (listOf(place) + s.history.filterNot { it.sameSpot(place) }).take(HISTORY_SIZE),
            )
        }
        viewModelScope.launch {
            placeStore.saveHistory(_state.value.history)
            applyPlace(place, resetToNow = false)
        }
    }

    fun isFavorite(place: Place) = _state.value.favorites.any { it.sameSpot(place) }

    fun toggleFavorite(place: Place) {
        val removing = _state.value.favorites.any { it.sameSpot(place) }
        viewModelScope.launch {
            if (removing) {
                _state.update { s ->
                    s.copy(
                        favorites = s.favorites.filterNot { it.sameSpot(place) },
                        offlineReady = s.offlineReady - place.key,
                    )
                }
                placeStore.saveFavorites(_state.value.favorites)
                placeStore.saveOfflineReady(_state.value.offlineReady)
                runCatching { offlineStore.keepOnly(_state.value.favorites) }
            } else {
                // Le fuseau est mémorisé avec le favori : il servira hors ligne.
                val s0 = _state.value
                val zone = if (place.sameSpot(s0.place)) s0.zone else zoneRepo.zoneFor(place.lat, place.lon)
                val fav = place.copy(zone = zone.id)
                _state.update { it.copy(favorites = it.favorites + fav) }
                placeStore.saveFavorites(_state.value.favorites)
                prepareOffline(fav, announce = true)
            }
        }
    }

    private val offlineJobs = HashMap<String, Job>()

    /** Met de côté tout ce qu'il faut pour consulter le lieu sans réseau (en arrière-plan). */
    private fun prepareOffline(place: Place, announce: Boolean) {
        if (offlineJobs[place.key]?.isActive == true) return
        offlineJobs[place.key] = viewModelScope.launch {
            _state.update { it.copy(offlinePreparing = it.offlinePreparing + place.key) }
            var ok = runCatching { offlineStore.prepare(place) }.getOrDefault(false)
            if (!ok) {
                // Quelques tuiles perdues (réseau capricieux) : une seconde passe ne reprend que les manquantes.
                delay(10_000)
                ok = runCatching { offlineStore.prepare(place) }.getOrDefault(false)
            }
            val stillFavorite = _state.value.favorites.any { it.sameSpot(place) }
            _state.update { s ->
                s.copy(
                    offlinePreparing = s.offlinePreparing - place.key,
                    offlineReady = when {
                        ok && stillFavorite -> s.offlineReady + place.key
                        // Déjà prêt et simple échec de mise à jour (pas de réseau) : on garde ce qu'on a.
                        place.key in s.offlineReady && stillFavorite -> s.offlineReady
                        else -> s.offlineReady - place.key
                    },
                    message = if (!announce) s.message
                    else str(if (ok) R.string.offline_done else R.string.offline_incomplete, place.name.substringBefore(',')),
                )
            }
            placeStore.saveOfflineReady(_state.value.offlineReady)
        }
    }

    fun removeFromHistory(place: Place) {
        _state.update { s -> s.copy(history = s.history.filterNot { it.sameSpot(place) }) }
        viewModelScope.launch { placeStore.saveHistory(_state.value.history) }
    }

    fun clearHistory() {
        _state.update { it.copy(history = emptyList()) }
        viewModelScope.launch { placeStore.saveHistory(emptyList()) }
    }

    fun selectPoint(lat: Double, lon: Double) {
        viewModelScope.launch {
            val name = locationRepo.nameOf(lat, lon)
            applyPlace(Place(lat, lon, name), resetToNow = false)
        }
    }

    /** À appeler une fois la permission de localisation accordée. */
    fun useMyLocation() {
        viewModelScope.launch {
            _state.update { it.copy(message = str(R.string.locating)) }
            val pos = locationRepo.currentPosition()
            if (pos == null) {
                _state.update { it.copy(message = str(R.string.location_unavailable)) }
                return@launch
            }
            _state.update { it.copy(message = null) }
            selectPoint(pos.first, pos.second)
        }
    }

    private var searchJob: Job? = null

    /**
     * Recherche pendant la saisie : on attend une courte pause de frappe ([immediate] = false),
     * et chaque nouvelle saisie annule la précédente.
     */
    fun search(query: String, immediate: Boolean = true) {
        searchJob?.cancel()
        if (query.trim().length < 2) {
            _state.update { it.copy(searchResults = emptyList(), searching = false, searchMessage = null) }
            return
        }
        searchJob = viewModelScope.launch {
            if (!immediate) delay(350)
            _state.update { it.copy(searching = true) }
            val results = locationRepo.suggest(query.trim(), _state.value.place)
            _state.update {
                it.copy(
                    searching = false,
                    searchResults = results,
                    searchMessage = if (results.isEmpty()) str(R.string.no_results, query.trim()) else null,
                )
            }
        }
    }

    fun clearMessage() = _state.update { it.copy(message = null) }

    /** Texte traduit dans la langue courante de l'application. */
    private fun str(id: Int, vararg args: Any): String = getApplication<Application>().getString(id, *args)

    private suspend fun applyPlace(place: Place, resetToNow: Boolean) {
        // Favori : fuseau mémorisé (utile hors ligne), sinon recherche en ligne.
        val zone = (place.zone ?: _state.value.favorites.firstOrNull { it.sameSpot(place) }?.zone)
            ?.let { runCatching { ZoneId.of(it) }.getOrNull() }
            ?: zoneRepo.zoneFor(place.lat, place.lon)
        _state.update { s ->
            val now = ZonedDateTime.now(zone)
            s.copy(
                place = place,
                zone = zone,
                alignTarget = null,
                alignments = emptyList(),
                aligning = false,
                horizon = null,
                terrain = TerrainStatus.Loading(0f),
                date = if (resetToNow) now.toLocalDate() else s.date,
                minuteOfDay = if (resetToNow) now.hour * 60 + now.minute else s.minuteOfDay,
            )
        }
        placeStore.save(place)
        placeStore.saveZone(zone)
        recompute()
        loadTerrain(place)
        loadWeather(place)
    }

    // ---- Alignements avec un sommet ----

    private var alignJob: Job? = null
    private var targetSearchJob: Job? = null

    /** Vise le relief à l'azimut touché dans la vue Horizon. */
    fun setTargetFromHorizon(azimuth: Double) {
        val h = _state.value.horizon ?: return
        val az = normalizeDegrees(azimuth)
        setTarget(AlignTarget(str(R.string.relief_at, degrees(az, 0), cardinal(az)), az, h.at(az)))
    }

    fun searchTarget(query: String) {
        targetSearchJob?.cancel()
        if (query.trim().length < 2) {
            _state.update { it.copy(targetResults = emptyList(), targetSearching = false) }
            return
        }
        targetSearchJob = viewModelScope.launch {
            delay(350)
            _state.update { it.copy(targetSearching = true) }
            val results = locationRepo.suggest(query.trim(), _state.value.place)
            _state.update { it.copy(targetResults = results, targetSearching = false) }
        }
    }

    /** Vise un sommet choisi par la recherche : altitude lue sur le modèle de terrain. */
    fun setTargetPlace(place: Place) {
        viewModelScope.launch {
            _state.update { it.copy(targetResults = emptyList(), aligning = true) }
            val s = _state.value
            val summit = terrainRepo.summitElevation(place.lat, place.lon)
            if (summit == null) {
                _state.update { it.copy(aligning = false, message = str(R.string.summit_unavailable)) }
                return@launch
            }
            val eye = (s.horizon?.observerElevation ?: 0.0) + 1.7
            setTarget(AlignTarget.summit(place.name.substringBefore(" ("), s.place.lat, s.place.lon, eye, place.lat, place.lon, summit))
        }
    }

    fun setAlignBodies(bodies: Set<Body>) {
        _state.update { it.copy(alignBodies = bodies) }
        computeAlignments()
    }

    fun clearTarget() {
        alignJob?.cancel()
        _state.update { it.copy(alignTarget = null, alignments = emptyList(), aligning = false) }
    }

    private fun setTarget(target: AlignTarget) {
        _state.update { it.copy(alignTarget = target) }
        computeAlignments()
    }

    /** Passages sur 12 mois à partir de la date choisie. */
    private fun computeAlignments() {
        alignJob?.cancel()
        val s = _state.value
        val target = s.alignTarget ?: return
        _state.update { it.copy(aligning = true, alignments = emptyList()) }
        alignJob = viewModelScope.launch {
            val from = s.date.atStartOfDay(s.zone).toInstant()
            val found = withContext(Dispatchers.Default) {
                val ctx = coroutineContext
                AlignmentFinder.find(target, s.place.lat, s.place.lon, from, from.plus(365, ChronoUnit.DAYS), s.alignBodies) { !ctx.isActive }
            }
            _state.update { if (it.alignTarget == target) it.copy(alignments = found, aligning = false) else it }
        }
    }

    private fun loadTerrain(place: Place) {
        terrainJob?.cancel()
        terrainJob = viewModelScope.launch {
            try {
                val profile = terrainRepo.horizon(place.lat, place.lon) { p ->
                    _state.update { if (it.place == place) it.copy(terrain = TerrainStatus.Loading(p)) else it }
                }
                _state.update {
                    if (it.place == place) it.copy(horizon = profile, terrain = TerrainStatus.Ready) else it
                }
                recompute()
                rescheduleAlerts()
                _state.update { it.copy(groundM = terrainRepo.lowestAround(place.lat, place.lon)) }
                updateWeatherEvents()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(terrain = TerrainStatus.Error(e.message ?: str(R.string.terrain_error))) }
                rescheduleAlerts()
            }
        }
    }

    // ---- Notifications ----

    fun setNotifyLunar(enabled: Boolean) {
        _state.update { it.copy(notifyLunar = enabled) }
        viewModelScope.launch {
            placeStore.setNotifyLunar(enabled)
            if (enabled) rescheduleAlerts() else LunarAlerts.cancel(getApplication())
        }
    }

    /** Notification immédiate, pour vérifier les réglages du téléphone. */
    fun testNotification() {
        val e = _state.value.lunarEvents.firstOrNull { it.isSpecial }
        LunarAlerts.notify(
            getApplication(),
            "test",
            e?.let { str(R.string.test_title, LunarAlerts.title(getApplication(), it)) } ?: str(R.string.test_app),
            str(R.string.test_text),
        )
    }

    // ---- Météo ----

    private var weatherJob: Job? = null

    private fun loadWeather(place: Place) {
        weatherJob?.cancel()
        _state.update { it.copy(weather = emptyList(), weatherEvents = emptyList(), groundM = null) }
        weatherJob = viewModelScope.launch {
            val favorite = _state.value.favorites.any { it.sameSpot(place) }
            val hours = runCatching { weatherRepo.forecast(place.lat, place.lon, persist = favorite) }.getOrNull() ?: return@launch
            _state.update { if (it.place == place) it.copy(weather = hours) else it }
            updateWeatherEvents()
        }
    }

    private fun updateWeatherEvents() {
        val s = _state.value
        val events = WeatherAnalysis.mornings(s.weather, s.horizon?.observerElevation, s.zone, s.groundM)
        _state.update { if (it.place == s.place) it.copy(weatherEvents = events) else it }
        if (s.notifyFog) WeatherAlerts.schedule(getApplication(), events, s.place, s.zone)
    }

    fun setNotifyFog(enabled: Boolean) {
        _state.update { it.copy(notifyFog = enabled) }
        viewModelScope.launch {
            placeStore.setNotifyFog(enabled)
            if (enabled) {
                WeatherAlerts.enablePeriodicCheck(getApplication())
                updateWeatherEvents()
            } else {
                WeatherAlerts.cancel(getApplication())
            }
        }
    }

    private fun rescheduleAlerts() {
        val s = _state.value
        if (!s.notifyLunar) return
        viewModelScope.launch(Dispatchers.Default) {
            LunarAlerts.schedule(getApplication(), s.place, s.zone, s.horizon)
        }
    }

    fun retryTerrain() = loadTerrain(_state.value.place)

    // ---- Date et heure ----

    fun setDate(date: LocalDate) {
        _state.update { it.copy(date = date) }
        recompute()
    }

    fun shiftDays(days: Long) = setDate(_state.value.date.plusDays(days))

    fun shiftMonths(months: Long) = setDate(_state.value.date.plusMonths(months))

    /** Place la date et l'heure sur un instant donné (dans le fuseau du lieu). */
    fun goTo(instant: Instant) {
        val local = instant.atZone(_state.value.zone)
        _state.update { it.copy(date = local.toLocalDate(), minuteOfDay = local.hour * 60 + local.minute) }
        recompute()
    }

    fun setMinute(minute: Int) = _state.update { it.copy(minuteOfDay = minute.coerceIn(0, 1439)) }

    fun now() {
        val now = ZonedDateTime.now(_state.value.zone)
        _state.update { it.copy(date = now.toLocalDate(), minuteOfDay = now.hour * 60 + now.minute) }
        recompute()
    }

    fun togglePlay() {
        if (playJob?.isActive == true) {
            playJob?.cancel()
            _state.update { it.copy(playing = false) }
            return
        }
        _state.update { it.copy(playing = true) }
        playJob = viewModelScope.launch {
            while (true) {
                delay(40)
                _state.update { it.copy(minuteOfDay = (it.minuteOfDay + 3) % 1440) }
            }
        }
    }

    // ---- Calculs ----

    private fun recompute() {
        val snapshot = _state.value
        computeJob?.cancel()
        computeJob = viewModelScope.launch {
            val result = withContext(Dispatchers.Default) {
                val (lat, lon) = snapshot.place.lat to snapshot.place.lon
                val zone = snapshot.zone
                val date = snapshot.date
                Computed(
                    events = SunEvents.compute(date, zone, lat, lon, snapshot.horizon),
                    week = (1L..7L).map { SunEvents.compute(date.plusDays(it), zone, lat, lon, snapshot.horizon) },
                    dayPath = SunPath.forDay(date, zone, lat, lon),
                    summerPath = SunPath.forDay(LocalDate.of(date.year, 6, 21), zone, lat, lon, 10),
                    winterPath = SunPath.forDay(LocalDate.of(date.year, 12, 21), zone, lat, lon, 10),
                    moonDay = MoonEvents.compute(date, zone, lat, lon, snapshot.horizon),
                    moonPath = MoonEvents.path(date, zone, lat, lon),
                    lunarEvents = date.withDayOfMonth(1).atStartOfDay(zone).toInstant().let { from ->
                        LunarCalendar.events(from, date.withDayOfMonth(1).plusMonths(12).atStartOfDay(zone).toInstant(), lat, lon, zone, snapshot.horizon)
                    },
                )
            }
            _state.update {
                if (it.place != snapshot.place || it.date != snapshot.date || it.horizon !== snapshot.horizon) it
                else it.copy(
                    events = result.events,
                    week = result.week,
                    dayPath = result.dayPath,
                    summerPath = result.summerPath,
                    winterPath = result.winterPath,
                    moonDay = result.moonDay,
                    moonPath = result.moonPath,
                    lunarEvents = result.lunarEvents,
                )
            }
        }
    }

    private class Computed(
        val events: DayEvents,
        val week: List<DayEvents>,
        val dayPath: List<PathPoint>,
        val summerPath: List<PathPoint>,
        val winterPath: List<PathPoint>,
        val moonDay: MoonDay,
        val moonPath: List<PathPoint>,
        val lunarEvents: List<LunarEvent>,
    )
}
