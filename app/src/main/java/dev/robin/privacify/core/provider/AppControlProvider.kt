package dev.robin.privacify.core.provider

import android.content.Context
import dev.robin.privacify.data.apps.AndroidAppControlRepository
import dev.robin.privacify.data.apps.AppControlCoordinator
import dev.robin.privacify.domain.apps.AppControlRepository

object AppControlProvider {
    @Volatile private var instance: AppControlRepository? = null
    @Volatile private var coordinator: AppControlCoordinator? = null

    fun get(context: Context): AppControlRepository =
        instance ?: synchronized(this) {
            instance ?: AndroidAppControlRepository(context.applicationContext).also { instance = it }
        }

    /**
     * The batch coordinator lives for the process, so a batch keeps running and its
     * summary survives leaving the Apps tab or opening the second Apps route.
     */
    fun coordinator(context: Context): AppControlCoordinator =
        coordinator ?: synchronized(this) {
            coordinator ?: AppControlCoordinator(get(context)).also { coordinator = it }
        }
}
