package dev.robin.privacify.data.apps

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** What the install pipeline is doing, for the sheet and the notification. */
enum class InstallStage { EXTRACTING, INSTALLING, VERIFYING }

sealed interface InstallState {
	data class Running(val stage: InstallStage) : InstallState
	data class Installed(val packageName: String, val label: String, val versionName: String?) : InstallState
	data class Failed(val reason: String) : InstallState
}

/**
 * Install progress keyed by request id.
 *
 * The sheet and the service are independently destroyable, so neither holds a
 * reference to the other: the service publishes here and the sheet observes,
 * and a sheet reopened later can still read the last known state.
 */
object InstallProgressStore {
	private val mutableStates = MutableStateFlow<Map<String, InstallState>>(emptyMap())
	val states: StateFlow<Map<String, InstallState>> = mutableStates.asStateFlow()

	fun put(requestId: String, state: InstallState) {
		mutableStates.update { it + (requestId to state) }
	}

	fun stateOf(requestId: String): InstallState? = mutableStates.value[requestId]

	fun clear(requestId: String) {
		mutableStates.update { it - requestId }
	}

	/** Drops finished requests so the map cannot grow for the process lifetime. */
	fun clearFinished() {
		mutableStates.update { states ->
			states.filterValues { it is InstallState.Running }
		}
	}
}
