package dev.robin.privacify.core.theme

/**
 * Maps [AppThemeMode] to and from the value persisted in [dev.robin.privacify.data.theme.ThemeRepository].
 *
 * Unknown or legacy values fall back to [AppThemeMode.System] so a stale or
 * corrupt preference can never leave the app without a usable theme mode.
 */
internal fun String.toAppThemeMode(): AppThemeMode =
    AppThemeMode.entries.firstOrNull { it.name.equals(this, ignoreCase = true) }
        ?: AppThemeMode.System

internal fun AppThemeMode.toDataStoreValue(): String = name
