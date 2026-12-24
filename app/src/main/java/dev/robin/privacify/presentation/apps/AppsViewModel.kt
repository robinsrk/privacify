package dev.robin.privacify.presentation.apps

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import dev.robin.privacify.core.provider.AppControlProvider
import dev.robin.privacify.data.apps.AppControlCoordinator
import dev.robin.privacify.data.apps.BatchAction
import dev.robin.privacify.data.apps.BatchState
import dev.robin.privacify.data.apps.SystemPermissionScanner
import dev.robin.privacify.domain.apps.AppAction
import dev.robin.privacify.domain.apps.AppControlCapabilities
import dev.robin.privacify.domain.apps.AppControlRepository
import dev.robin.privacify.domain.apps.AppPrivacyInfo
import dev.robin.privacify.domain.apps.AppRiskLevel
import dev.robin.privacify.domain.apps.PermissionScanner
import dev.robin.privacify.domain.apps.ProtectionContext
import dev.robin.privacify.domain.apps.ShellBackend
import dev.robin.privacify.domain.apps.freezePlan
import dev.robin.privacify.domain.apps.isActionBlocked
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AppsUiState(
	val apps: List<AppPrivacyInfo> = emptyList(),
	val query: String = "",
	val filter: RiskFilter = RiskFilter.All,
	val selectionMode: Boolean = false,
	val selected: Set<String> = emptySet(),
) {
	val queryMatchedApps: List<AppPrivacyInfo>
		get() {
			if (query.isBlank()) return apps
			val q = query.lowercase()
			return apps.filter { app ->
				app.appName.lowercase().contains(q) ||
					app.permissionsSummary.lowercase().contains(q)
			}
		}

	val filteredApps: List<AppPrivacyInfo>
		get() = when (filter) {
			RiskFilter.All -> queryMatchedApps
			RiskFilter.High -> queryMatchedApps.filter { it.riskLevel == AppRiskLevel.High }
			RiskFilter.Medium -> queryMatchedApps.filter { it.riskLevel == AppRiskLevel.Medium }
			RiskFilter.Low -> queryMatchedApps.filter { it.riskLevel == AppRiskLevel.Low }
		}

	fun countFor(filter: RiskFilter): Int = when (filter) {
		RiskFilter.All -> queryMatchedApps.size
		RiskFilter.High -> queryMatchedApps.count { it.riskLevel == AppRiskLevel.High }
		RiskFilter.Medium -> queryMatchedApps.count { it.riskLevel == AppRiskLevel.Medium }
		RiskFilter.Low -> queryMatchedApps.count { it.riskLevel == AppRiskLevel.Low }
	}
}

enum class RiskFilter {
	All,
	High,
	Medium,
	Low
}

