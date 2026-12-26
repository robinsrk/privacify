package dev.robin.privacify.presentation.lockdown

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.robin.privacify.core.security.PrivacyControllersProvider
import dev.robin.privacify.core.utils.AppContextProvider
import dev.robin.privacify.domain.lockdown.LockdownUseCase
import dev.robin.privacify.domain.root.RootPrivacyController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LockdownUiState(
    val lockdownActive: Boolean = false,
    val micKilled: Boolean = false,
    val cameraKilled: Boolean = false,
    val locationKilled: Boolean = false
)

class LockdownViewModel(
	private val lockdownUseCase: LockdownUseCase,
	private val rootPrivacyController: RootPrivacyController
) : ViewModel() {

	private val _state = MutableStateFlow(LockdownUiState())
	val state: StateFlow<LockdownUiState> = _state

    init {
        viewModelScope.launch {
            lockdownUseCase.isActive.collectLatest { active ->
                _state.update { it.copy(lockdownActive = active) }
            }
        }
        viewModelScope.launch {
            rootPrivacyController.micDisabled.collectLatest { disabled ->
                _state.update { it.copy(micKilled = disabled) }
            }
        }
        viewModelScope.launch {
            rootPrivacyController.cameraDisabled.collectLatest { disabled ->
                _state.update { it.copy(cameraKilled = disabled) }
            }
        }
        viewModelScope.launch {
            rootPrivacyController.locationDisabled.collectLatest { disabled ->
                _state.update { it.copy(locationKilled = disabled) }
            }
        }
    }

	fun toggleLockdown() {
		viewModelScope.launch {
			// The UI follows the verified isActive flow; never flip it optimistically.
			if (lockdownUseCase.isActive.value) {
				lockdownUseCase.disableLockdown()
			} else {
				lockdownUseCase.enableLockdown()
			}
			dev.robin.privacify.core.widget.LockdownWidgetProvider.updateAllWidgets(AppContextProvider.context)
		}
	}

	fun toggleMic() {
		viewModelScope.launch {
			val newState = !_state.value.micKilled
			rootPrivacyController.setMicDisabled(newState)
			dev.robin.privacify.core.widget.PrivacyControlsWidgetProvider.updateAllWidgets(AppContextProvider.context)
		}
	}

    fun toggleCamera() {
        viewModelScope.launch {
            val newState = !_state.value.cameraKilled
            rootPrivacyController.setCameraDisabled(newState)
            dev.robin.privacify.core.widget.PrivacyControlsWidgetProvider.updateAllWidgets(AppContextProvider.context)
        }
    }

    fun toggleLocation() {
        viewModelScope.launch {
            val newState = !_state.value.locationKilled
            rootPrivacyController.setLocationDisabled(newState)
            dev.robin.privacify.core.widget.PrivacyControlsWidgetProvider.updateAllWidgets(AppContextProvider.context)
        }
    }

	companion object {
		val Factory: ViewModelProvider.Factory = viewModelFactory {
			initializer {
				LockdownViewModel(
					lockdownUseCase = PrivacyControllersProvider.lockdownUseCase,
					rootPrivacyController = PrivacyControllersProvider.rootPrivacyController
				)
			}
		}
	}
}
