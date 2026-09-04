package dev.robin.privacify.data.theme

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ThemeRepository(private val dataStore: DataStore<Preferences>) {
    val palette: Flow<String> = dataStore.data.map { it[KEY_PALETTE] ?: DEFAULT_PALETTE }
    val font: Flow<String> = dataStore.data.map { it[KEY_FONT] ?: DEFAULT_FONT }
    val amoled: Flow<Boolean> = dataStore.data.map { it[KEY_AMOLED] ?: DEFAULT_AMOLED }
    val mode: Flow<String> = dataStore.data.map { it[KEY_MODE] ?: DEFAULT_MODE }

    suspend fun setPalette(value: String) {
        dataStore.edit { it[KEY_PALETTE] = value }
    }

    suspend fun setFont(value: String) {
        dataStore.edit { it[KEY_FONT] = value }
    }

    suspend fun setAmoled(value: Boolean) {
        dataStore.edit { it[KEY_AMOLED] = value }
    }

    suspend fun setMode(value: String) {
        dataStore.edit { it[KEY_MODE] = value }
    }

    companion object {
        private val KEY_PALETTE = stringPreferencesKey("theme_palette")
        private val KEY_FONT = stringPreferencesKey("theme_font")
        private val KEY_AMOLED = booleanPreferencesKey("theme_amoled")
        private val KEY_MODE = stringPreferencesKey("theme_mode")
        const val DEFAULT_PALETTE = "Tide"
        const val DEFAULT_FONT = "GoogleSansFlex"
        const val DEFAULT_AMOLED = false
        const val DEFAULT_MODE = "System"
    }
}
