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
    val colorStyle: Flow<String> = dataStore.data.map { it[KEY_COLOR_STYLE] ?: DEFAULT_COLOR_STYLE }
    val monet: Flow<Boolean> = dataStore.data.map { it[KEY_MONET] ?: DEFAULT_MONET }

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

    suspend fun setColorStyle(value: String) {
        dataStore.edit { it[KEY_COLOR_STYLE] = value }
    }

    suspend fun setMonet(value: Boolean) {
        dataStore.edit { it[KEY_MONET] = value }
    }

    companion object {
        private val KEY_PALETTE = stringPreferencesKey("theme_palette")
        private val KEY_FONT = stringPreferencesKey("theme_font")
        private val KEY_AMOLED = booleanPreferencesKey("theme_amoled")
        private val KEY_MODE = stringPreferencesKey("theme_mode")
        private val KEY_COLOR_STYLE = stringPreferencesKey("theme_color_style")
        private val KEY_MONET = booleanPreferencesKey("theme_monet")
        const val DEFAULT_PALETTE = "Tide"
        const val DEFAULT_FONT = "GoogleSansFlex"
        const val DEFAULT_AMOLED = false
        const val DEFAULT_MODE = "System"
        const val DEFAULT_COLOR_STYLE = "Expressive"
        const val DEFAULT_MONET = true
    }
}
