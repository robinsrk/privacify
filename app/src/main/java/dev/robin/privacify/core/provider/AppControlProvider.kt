package dev.robin.privacify.core.provider

import android.content.Context
import dev.robin.privacify.data.apps.AndroidAppControlRepository
import dev.robin.privacify.domain.apps.AppControlRepository

object AppControlProvider {
    @Volatile private var instance: AppControlRepository? = null

    fun get(context: Context): AppControlRepository =
        instance ?: synchronized(this) {
            instance ?: AndroidAppControlRepository(context.applicationContext).also { instance = it }
        }
}
