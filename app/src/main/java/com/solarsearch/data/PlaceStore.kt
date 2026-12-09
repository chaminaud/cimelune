package com.solarsearch.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject

private val Context.dataStore by preferencesDataStore(name = "settings")

/** Mémorise le dernier lieu choisi, son fuseau et les réglages. */
class PlaceStore(private val context: Context) {
    private val latKey = doublePreferencesKey("lat")
    private val lonKey = doublePreferencesKey("lon")
    private val nameKey = stringPreferencesKey("name")
    private val zoneKey = stringPreferencesKey("zone")
    private val notifyKey = booleanPreferencesKey("notifyLunar")

    suspend fun loadZone(): java.time.ZoneId? =
        context.dataStore.data.first()[zoneKey]?.let { runCatching { java.time.ZoneId.of(it) }.getOrNull() }

    suspend fun saveZone(zone: java.time.ZoneId) {
        context.dataStore.edit { it[zoneKey] = zone.id }
    }

    private val fogKey = booleanPreferencesKey("notifyFog")

    suspend fun notifyFog(): Boolean = context.dataStore.data.first()[fogKey] ?: false

    suspend fun setNotifyFog(enabled: Boolean) {
        context.dataStore.edit { it[fogKey] = enabled }
    }

    suspend fun notifyLunar(): Boolean = context.dataStore.data.first()[notifyKey] ?: false

    suspend fun setNotifyLunar(enabled: Boolean) {
        context.dataStore.edit { it[notifyKey] = enabled }
    }

    // ---- Favoris et historique (listes JSON) ----

    private val favoritesKey = stringPreferencesKey("favorites")
    private val historyKey = stringPreferencesKey("history")
    private val offlineKey = stringSetPreferencesKey("offlineReady")

    /** Favoris prêts pour l'usage hors ligne ([Place.key]). */
    suspend fun offlineReady(): Set<String> = context.dataStore.data.first()[offlineKey] ?: emptySet()

    suspend fun saveOfflineReady(keys: Set<String>) {
        context.dataStore.edit { it[offlineKey] = keys }
    }

    suspend fun favorites(): List<Place> = decode(context.dataStore.data.first()[favoritesKey])
    suspend fun history(): List<Place> = decode(context.dataStore.data.first()[historyKey])

    suspend fun saveFavorites(places: List<Place>) {
        context.dataStore.edit { it[favoritesKey] = encode(places) }
    }

    suspend fun saveHistory(places: List<Place>) {
        context.dataStore.edit { it[historyKey] = encode(places) }
    }

    private fun encode(places: List<Place>): String = JSONArray().apply {
        places.forEach {
            put(JSONObject().put("lat", it.lat).put("lon", it.lon).put("name", it.name).apply { it.zone?.let { z -> put("zone", z) } })
        }
    }.toString()

    private fun decode(json: String?): List<Place> = runCatching {
        val a = JSONArray(json ?: return emptyList())
        (0 until a.length()).map { i ->
            val o = a.getJSONObject(i)
            Place(o.getDouble("lat"), o.getDouble("lon"), o.optString("name"), o.optString("zone").ifBlank { null })
        }
    }.getOrDefault(emptyList())

    suspend fun load(): Place? {
        val prefs = context.dataStore.data.first()
        val lat = prefs[latKey] ?: return null
        val lon = prefs[lonKey] ?: return null
        return Place(lat, lon, prefs[nameKey] ?: "")
    }

    suspend fun save(place: Place) {
        context.dataStore.edit {
            it[latKey] = place.lat
            it[lonKey] = place.lon
            it[nameKey] = place.name
        }
    }
}
