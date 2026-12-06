package dev.robin.privacify.core.theme

import dev.robin.privacify.core.utils.AppContextProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppThemeMode {
	Dark, System, Light
}

/**
 * Read/write facade over [dev.robin.privacify.data.theme.ThemeRepository] for the app theme mode.
 *
 * The DataStore repository is the single source of truth: this manager no longer
 * keeps its own SharedPreferences copy, so a process restart can never surface a
 * mode the user did not pick.
 */
object ThemePreferenceManager {
	private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
	private val repository = ThemeStateProvider.repository(AppContextProvider.context)

	val themeMode: StateFlow<AppThemeMode> = repository.mode
		.map { it.toAppThemeMode() }
		.stateIn(scope, SharingStarted.Eagerly, AppThemeMode.System)

	fun setTheme(mode: AppThemeMode) {
		scope.launch {
			repository.setMode(mode.toDataStoreValue())
		}
	}

	fun cycleTheme() {
		val next = when (themeMode.value) {
			AppThemeMode.Dark -> AppThemeMode.System
			AppThemeMode.System -> AppThemeMode.Light
			AppThemeMode.Light -> AppThemeMode.Dark
		}
		setTheme(next)
	}
}
