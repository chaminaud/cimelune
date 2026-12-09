package com.solarsearch.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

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
