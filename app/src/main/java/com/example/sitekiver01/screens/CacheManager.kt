package com.example.sitekiver01.screens

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

// Inisialisasi DataStore (cukup sekali di luar class)
val Context.dataStore by preferencesDataStore(name = "siTeki_cache")

object CacheManager {
    private val KEY_LISTRIK_DATA = stringPreferencesKey("last_listrik_data")

    // Simpan Data
    suspend fun saveListrikData(context: Context, jsonString: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_LISTRIK_DATA] = jsonString
        }
    }

    // Ambil Data
    suspend fun getListrikData(context: Context): String? {
        val flow = context.dataStore.data.map { prefs ->
            prefs[KEY_LISTRIK_DATA]
        }
        return flow.first()
    }
}