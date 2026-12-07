package dev.robin.privacify.core.theme

import android.content.Context
import dev.robin.privacify.data.theme.ThemeRepository
import dev.robin.privacify.data.theme.themeDataStore

/**
 * Provides the one [ThemeRepository] instance for the process so every screen and
 * activity reads and writes the same DataStore.
 */
object ThemeStateProvider {
    @Volatile
    private var instance: ThemeRepository? = null

    fun repository(context: Context): ThemeRepository =
        instance ?: synchronized(this) {
            instance ?: ThemeRepository(context.applicationContext.themeDataStore)
                .also { instance = it }
        }
}