class AppsViewModel(
	private val scanner: PermissionScanner,
	private val repository: AppControlRepository,
	private val coordinator: AppControlCoordinator,
	private val protection: ProtectionContext,
) : ViewModel() {

	private val mutableState = MutableStateFlow(AppsUiState())
	val state: StateFlow<AppsUiState> = mutableState

	val capabilities: StateFlow<AppControlCapabilities> = repository.capabilities

	val batchState: StateFlow<BatchState> = coordinator.state

	/** Batch parked until a shell backend is available, if any. */
	val pendingBatch = MutableStateFlow<BatchAction?>(null)
	val pendingBatchReason = MutableStateFlow<String?>(null)

	/** APK handed over by the system picker, waiting for an install mode. */
	val installChoice = MutableStateFlow<Uri?>(null)

	/**
	 * Packages parked until the user confirms a batch uninstall.
	 *
	 * Uninstalling is the one batch action that cannot be undone, so it asks first and
	 * names what it will remove.
	 */
	private val mutableBatchConfirm = MutableStateFlow<List<String>?>(null)
	val batchConfirm: StateFlow<List<String>?> = mutableBatchConfirm

	private val mutableInstallResult = MutableStateFlow<String?>(null)
	val installResult: StateFlow<String?> = mutableInstallResult

	private var startingBatch = false

	init {
		viewModelScope.launch {
			scanner.apps.collectLatest { apps ->
				mutableState.update { current ->
					current.copy(apps = apps)
				}
			}
		}

		// A privilege grant arrives after the tap (Shizuku result, root probe), so a
		// parked batch is started the moment a backend becomes effective.
		viewModelScope.launch {
			repository.capabilities.collect { capabilities ->
				val action = pendingBatch.value ?: return@collect
				if (capabilities.effectiveBackend == ShellBackend.NONE) return@collect
				launchBatch(action)
			}
		}

		// A batch uninstalls apps or flips their enabled flag, so the scan is repeated
		// once it finishes to show what actually changed on the device.
		viewModelScope.launch {
			var refreshed = false
			coordinator.state.collect { batch ->
				if (batch.finished && !refreshed) {
					refreshed = true
					scanner.refresh()
				} else if (!batch.finished) {
					refreshed = false
				}
			}
		}
	}

	fun onQueryChanged(query: String) {
		mutableState.update { current ->
			current.copy(query = query)
		}
	}

	fun onFilterChanged(filter: RiskFilter) {
		mutableState.update { current ->
			current.copy(filter = filter)
		}
	}

	/** Starts selection mode with [packageName] as the only selected app. */
	fun enterSelection(packageName: String) {
		if (isProtected(packageName)) return
		mutableState.update { current ->
			current.copy(selectionMode = true, selected = setOf(packageName))
		}
	}

	fun toggleSelection(packageName: String) {
		if (isProtected(packageName)) return
		mutableState.update { current ->
			val selected = if (packageName in current.selected) {
				current.selected - packageName
			} else {
				current.selected + packageName
			}
			current.copy(selectionMode = selected.isNotEmpty(), selected = selected)
		}
	}

	fun exitSelection() {
		mutableState.update { current ->
			current.copy(selectionMode = false, selected = emptySet())
		}
	}

	/**
	 * True when [packageName] must never be touched by a batch action.
	 *
	 * Every batch action mutates the app and [isActionBlocked] treats all mutating
	 * actions alike, so one of them answers for the whole batch surface.
	 */
	fun isProtected(packageName: String): Boolean =
		isActionBlocked(packageName, AppAction.FREEZE, protection)

	/** Runs [action] over the current selection, asking for privileges first. */
	fun startBatch(action: BatchAction) {
		if (action == BatchAction.UNINSTALL) {
			// Name the targets before removing anything: this is the only batch action
			// that cannot be taken back.
			val targets = batchTargets(action)?.packages ?: return
			mutableBatchConfirm.value = targets
			return
		}
		launchBatch(action)
	}

	/** Runs the parked batch uninstall once the user confirms the target list. */
	fun confirmBatchUninstall() {
		mutableBatchConfirm.value = null
		launchBatch(BatchAction.UNINSTALL)
	}

	fun dismissBatchConfirm() {
		mutableBatchConfirm.value = null
	}

	fun cancelBatch() {
		coordinator.cancel()
	}

	/** Retries the parked batch after a privilege grant or a root probe. */
	fun onBatchPrivilege() {
		val action = pendingBatch.value ?: return
		launchBatch(action)
	}

	fun dismissBatchPrivilege() {
		clearPending()
	}

	fun dismissBatchResult() {
		coordinator.dismiss()
		exitSelection()
	}

	fun onApkPicked(uri: Uri) {
		installChoice.value = uri
	}

	fun dismissInstallChoice() {
		installChoice.value = null
	}

	fun install(uri: Uri, silent: Boolean) {
		installChoice.value = null
		viewModelScope.launch {
			val ui = uiForActionResult(repository.installApk(uri, silent))
			mutableInstallResult.value = ui.toast ?: ui.pendingReason
			if (ui.refresh) scanner.refresh()
		}
	}

	fun clearInstallResult() {
		mutableInstallResult.value = null
	}

	fun refresh() {
		viewModelScope.launch { scanner.refresh() }
	}

	/**
	 * Probes for a shell backend and runs [action] over the current selection.
	 *
	 * Without a backend the batch is parked in [pendingBatch]; [onBatchPrivilege] or
	 * the capabilities collector resumes it once privileges arrive.
	 */
	private fun launchBatch(action: BatchAction) {
		if (startingBatch) return
		startingBatch = true
		viewModelScope.launch {
			try {
				repository.refreshCapabilities(probeRoot = true)
				val targets = batchTargets(action)
				if (targets == null) {
					clearPending()
					return@launch
				}
				if (repository.capabilities.value.effectiveBackend == ShellBackend.NONE) {
					pendingBatch.value = action
					pendingBatchReason.value = PRIVILEGE_REASON
					return@launch
				}
				clearPending()
				coordinator.start(action, targets.packages, targets.freeze)
			} finally {
				startingBatch = false
			}
		}
	}

	/**
	 * Packages the batch would touch, or null when there is nothing to do.
	 *
	 * Protected apps are dropped here as well as in the selection, so a stale
	 * selection can never reach the shell.
	 */
	private fun batchTargets(action: BatchAction): BatchTargets? {
		val current = mutableState.value
		val appAction = when (action) {
			BatchAction.UNINSTALL -> AppAction.UNINSTALL
			BatchAction.FREEZE -> AppAction.FREEZE
			BatchAction.CLEAR_CACHE -> AppAction.CLEAR_CACHE
			BatchAction.FORCE_STOP -> AppAction.FORCE_STOP
		}
		val selected = current.selected.filterNot { isActionBlocked(it, appAction, protection) }

		return when (action) {
			BatchAction.FREEZE -> freezePlan(current.apps, selected.toSet())?.let { plan ->
				BatchTargets(packages = plan.packages, freeze = plan.freeze)
			}
			else -> selected
				.takeIf { it.isNotEmpty() }
				?.let { BatchTargets(packages = it, freeze = true) }
		}
	}

	private fun clearPending() {
		pendingBatch.value = null
		pendingBatchReason.value = null
	}

	private data class BatchTargets(val packages: List<String>, val freeze: Boolean)

	companion object {
		private const val PRIVILEGE_REASON = "This batch needs root or Shizuku"

		fun factory(context: Context): ViewModelProvider.Factory {
			val appContext = context.applicationContext
			return object : ViewModelProvider.Factory {
				@Suppress("UNCHECKED_CAST")
				override fun <T : ViewModel> create(modelClass: Class<T>): T {
					val scanner = SystemPermissionScanner.getInstance(appContext)
					val repository = AppControlProvider.get(appContext)
					val protection = ProtectionContext(
						selfPackage = appContext.packageName,
						launcherPackage = appContext.packageManager.resolveActivity(
							Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),
							PackageManager.MATCH_DEFAULT_ONLY,
						)?.activityInfo?.packageName,
					)
					return AppsViewModel(
						scanner = scanner,
						repository = repository,
						coordinator = AppControlProvider.coordinator(appContext),
						protection = protection,
					) as T
				}
			}
		}
	}
}
