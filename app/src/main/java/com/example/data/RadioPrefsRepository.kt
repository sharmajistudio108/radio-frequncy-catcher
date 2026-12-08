package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.RadioStation
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.radioDataStore: DataStore<Preferences> by preferencesDataStore(name = "wavecatch_prefs")

data class RadioStoredPrefs(
    val favorites: List<RadioStation>,
    val recents: List<RadioStation>,
    val darkTheme: Boolean
)

class RadioPrefsRepository(private val context: Context) {

    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val listType = Types.newParameterizedType(List::class.java, RadioStation::class.java)
    private val adapter = moshi.adapter<List<RadioStation>>(listType)

    private object Keys {
        val FAVORITES_JSON = stringPreferencesKey("favorites_json")
        val RECENTS_JSON = stringPreferencesKey("recents_json")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
    }

    val prefsFlow: Flow<RadioStoredPrefs> = context.radioDataStore.data.map { prefs ->
        val favs = prefs[Keys.FAVORITES_JSON]?.let { json ->
            runCatching { adapter.fromJson(json) }.getOrNull()
        } ?: emptyList()

        val recents = prefs[Keys.RECENTS_JSON]?.let { json ->
            runCatching { adapter.fromJson(json) }.getOrNull()
        } ?: emptyList()

        RadioStoredPrefs(
            favorites = favs,
            recents = recents,
            darkTheme = prefs[Keys.DARK_THEME] ?: true
        )
    }

    suspend fun toggleFavorite(station: RadioStation) {
        context.radioDataStore.edit { prefs ->
            val current = prefs[Keys.FAVORITES_JSON]?.let {
                runCatching { adapter.fromJson(it) }.getOrNull()
            }.orEmpty().toMutableList()

            val idx = current.indexOfFirst { it.id == station.id || it.streamUrl == station.streamUrl }
            if (idx >= 0) {
                current.removeAt(idx)
            } else {
                current.add(0, station)
            }
            prefs[Keys.FAVORITES_JSON] = adapter.toJson(current)
        }
    }

    suspend fun recordRecent(station: RadioStation) {
        context.radioDataStore.edit { prefs ->
            val current = prefs[Keys.RECENTS_JSON]?.let {
                runCatching { adapter.fromJson(it) }.getOrNull()
            }.orEmpty().filterNot { it.id == station.id || it.streamUrl == station.streamUrl }

            val updated = (listOf(station) + current).take(15)
            prefs[Keys.RECENTS_JSON] = adapter.toJson(updated)
        }
    }

    suspend fun toggleDarkTheme() {
        context.radioDataStore.edit { prefs ->
            val current = prefs[Keys.DARK_THEME] ?: true
            prefs[Keys.DARK_THEME] = !current
        }
    }
}
