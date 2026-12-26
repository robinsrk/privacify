package dev.robin.privacify.presentation.home

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import dev.robin.privacify.core.root.RootManagerProvider
import dev.robin.privacify.core.settings.UserPreferencesManager
import dev.robin.privacify.data.apps.SystemPermissionScanner
import dev.robin.privacify.data.sensorlog.SensorEvent
import dev.robin.privacify.data.sensorlog.SensorLogRepository
import dev.robin.privacify.domain.apps.AppPrivacyInfo
import dev.robin.privacify.domain.apps.AppRiskLevel
import dev.robin.privacify.domain.apps.PermissionScanner
import dev.robin.privacify.core.security.PrivacyControllersProvider
import dev.robin.privacify.domain.lockdown.LockdownUseCase
import dev.robin.privacify.domain.root.RootManager
import dev.robin.privacify.domain.root.RootPrivacyController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class DashboardViewModel(
	private val rootPrivacyController: RootPrivacyController,
	private val lockdownUseCase: LockdownUseCase,
	private val permissionScanner: PermissionScanner,
	private val rootManager: RootManager,
	private val prefs: UserPreferencesManager,
	private val sensorLogRepository: SensorLogRepository
) : ViewModel() {

	private val mutableState = MutableStateFlow(DashboardUiState())
	val state: StateFlow<DashboardUiState> = mutableState

	private val _weeklyHits = MutableStateFlow<List<Int>>(List(7) { 0 })
	val weeklyHits: StateFlow<List<Int>> = _weeklyHits

	private val _monthlyScores = MutableStateFlow<List<Int>>(List(30) { 0 })
	val monthlyScores: StateFlow<List<Int>> = _monthlyScores

	private var latestApps: List<AppPrivacyInfo> = emptyList()

	init {
		viewModelScope.launch {
			rootManager.rootStatus.collectLatest { rooted ->
				mutableState.update { current ->
					current.copy(isRooted = rooted)
				}
			}
		}
		viewModelScope.launch {
			rootPrivacyController.micDisabled.collectLatest { disabled ->
				mutableState.update { current ->
					current.copy(micDisabled = disabled)
				}
			}
		}
		viewModelScope.launch {
			rootPrivacyController.cameraDisabled.collectLatest { disabled ->
				mutableState.update { current ->
					current.copy(cameraDisabled = disabled)
				}
			}
		}
		viewModelScope.launch {
			rootPrivacyController.locationDisabled.collectLatest { disabled ->
				mutableState.update { current ->
					current.copy(locationDisabled = disabled)
				}
			}
		}
		viewModelScope.launch {
			lockdownUseCase.isActive.collectLatest { active ->
				mutableState.update { current ->
					val updated = current.copy(lockdownEnabled = active)
					if (latestApps.isNotEmpty()) computeFromApps(updated, latestApps) else updated
				}
			}
		}
		viewModelScope.launch {
			permissionScanner.apps.collectLatest { apps ->
				latestApps = apps
				mutableState.update { current ->
					computeFromApps(current, apps)
				}
				refreshHistograms()
			}
		}
		viewModelScope.launch {
			prefs.automationEnabled.collectLatest { enabled ->
				mutableState.update { current ->
					current.copy(automationEnabled = enabled)
				}
			}
		}
		refreshHistograms()
	}

	fun onQuickActionToggled(action: QuickAction) {
		when (action) {
			QuickAction.Lockdown -> toggleLockdown()
			QuickAction.MicKill -> toggleMic()
			QuickAction.CameraKill -> toggleCamera()
			QuickAction.LocationKill -> toggleLocation()
		}
	}
	fun onScanNowClicked() {
		viewModelScope.launch {
			mutableState.update { it.copy(isScanning = true, statusSubtitle = "Scanning system...") }
			permissionScanner.refresh()
			refreshHistograms()
			mutableState.update { it.copy(isScanning = false, statusSubtitle = "Scan complete. Dashboard is up to date.") }
		}
	}

	fun onAutoGuardToggled(enabled: Boolean) {
		prefs.setAutomationEnabled(enabled)
		dev.robin.privacify.core.provider.PermissionAutomationProvider.provide().automatePermissions(enabled)
	}

	private fun hasShellAccess(): Boolean {
		return mutableState.value.isRooted
	}

	private fun toggleMic() {
		if (!hasShellAccess()) return
		viewModelScope.launch {
			rootPrivacyController.setMicDisabled(!rootPrivacyController.micDisabled.value)
			dev.robin.privacify.core.widget.PrivacyControlsWidgetProvider.updateAllWidgets(
				dev.robin.privacify.core.utils.AppContextProvider.context
			)
		}
	}

	private fun toggleCamera() {
		if (!hasShellAccess()) return
		viewModelScope.launch {
			rootPrivacyController.setCameraDisabled(!rootPrivacyController.cameraDisabled.value)
			dev.robin.privacify.core.widget.PrivacyControlsWidgetProvider.updateAllWidgets(
				dev.robin.privacify.core.utils.AppContextProvider.context
			)
		}
	}

	private fun toggleLocation() {
		if (!hasShellAccess()) return
		viewModelScope.launch {
			rootPrivacyController.setLocationDisabled(!rootPrivacyController.locationDisabled.value)
			dev.robin.privacify.core.widget.PrivacyControlsWidgetProvider.updateAllWidgets(
				dev.robin.privacify.core.utils.AppContextProvider.context
			)
		}
	}

	private fun toggleLockdown() {
		if (!hasShellAccess()) return
		viewModelScope.launch {
			if (lockdownUseCase.isActive.value) {
				lockdownUseCase.disableLockdown()
			} else {
				lockdownUseCase.enableLockdown()
			}
			dev.robin.privacify.core.widget.LockdownWidgetProvider.updateAllWidgets(
				dev.robin.privacify.core.utils.AppContextProvider.context
			)
		}
	}

	private fun computeFromApps(
		current: DashboardUiState,
		apps: List<AppPrivacyInfo>
	): DashboardUiState {
		val highRiskApps = apps.filter { it.riskLevel == AppRiskLevel.High }
		val mediumRiskApps = apps.filter { it.riskLevel == AppRiskLevel.Medium }
		val micApps = apps.filter { app -> app.permissionIcons.contains("mic") }
		val cameraApps = apps.filter { app -> app.permissionIcons.contains("photo_camera") }
		val locationApps = apps.filter { app -> app.permissionIcons.contains("location_on") }

		var score = 100
		score -= highRiskApps.size * 5
		if (micApps.isNotEmpty()) score -= 5
		if (cameraApps.isNotEmpty()) score -= 5
		if (locationApps.size > 2) score -= 5
		if (current.lockdownEnabled) score += 5
		if (current.micDisabled) score += 3
		if (current.cameraDisabled) score += 3
		if (current.locationDisabled) score += 3

		if (score > 100) score = 100
		if (score < 0) score = 0

		val status = dashboardStatusForScore(score)

		val totalPermissions = micApps.size + cameraApps.size + locationApps.size

		return current.copy(
			privacyScore = score,
			statusSubtitle = status,
			totalApps = apps.size,
			totalPermissions = totalPermissions,
			highRiskCount = highRiskApps.size,
			mediumRiskCount = mediumRiskApps.size,
			micAccessCount = micApps.size,
			cameraAccessCount = cameraApps.size,
			locationAccessCount = locationApps.size
		)
	}

	private fun refreshHistograms() {
		viewModelScope.launch(Dispatchers.IO) {
			val events = try { sensorLogRepository.getEvents() } catch (e: Exception) { emptyList() }
			val weekly = aggregatePerDay(events, 7, onlyStarted = true)
			val monthlyRaw = aggregatePerDay(events, 30, onlyStarted = true)
			val max = (monthlyRaw.maxOrNull() ?: 0).coerceAtLeast(1)
			val monthly = monthlyRaw.map { count -> ((count.toFloat() / max * 100).toInt()).coerceIn(0, 100) }
			val today = LocalDate.now(ZoneId.systemDefault())
			val todayEvents = events.filter { toLocalDate(it.timestamp) == today && it.isStart }
			val micToday = todayEvents.count { it.type == SensorEvent.TYPE_MIC }
			val cameraToday = todayEvents.count { it.type == SensorEvent.TYPE_CAMERA }
			val locationToday = todayEvents.count { it.type == SensorEvent.TYPE_LOCATION }
			withContext(Dispatchers.Main) {
				_weeklyHits.value = weekly
				_monthlyScores.value = monthly
				mutableState.update { it.copy(weeklyHits = weekly, monthlyScores = monthly, micToday = micToday, cameraToday = cameraToday, locationToday = locationToday) }
			}
		}
	}

	private fun aggregatePerDay(events: List<SensorEvent>, days: Int, onlyStarted: Boolean): List<Int> {
		val zone = ZoneId.systemDefault()
		val today = LocalDate.now(zone)
		val buckets = mutableMapOf<LocalDate, Int>()
		for (e in events) {
			if (onlyStarted && !e.isStart) continue
			val d = toLocalDate(e.timestamp)
			buckets[d] = (buckets[d] ?: 0) + 1
		}
		return List(days) { i ->
			val date = today.minusDays((days - 1 - i).toLong())
			buckets[date] ?: 0
		}
	}

	private fun toLocalDate(millis: Long): LocalDate {
		return Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()
	}

	companion object {
		fun factory(context: Context): ViewModelProvider.Factory {
			return object : ViewModelProvider.Factory {
				@Suppress("UNCHECKED_CAST")
				override fun <T : ViewModel> create(modelClass: Class<T>): T {
					val scanner = SystemPermissionScanner.getInstance(context)
					return DashboardViewModel(
						rootPrivacyController = PrivacyControllersProvider.rootPrivacyController,
						lockdownUseCase = PrivacyControllersProvider.lockdownUseCase,
						permissionScanner = scanner,
						rootManager = RootManagerProvider.instance,
						prefs = UserPreferencesManager.getInstance(context),
						sensorLogRepository = SensorLogRepository(context.applicationContext)
					) as T
				}
			}
		}
	}
}
