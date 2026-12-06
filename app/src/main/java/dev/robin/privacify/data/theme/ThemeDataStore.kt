package dev.robin.privacify.data.theme

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore

/**
 * Single shared DataStore for everything the theme owns: mode, palette, font,
 * AMOLED and the new color-style/Monet settings.
 *
 * Every consumer must obtain it through [ThemeStateProvider] (or this extension)
 * so the process never opens two [DataStore] instances for the same file.
 */
val Context.themeDataStore: DataStore<Preferences> by preferencesDataStore(name = "theme_prefs")
